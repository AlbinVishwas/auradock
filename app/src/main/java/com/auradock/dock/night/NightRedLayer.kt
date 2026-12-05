package com.auradock.dock.night

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockNight

/**
 * Draws everything in the modified layer in red when [active], fading through the colour filter over [AuraDockMotion.NightFade] (2 s).
 *
 * How: the content is drawn into an offscreen layer (`saveLayer`) whose paint carries a [ColorMatrix] colour filter, so every face, widget
 * and caption is recoloured in one place and none of them needs to know. This is used instead of a `RenderEffect` (API 31+) because
 * `saveLayer` with a colour filter works on every API the app supports (26+), so there is no separate fallback to keep in step.
 * While not red (fade at 0) the layer is skipped entirely, so day mode costs nothing.
 *
 * The fade reads its animated value in the draw phase only, so the two seconds of it redraw without recomposing the dock.
 */
@Composable
fun Modifier.nightRedMode(active: Boolean): Modifier {
    val fade = animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = AuraDockMotion.tween(AuraDockMotion.NightFade, AuraDockMotion.EasingLinear),
        label = "nightRed"
    )
    return this.semantics { this[NightRedKey] = active }.then(Modifier.nightRedFilter { fade.value })
}

/** On the red layer's semantics node: whether the dock is meant to be red (for tests; nothing reads it in the app). */
val NightRedKey = SemanticsPropertyKey<Boolean>("NightRed")

/** The red filter at [fraction] (0 = untouched, 1 = fully red), read at draw time. */
fun Modifier.nightRedFilter(fraction: () -> Float): Modifier = drawWithContent {
    drawThroughNightRed(fraction()) { drawContent() }
}

/** Draws [content] at [fraction] of red: untouched at 0 (no layer at all), otherwise into an offscreen layer filtered by [nightRedMatrix]. */
fun DrawScope.drawThroughNightRed(fraction: Float, content: () -> Unit) {
    val f = fraction.coerceIn(0f, 1f)
    if (f <= 0f) {
        content()
    } else {
        drawIntoCanvas { canvas ->
            val paint = Paint().apply { colorFilter = ColorFilter.colorMatrix(nightRedMatrix(f)) }
            canvas.saveLayer(size.toRect(), paint)
            content()
            canvas.restore()
        }
    }
}

private val LUMA_R get() = AuraDockNight.WeightRed
private val LUMA_G get() = AuraDockNight.WeightGreen
private val LUMA_B get() = AuraDockNight.WeightBlue

/**
 * The colour matrix for red night mode at [fraction]: the identity blended toward "brightness into [AuraDockNight.Red]". Blending the matrix
 * values blends the pixels (a matrix is linear), so the fade passes smoothly through colours that are partly red. Alpha is left alone.
 * Translation values are on the 0..255 scale, as Android's ColorMatrix wants.
 */
fun nightRedMatrix(fraction: Float): ColorMatrix {
    val t = fraction.coerceIn(0f, 1f)
    val red = AuraDockNight.Red
    val tint = floatArrayOf(red.red, red.green, red.blue)
    val gain = AuraDockNight.ContrastGain
    val offset = AuraDockNight.ContrastOffset * 255f
    val m = FloatArray(20)
    for (row in 0..2) {
        val base = row * 5
        val identity = FloatArray(5).also { it[row] = 1f }
        val target = floatArrayOf(tint[row] * gain * LUMA_R, tint[row] * gain * LUMA_G, tint[row] * gain * LUMA_B, 0f, tint[row] * offset)
        for (i in 0..4) m[base + i] = identity[i] * (1f - t) + target[i] * t
    }
    m[18] = 1f // alpha out = alpha in
    return ColorMatrix(m)
}
