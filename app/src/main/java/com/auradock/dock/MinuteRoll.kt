package com.auradock.dock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import com.auradock.ui.theme.AuraDockMotion

/**
 * The slots of [new] that roll when the time changes from [old] to [new] (docs/design/MOTION_STUDY.md §1): the indices whose
 * character changes. When the length changes (9:59 → 10:00) every slot moves, since nothing stays in its place. The colon
 * never rolls.
 */
fun changedSlots(old: String, new: String): Set<Int> =
    new.indices.filter { i -> new[i] != ':' && (old.length != new.length || old[i] != new[i]) }.toSet()

/** The slots of [old] that roll away: the same changed slots, or all of them when the length changes. The colon never rolls. */
internal fun leavingSlots(old: String, new: String): Set<Int> =
    if (old.length == new.length) changedSlots(old, new) else old.indices.filter { old[it] != ':' }.toSet()

/**
 * One minute roll: from the text shown before ([from], null when nothing rolls) to [to]. [progress] runs 0 → 1 over
 * [AuraDockMotion.MinuteRoll] on [AuraDockMotion.EasingStandBy]; it is read in draw code only, so the frames redraw without recomposing.
 */
@Stable
class MinuteRollState internal constructor(val from: String?, val to: String, val progress: Animatable<Float, AnimationVector1D>) {
    val changed: Set<Int> = from?.let { changedSlots(it, to) } ?: emptySet()
    val leaving: Set<Int> = from?.let { leavingSlots(it, to) } ?: emptySet()
}

/** Starts a roll every time [text] changes. The first text shows at rest. */
@Composable
fun rememberMinuteRoll(text: String): MinuteRollState {
    val last = remember { arrayOf(text) }
    val roll = remember(text) {
        val from = last[0].takeIf { it != text }
        last[0] = text
        MinuteRollState(from, text, Animatable(if (from == null) 1f else 0f))
    }
    LaunchedEffect(roll) {
        if (roll.progress.value < 1f) roll.progress.animateTo(1f, tween(AuraDockMotion.MinuteRoll, easing = AuraDockMotion.EasingStandBy))
    }
    return roll
}

/** The last two layouts a [RollingText] got, so the old text can be drawn while it rolls away. */
private class RollLayouts {
    var previous: TextLayoutResult? = null
    var current: TextLayoutResult? = null

    fun put(layout: TextLayoutResult) {
        if (current?.layoutInput?.text?.text != layout.layoutInput.text.text) previous = current
        current = layout
    }
}

/**
 * A one-line [Text] whose characters roll when they change, as the Bold clock's digits do: the old character moves straight up
 * and the new one rises into its place, together, with no fade or scale. They travel the height of the digits' ink and are clipped
 * to it, so the roll stays inside the clock's own line and never crosses the text around it. Characters that do not change stay
 * still (or glide sideways when the new text moves them). At rest it is the plain [Text], drawn exactly as before.
 */
@Composable
fun RollingText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    softWrap: Boolean = true
) {
    val roll = rememberMinuteRoll(text)
    val layouts = remember { RollLayouts() }
    val ink = color.takeOrElse { style.color.takeOrElse { LocalContentColor.current } }
    Text(
        text = text,
        style = style,
        color = color,
        maxLines = maxLines,
        softWrap = softWrap,
        onTextLayout = { layouts.put(it) },
        modifier = modifier.drawWithContent {
            val p = roll.progress.value // read here, so each frame only redraws
            val from = roll.from
            val old = layouts.previous
            val new = layouts.current
            if (p >= 1f || from == null || old == null || new == null ||
                old.layoutInput.text.text != from || new.layoutInput.text.text != roll.to
            ) {
                drawContent()
            } else {
                drawRoll(roll, old, new, ink, p)
            }
        }
    )
}

/** The left and right edge of slot [i] in [layout]: the slots tile the line, and the first and last reach past the ends. */
private fun ContentDrawScope.slotEdges(layout: TextLayoutResult, i: Int): Pair<Float, Float> {
    val n = layout.layoutInput.text.length
    val left = if (i == 0) -size.width else layout.getBoundingBox(i).left
    val right = if (i == n - 1) 2 * size.width else layout.getBoundingBox(i + 1).left
    return left to right
}

private fun ContentDrawScope.drawRoll(roll: MinuteRollState, old: TextLayoutResult, new: TextLayoutResult, ink: Color, p: Float) {
    // The band the rolling characters travel in: the ink of both texts, top to bottom.
    val oldInk = old.getPathForRange(0, old.layoutInput.text.length).getBounds()
    val newInk = new.getPathForRange(0, new.layoutInput.text.length).getBounds()
    val top = minOf(oldInk.top, newInk.top)
    val bottom = maxOf(oldInk.bottom, newInk.bottom)
    val travel = bottom - top
    val from = old.layoutInput.text.text
    val to = new.layoutInput.text.text
    to.indices.forEach { i ->
        val (l, r) = slotEdges(new, i)
        if (i in roll.changed) {
            clipRect(l, top, r, bottom) { translate(0f, travel * (1f - p)) { this@drawRoll.drawContent() } }
        } else {
            // Unchanged: still when it sits where it sat, else it glides from its old place to the new one.
            // The colon may sit at another index when the length changes (9:59 → 10:00).
            val j = if (to[i] == ':') from.indexOf(':') else i
            val dx = if (j in from.indices) (old.getBoundingBox(j).left - new.getBoundingBox(i).left) * (1f - p) else 0f
            translate(dx, 0f) { clipRect(l, -size.height, r, 2 * size.height) { this@drawRoll.drawContent() } }
        }
    }
    roll.leaving.forEach { i ->
        val (l, r) = slotEdges(old, i)
        clipRect(l, top, r, bottom) { drawText(old, color = ink, topLeft = Offset(0f, -travel * p)) }
    }
}
