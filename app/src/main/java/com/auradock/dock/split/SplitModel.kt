package com.auradock.dock.split

import androidx.annotation.StringRes
import com.auradock.R

/** The groups the Add widget sheet lists the widgets under, in the frame's order. */
enum class WidgetGroup(val label: String) { TIME("Time"), DATE("Date"), INFO("Info"), APP("Apps") }

/** One thing a half of the Split dock can show. Every widget works on either side. */
enum class WidgetKind(val label: String, val group: WidgetGroup, @StringRes val blurb: Int) {
    DIAL("Dial", WidgetGroup.TIME, R.string.tmpl_widget_dial),
    BOLD_TIME("Bold time", WidgetGroup.TIME, R.string.tmpl_widget_bold_time),
    DIGITAL("Digital", WidgetGroup.TIME, R.string.tmpl_widget_digital),
    MONTH("Month", WidgetGroup.DATE, R.string.tmpl_widget_month),
    BIG_DATE("Big date", WidgetGroup.DATE, R.string.tmpl_widget_big_date),
    UP_NEXT("Up next", WidgetGroup.DATE, R.string.tmpl_widget_up_next),
    WEATHER("Weather", WidgetGroup.INFO, R.string.tmpl_widget_weather),
    NOW_PLAYING("Now playing", WidgetGroup.INFO, R.string.tmpl_widget_now_playing),
    PHOTO("Photo", WidgetGroup.INFO, R.string.tmpl_widget_photo),
    TASKS("Tasks", WidgetGroup.INFO, R.string.tmpl_widget_tasks),
    FOCUS("Focus", WidgetGroup.INFO, R.string.tmpl_widget_focus),
    /** Another app's widget (Build 5). A stack holds at most one; its AppWidgetHost id is kept beside the stack ([SplitStacks.appIdOf]). */
    APP_WIDGET("App widget", WidgetGroup.APP, R.string.tmpl_widget_app_widget);

    /** Time widgets: at least one side shows one, or the small corner time appears. */
    val showsTime: Boolean get() = group == WidgetGroup.TIME

    companion object {
        fun parse(name: String): WidgetKind? = entries.firstOrNull { it.name == name }
    }
}

enum class SplitSide { LEFT, RIGHT }

/**
 * The two independent stacks. Default: the Dial on the left and the Month on the right.
 * Build 5 adds, per side: the AppWidgetHost id of the stack's [WidgetKind.APP_WIDGET] (at most one per stack) and whether Smart Rotate is on.
 */
data class SplitStacks(
    val left: List<WidgetKind> = listOf(WidgetKind.DIAL),
    val right: List<WidgetKind> = listOf(WidgetKind.MONTH),
    val leftApp: Int? = null,
    val rightApp: Int? = null,
    val smartLeft: Boolean = false,
    val smartRight: Boolean = false
) {
    fun of(side: SplitSide): List<WidgetKind> = if (side == SplitSide.LEFT) left else right
    fun appIdOf(side: SplitSide): Int? = if (side == SplitSide.LEFT) leftApp else rightApp
    fun smartOf(side: SplitSide): Boolean = if (side == SplitSide.LEFT) smartLeft else smartRight

    /** Replaces one stack. An app widget id goes with its widget: with no [WidgetKind.APP_WIDGET] in the new stack the side keeps no id. */
    fun with(side: SplitSide, stack: List<WidgetKind>): SplitStacks {
        val keepApp = WidgetKind.APP_WIDGET in stack
        return if (side == SplitSide.LEFT) copy(left = stack, leftApp = leftApp.takeIf { keepApp }) else copy(right = stack, rightApp = rightApp.takeIf { keepApp })
    }

    fun withApp(side: SplitSide, id: Int?): SplitStacks = if (side == SplitSide.LEFT) copy(leftApp = id) else copy(rightApp = id)
    fun withSmart(side: SplitSide, on: Boolean): SplitStacks = if (side == SplitSide.LEFT) copy(smartLeft = on) else copy(smartRight = on)

    /** Every app widget id the stacks use. */
    val appIds: Set<Int> get() = setOfNotNull(leftApp.takeIf { WidgetKind.APP_WIDGET in left }, rightApp.takeIf { WidgetKind.APP_WIDGET in right })
}

/** What "Done" in Split's edit panel saves for one stack: the widgets in order, the app widget's id (when [WidgetKind.APP_WIDGET] is in it) and Smart Rotate. */
data class StackEdit(val kinds: List<WidgetKind>, val appId: Int? = null, val smart: Boolean = false)

/**
 * Saves [edit] for [side]. A widget lives on one side only (what this stack now holds is taken out of the other, which keeps at least its
 * first widget), except app widgets: each side may hold its own. An app widget without an id cannot be drawn, so it is dropped.
 */
fun applyEdit(stacks: SplitStacks, side: SplitSide, edit: StackEdit): SplitStacks {
    val otherSide = if (side == SplitSide.LEFT) SplitSide.RIGHT else SplitSide.LEFT
    val kinds = if (edit.appId == null) edit.kinds - WidgetKind.APP_WIDGET else edit.kinds
    val stack = kinds.ifEmpty { stacks.of(side).take(1) }
    val other = stacks.of(otherSide)
    fun shared(k: WidgetKind) = k !in stack || k == WidgetKind.APP_WIDGET
    val trimmed = other.filter(::shared).ifEmpty { other.take(1).filter(::shared) }.ifEmpty { other.take(1) }
    val app = edit.appId.takeIf { WidgetKind.APP_WIDGET in stack }
    return stacks.with(side, stack).withApp(side, app).withSmart(side, edit.smart && stack.size > 1).with(otherSide, trimmed)
}

