package com.auradock.dock.menu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockVoice
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The sample count of the blob's outline: enough to read as a smooth curve at 64 dp. */
private const val BlobPoints = 72

/**
 * The blob's radius at [angle] for a morph [phase] (0 to 2 pi, then it repeats exactly): 1 plus three sine terms of 2, 3 and 4 lobes whose
 * phases turn at 1, 2 and 3 times the morph speed (so the loop closes), their swings adding up to at most [AuraDockVoice.Wobble].
 * Always between 1 - Wobble and 1 + Wobble.
 */
internal fun blobRadius(angle: Float, phase: Float): Float {
    val w = AuraDockVoice.Wobble
    return 1f + w * (0.5f * sin(2 * angle + phase) + 0.3f * sin(3 * angle - 2 * phase + 1.3f) + 0.2f * sin(4 * angle + 3 * phase + 2.1f))
}

/**
 * The Siri-style orb (STANDBY_BUILDS Build 8): [AuraDockVoice.Orb] across, at the bottom centre of its parent, a blob that slowly morphs
 * with a turning multi-colour sweep gradient. It fades in and out over [AuraDockMotion.PickerIn] as [visible] changes, and is not composed
 * (so nothing animates) while hidden. The morph and the turn are infinite transitions read in the draw phase only: no recomposition per frame.
 */
@Composable
fun VoiceOrb(visible: Boolean, modifier: Modifier = Modifier) {
    val alpha = remember { Animatable(0f) }
    var composed by remember { mutableStateOf(visible) }
    if (visible) composed = true
    LaunchedEffect(visible) {
        if (visible) {
            alpha.animateTo(1f, tween(AuraDockMotion.PickerIn, easing = AuraDockMotion.EasingStandBy))
        } else {
            alpha.animateTo(0f, tween(AuraDockMotion.PickerIn, easing = AuraDockMotion.EasingStandBy))
            composed = false
        }
    }
    if (!composed) return

    val transition = rememberInfiniteTransition(label = "voiceOrb")
    val morph = transition.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(AuraDockMotion.VoiceOrbMorph, easing = LinearEasing), RepeatMode.Restart), label = "morph")
    val spin = transition.animateFloat(0f, 360f, infiniteRepeatable(tween(AuraDockMotion.VoiceOrbSpin, easing = LinearEasing), RepeatMode.Restart), label = "spin")
    val colours = AuraDockColors.VoiceOrb
    val highlight = AuraDockColors.VoiceOrbHighlight

    Box(modifier.fillMaxSize().padding(bottom = AuraDockVoice.OrbInset), contentAlignment = Alignment.BottomCenter) {
        Canvas(
            Modifier
                .size(AuraDockVoice.Orb)
                .clearAndSetSemantics { }
                .graphicsLayer { this.alpha = alpha.value }
        ) {
            val centre = Offset(size.width / 2f, size.height / 2f)
            // Leave room for the blob's widest swing inside the 64 dp.
            val radius = size.minDimension / 2f / (1f + AuraDockVoice.Wobble)
            val phase = morph.value
            val path = Path()
            for (i in 0..BlobPoints) {
                val angle = (2 * PI * i / BlobPoints).toFloat()
                val r = radius * blobRadius(angle, phase)
                val x = centre.x + r * cos(angle)
                val y = centre.y + r * sin(angle)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            rotate(spin.value, centre) { drawPath(path, Brush.sweepGradient(colours, centre)) }
            // A soft highlight, up and left of centre, so it reads as a sphere.
            drawPath(path, Brush.radialGradient(listOf(highlight, highlight.copy(alpha = 0f)), Offset(centre.x - radius * 0.3f, centre.y - radius * 0.35f), radius))
        }
    }
}
