package com.auradock.dock.split

import com.auradock.data.CalendarEvent
import com.auradock.dock.DockUiState
import com.auradock.dock.SplitUiState
import com.auradock.tasks.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

/** Smart Rotate's rules (STANDBY_BUILDS, Build 5), with time and inputs passed in. */
class SmartRotateTest {
    private val zone = ZoneId.of("UTC")
    private fun at(hour: Int, minute: Int = 0): Long = LocalDateTime.of(2026, 12, 5, hour, minute).atZone(zone).toInstant().toEpochMilli()
    private val min = 60_000L

    private val all = listOf(WidgetKind.DIAL, WidgetKind.UP_NEXT, WidgetKind.NOW_PLAYING, WidgetKind.WEATHER, WidgetKind.TASKS)

    private fun inputs(
        now: Long = at(13),
        nextEventIn: Long? = null,
        music: Boolean = false,
        tasks: Boolean = false
    ) = SmartInputs(now, nextEventIn?.let { now + it }, music, tasks, zone)

    @Test fun `an event within 15 minutes brings Up next`() {
        assertEquals(WidgetKind.UP_NEXT, smartPick(all, inputs(nextEventIn = 15 * min)))
        assertEquals(WidgetKind.UP_NEXT, smartPick(all, inputs(nextEventIn = 2 * min)))
        assertEquals(WidgetKind.UP_NEXT, smartPick(all, inputs(nextEventIn = 0)))
    }

    @Test fun `an event further off, or already started, does not`() {
        assertNull(smartPick(all, inputs(nextEventIn = 15 * min + 1)))
        assertNull(smartPick(all, inputs(nextEventIn = -1)))
        assertNull(smartPick(all, inputs(nextEventIn = null)))
    }

    @Test fun `music playing brings Now playing`() {
        assertEquals(WidgetKind.NOW_PLAYING, smartPick(all, inputs(music = true)))
    }

    @Test fun `before ten in the morning brings Weather`() {
        assertEquals(WidgetKind.WEATHER, smartPick(all, inputs(now = at(7, 30))))
        assertEquals(WidgetKind.WEATHER, smartPick(all, inputs(now = at(9, 59))))
        assertNull(smartPick(all, inputs(now = at(10, 0))))
    }

    @Test fun `unfinished tasks from six in the evening bring Tasks`() {
        assertEquals(WidgetKind.TASKS, smartPick(all, inputs(now = at(18, 0), tasks = true)))
        assertEquals(WidgetKind.TASKS, smartPick(all, inputs(now = at(22, 15), tasks = true)))
        assertNull(smartPick(all, inputs(now = at(17, 59), tasks = true)))
        assertNull(smartPick(all, inputs(now = at(20), tasks = false))) // nothing left to do
    }

    @Test fun `the rules run in priority order`() {
        // 08:00 with an event in 10 minutes, music and tasks: the event wins, then music, then the morning.
        val busy = inputs(now = at(8), nextEventIn = 10 * min, music = true, tasks = true)
        assertEquals(WidgetKind.UP_NEXT, smartPick(all, busy))
        assertEquals(WidgetKind.NOW_PLAYING, smartPick(all, busy.copy(nextEventStartMillis = null)))
        assertEquals(WidgetKind.WEATHER, smartPick(all, busy.copy(nextEventStartMillis = null, musicPlaying = false)))
        // 19:00 with music and tasks: music still comes before tasks.
        val evening = inputs(now = at(19), music = true, tasks = true)
        assertEquals(WidgetKind.NOW_PLAYING, smartPick(all, evening))
        assertEquals(WidgetKind.TASKS, smartPick(all, evening.copy(musicPlaying = false)))
    }

    @Test fun `a rule whose widget is not in the stack is skipped and the next one is tried`() {
        val busy = inputs(now = at(8), nextEventIn = 10 * min, music = true, tasks = true)
        assertEquals(WidgetKind.NOW_PLAYING, smartPick(all - WidgetKind.UP_NEXT, busy))
        assertEquals(WidgetKind.WEATHER, smartPick(all - WidgetKind.UP_NEXT - WidgetKind.NOW_PLAYING, busy))
        assertNull(smartPick(listOf(WidgetKind.DIAL, WidgetKind.MONTH), busy)) // none of the four: the stack stays where it is
    }

    @Test fun `a manual swipe pauses rotation for thirty minutes`() {
        val swipe = at(12)
        assertFalse(smartPaused(at(12), null))
        assertTrue(smartPaused(swipe, swipe))
        assertTrue(smartPaused(swipe + 29 * min + 59_000L, swipe))
        assertFalse(smartPaused(swipe + 30 * min, swipe))
        assertFalse(smartPaused(swipe + 31 * min, swipe))
        assertFalse(smartPaused(swipe - min, swipe)) // a clock set back does not hold it for ever
    }

    @Test fun `the target is an index in the stack as drawn, and null when nothing needs to move`() {
        val kinds = listOf(WidgetKind.DIAL, WidgetKind.UP_NEXT, WidgetKind.WEATHER)
        val soon = inputs(nextEventIn = 5 * min)
        assertEquals(1, smartTarget(kinds, shownIndex = 0, smart = true, paused = false, inputs = soon))
        assertNull(smartTarget(kinds, shownIndex = 1, smart = true, paused = false, inputs = soon)) // already showing
        assertNull(smartTarget(kinds, shownIndex = 0, smart = false, paused = false, inputs = soon)) // off
        assertNull(smartTarget(kinds, shownIndex = 0, smart = true, paused = true, inputs = soon)) // paused by a swipe
        assertNull(smartTarget(listOf(WidgetKind.UP_NEXT), shownIndex = 0, smart = true, paused = false, inputs = soon)) // one widget
        assertNull(smartTarget(kinds, shownIndex = 0, smart = true, paused = false, inputs = inputs())) // nothing applies
    }

    @Test fun `inputs come from the dock's own data`() {
        val now = at(8)
        val state = DockUiState(
            timeMillis = now,
            events = listOf(
                CalendarEvent("declined", now + 5 * min, declined = true),
                CalendarEvent("all day", now + 1 * min, allDay = true),
                CalendarEvent("later", now + 40 * min),
                CalendarEvent("soon", now + 12 * min),
                CalendarEvent("past", now - 5 * min)
            ),
            tasks = listOf(TaskEntity(1, "done", done = true, createdAt = 0), TaskEntity(2, "open", createdAt = 0)),
            split = SplitUiState()
        )
        val i = smartInputsOf(state, zone)
        assertEquals(now + 12 * min, i.nextEventStartMillis) // declined, all-day and past events are not counted
        assertTrue(i.unfinishedTasks)
        assertFalse(i.musicPlaying) // nothing is playing
        val playing = state.copy(split = SplitUiState(nowPlaying = SampleNowPlaying.copy(playing = true)))
        assertTrue(smartInputsOf(playing, zone).musicPlaying)
        assertFalse(smartInputsOf(state.copy(split = SplitUiState(nowPlaying = SampleNowPlaying)), zone).musicPlaying) // paused
    }
}
