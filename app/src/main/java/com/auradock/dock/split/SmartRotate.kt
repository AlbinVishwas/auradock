package com.auradock.dock.split

import com.auradock.dock.DockUiState
import com.auradock.ui.theme.AuraDockSmart
import java.time.Instant
import java.time.ZoneId

/** What Smart Rotate looks at. Time is passed in, never read, so the rules can be tested at any hour. */
data class SmartInputs(
    val nowMillis: Long,
    /** When the next timed event that is not declined starts (null: none). */
    val nextEventStartMillis: Long?,
    val musicPlaying: Boolean,
    /** Some task today is not done. */
    val unfinishedTasks: Boolean,
    val zone: ZoneId
)

/** The inputs from what the dock already holds. */
fun smartInputsOf(state: DockUiState, zone: ZoneId): SmartInputs = SmartInputs(
    nowMillis = state.timeMillis,
    nextEventStartMillis = state.events.asSequence().filter { !it.allDay && !it.declined && it.startTime >= state.timeMillis }.minOfOrNull { it.startTime },
    musicPlaying = state.split.nowPlaying?.playing == true,
    unfinishedTasks = state.tasks.any { !it.done },
    zone = zone
)

/**
 * Which widget Smart Rotate puts first, or null to leave the stack where it is. In priority order, each rule only when its widget is in
 * [stack] (a rule whose widget is missing is skipped, the next one is tried):
 *  1. an event starts within 15 minutes -> Up next
 *  2. music is playing -> Now playing
 *  3. before 10:00 -> Weather
 *  4. unfinished tasks from 18:00 -> Tasks
 */
fun smartPick(stack: List<WidgetKind>, inputs: SmartInputs): WidgetKind? {
    val hour = Instant.ofEpochMilli(inputs.nowMillis).atZone(inputs.zone).hour
    val untilEvent = inputs.nextEventStartMillis?.minus(inputs.nowMillis)
    val rules = listOf(
        WidgetKind.UP_NEXT to (untilEvent != null && untilEvent >= 0 && untilEvent <= AuraDockSmart.EventWithinMinutes * 60_000L),
        WidgetKind.NOW_PLAYING to inputs.musicPlaying,
        WidgetKind.WEATHER to (hour < AuraDockSmart.MorningUntilHour),
        WidgetKind.TASKS to (inputs.unfinishedTasks && hour >= AuraDockSmart.EveningFromHour)
    )
    return rules.firstOrNull { (kind, applies) -> applies && kind in stack }?.first
}

/** True while a manual swipe (at [pausedAtMillis]) still holds rotation back: for [AuraDockSmart.PauseMillis] after it. */
fun smartPaused(nowMillis: Long, pausedAtMillis: Long?): Boolean =
    pausedAtMillis != null && nowMillis >= pausedAtMillis && nowMillis - pausedAtMillis < AuraDockSmart.PauseMillis

/**
 * The index in [kinds] (the stack as drawn) to rotate to now, or null: Smart Rotate is off, a swipe paused it, no rule applies, or the widget
 * is already showing.
 */
fun smartTarget(kinds: List<WidgetKind>, shownIndex: Int, smart: Boolean, paused: Boolean, inputs: SmartInputs): Int? {
    if (!smart || paused || kinds.size < 2) return null
    val pick = smartPick(kinds, inputs) ?: return null
    val index = kinds.indexOf(pick)
    return index.takeIf { it >= 0 && it != shownIndex }
}