/** The app widget ids [before] used that [after] no longer does: their AppWidgetHost ids can be freed. */
fun releasedAppIds(before: SplitStacks, after: SplitStacks): Set<Int> = before.appIds - after.appIds

/**
 * Saved form: "L:DIAL,BIG_DATE|R:MONTH". An app widget adds "AL:<id>" / "AR:<id>" for its host id, and Smart Rotate "SL:1" / "SR:1";
 * a value saved before Build 5 has none of them and reads as before. Anything unknown or empty falls back to the default for that side, so a stale
 * value cannot break the dock.
 */
fun encodeStacks(stacks: SplitStacks): String =
    "L:" + stacks.left.joinToString(",") { it.name } + "|R:" + stacks.right.joinToString(",") { it.name } +
        (stacks.leftApp?.takeIf { WidgetKind.APP_WIDGET in stacks.left }?.let { "|AL:$it" } ?: "") +
        (stacks.rightApp?.takeIf { WidgetKind.APP_WIDGET in stacks.right }?.let { "|AR:$it" } ?: "") +
        (if (stacks.smartLeft) "|SL:1" else "") + (if (stacks.smartRight) "|SR:1" else "")

fun decodeStacks(stored: String?): SplitStacks {
    val default = SplitStacks()
    if (stored.isNullOrBlank()) return default
    val parts = stored.split("|")
    fun value(tag: String): String? = parts.firstOrNull { it.startsWith("$tag:") }?.removePrefix("$tag:")
    fun appId(tag: String): Int? = value(tag)?.trim()?.toIntOrNull()
    fun side(tag: String, fallback: List<WidgetKind>, app: Int?): List<WidgetKind> {
        val part = value(tag) ?: return fallback
        // An app widget with no id (damaged value) cannot be drawn.
        val kinds = part.split(",").mapNotNull { WidgetKind.parse(it.trim()) }.distinct().filter { it != WidgetKind.APP_WIDGET || app != null }
        return kinds.ifEmpty { fallback }
    }
    val appLeft = appId("AL")
    val appRight = appId("AR")
    val left = side("L", default.left, appLeft)
    // A widget lives on one side only: anything saved on both sides stays on the left (app widgets are per side).
    fun shared(k: WidgetKind) = k !in left || k == WidgetKind.APP_WIDGET
    val rightSaved = side("R", default.right, appRight)
    val right = rightSaved.filter(::shared).ifEmpty { default.right.filter(::shared).ifEmpty { listOf(rightSaved.first()) } }
    return SplitStacks(
        left, right,
        leftApp = appLeft.takeIf { WidgetKind.APP_WIDGET in left },
        rightApp = appRight.takeIf { WidgetKind.APP_WIDGET in right },
        smartLeft = value("SL") == "1" && left.size > 1,
        smartRight = value("SR") == "1" && right.size > 1
    )
}

/** The widgets a stack really shows: Now playing is left out while nothing plays. Never empty. */
fun visibleStack(stack: List<WidgetKind>, nowPlaying: Boolean): List<WidgetKind> {
    val shown = stack.filter { nowPlaying || it != WidgetKind.NOW_PLAYING }
    return shown.ifEmpty { stack.take(1) }
}

/** The next index in a stack when swiping: up goes forward, down goes back, both wrap around. */
fun cycleIndex(current: Int, size: Int, forward: Boolean): Int =
    if (size <= 1) 0 else if (forward) (current + 1) % size else (current - 1 + size) % size

/** True when neither half shows a time widget: the small corner time appears so the time is never missing. */
fun needsCornerTime(left: WidgetKind?, right: WidgetKind?): Boolean = left?.showsTime != true && right?.showsTime != true

/**
 * The widgets that can still be added to [side]: not already in its stack, and not in the other stack either (a widget lives on one side only, so
 * a Month on the left is not offered on the right).
 */
fun availableToAdd(stacks: SplitStacks, side: SplitSide): List<WidgetKind> {
    val other = stacks.of(if (side == SplitSide.LEFT) SplitSide.RIGHT else SplitSide.LEFT)
    // App widgets are added from the sheet's Apps section (one per stack), not as a plain tile.
    return WidgetKind.entries.filter { it != WidgetKind.APP_WIDGET && it !in stacks.of(side) && it !in other }
}

/** Adds a widget to the end of a stack (not twice). */
fun addWidget(stack: List<WidgetKind>, kind: WidgetKind): List<WidgetKind> = if (kind in stack) stack else stack + kind

/** Removes a widget, but never the last one: a half always shows something. */
fun removeWidget(stack: List<WidgetKind>, kind: WidgetKind): List<WidgetKind> = if (stack.size <= 1) stack else stack - kind

/** Moves the widget at [from] to [to] (drag to reorder). */
fun moveWidget(stack: List<WidgetKind>, from: Int, to: Int): List<WidgetKind> {
    if (from !in stack.indices || to !in stack.indices || from == to) return stack
    return stack.toMutableList().also { it.add(to, it.removeAt(from)) }
}

/** How a swipe looks at [progress] (0 at rest, 1 when the next widget has arrived): the old one fades out fast, the new one fades in and loses its blur. */
data class SwipeLook(val outgoingAlpha: Float, val incomingAlpha: Float, val incomingBlurDp: Float)

fun swipeLook(progress: Float, outgoingSlope: Float, incomingSlope: Float, blurMaxDp: Float): SwipeLook {
    val p = progress.coerceIn(0f, 1f)
    return SwipeLook(
        outgoingAlpha = (1f - outgoingSlope * p).coerceIn(0f, 1f),
        incomingAlpha = (incomingSlope * p).coerceIn(0f, 1f),
        incomingBlurDp = (1f - p) * blurMaxDp
    )
}
