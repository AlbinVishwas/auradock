package com.auradock.ui.aura

import android.content.Context
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.auradock.ui.theme.AuraDockAura
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockTypography
import kotlinx.coroutines.delay

/** True when Android's "Remove animations" is on (animator duration scale 0): the aura then shows its end state straight away. */
fun animationsRemoved(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

@Composable
fun rememberAnimationsRemoved(): Boolean {
    val context = LocalContext.current
    return remember(context) { animationsRemoved(context) }
}

/** How dark the content behind the full sequence is at [frame] (0 = untouched, 1 = black). */
internal fun backdropDim(frame: AuraFrame): Float {
    val p = frame.progress
    val to = AuraDockMotion.AuraDimTo
    return when (frame.phase) {
        AuraPhase.DIM -> to * p
        AuraPhase.RISE, AuraPhase.SWIRL, AuraPhase.BLOOM -> to
        AuraPhase.COLLAPSE -> to + (1f - to) * p
        AuraPhase.RESULT -> 1f
        AuraPhase.EXIT -> if (frame.success == true) 1f - p else to * (1f - p)
        AuraPhase.DONE -> 0f
    }
}

/**
 * Blurs and dims what is behind a playing full-sequence aura ([run] null: untouched). The blur is API 31+; older phones only dim (the dim
 * itself is drawn by [AuraOverlay]). It reads the clock in the layer block only, so it redraws without recomposing.
 */
fun Modifier.auraBackdrop(run: AuraRun?): Modifier =
    if (run == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) this
    else this.graphicsLayer {
        val share = (backdropDim(run.frame()) / AuraDockMotion.AuraDimTo).coerceIn(0f, 1f)
        val radius = AuraDockAura.BackdropBlur.toPx() * share
        renderEffect = if (radius < 0.5f) null else RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP).asComposeRenderEffect()
    }

/**
 * The full sequence on top of a screen: the backdrop dims, the glow rises from [origin] and swirls behind a small spinner and [status]; on
 * success it blooms, collapses to black and leaves a dot and [result]; on failure it just fades. Touches are held while it plays.
 * [onDone] runs once when it has finished. With animations removed, only the end state ([result] with its dot) shows, briefly.
 */
@Composable
fun AuraOverlay(
    run: AuraRun,
    status: String,
    result: String?,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    origin: AuraOrigin = AuraOrigin.BOTTOM,
    reducedMotion: Boolean = rememberAnimationsRemoved()
) {
    val done by rememberUpdatedState(onDone)
    if (reducedMotion) {
        // The end state straight away: the dot and the result line on black, then gone. A failure shows nothing.
        LaunchedEffect(run, run.outcome) {
            val outcome = run.outcome ?: return@LaunchedEffect
            if (outcome.success && result != null) delay(AuraDockMotion.AuraResultHold.toLong())
            done()
        }
        if (run.outcome?.success == true && result != null) {
            Box(modifier.fillMaxSize().background(AuraDockAura.Black).pointerInput(Unit) {}, contentAlignment = Alignment.Center) {
                ResultLine(result, alpha = { 1f })
            }
        }
        return
    }
    AuraClock(run) { done() }
    val phase by remember(run) { derivedStateOf { run.frame().phase } }
    Box(
        modifier
            .fillMaxSize()
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } }
            .drawBehind { drawRect(AuraDockAura.Black, alpha = backdropDim(run.frame()).coerceIn(0f, 1f)) }
    ) {
        AuraGlow(run, Modifier.fillMaxSize(), origin)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when (phase) {
                AuraPhase.RISE, AuraPhase.SWIRL -> StatusLine(run, status, alpha = {
                    val f = run.frame()
                    if (f.phase == AuraPhase.RISE) f.progress else 1f
                })
                AuraPhase.COLLAPSE, AuraPhase.RESULT, AuraPhase.EXIT -> if (run.frame().success == true && result != null) {
                    ResultLine(result, alpha = {
                        val f = run.frame()
                        when (f.phase) {
                            AuraPhase.COLLAPSE -> f.progress
                            AuraPhase.EXIT -> 1f - f.progress
                            else -> 1f
                        }
                    })
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun StatusLine(run: AuraRun, text: String, alpha: () -> Float) {
    Column(
        Modifier.graphicsLayer { this.alpha = alpha() }.semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AuraDockAura.LineGap)
    ) {
        Spinner(run)
        Text(text, style = AuraDockTypography.Body, color = AuraDockColors.DockText, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ResultLine(text: String, alpha: () -> Float) {
    Column(
        Modifier.graphicsLayer { this.alpha = alpha() }.semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AuraDockAura.LineGap)
    ) {
        Box(Modifier.size(AuraDockAura.Dot).background(AuraDockAura.Coral, CircleShape))
        Text(text, style = AuraDockTypography.Body, color = AuraDockColors.DockText, textAlign = TextAlign.Center)
    }
}

/** A small thin arc turning slowly. Its angle comes from the aura's clock, read in the draw phase only. */
@Composable
private fun Spinner(run: AuraRun) {
    val stroke = with(LocalDensity.current) { AuraDockAura.SpinnerStroke.toPx() }
    Canvas(Modifier.size(AuraDockAura.Spinner)) {
        val turn = (run.elapsedMs.toFloat() / AuraDockMotion.AuraSpinnerTurn) % 1f
        drawArc(
            color = AuraDockAura.Cream, startAngle = turn * 360f, sweepAngle = 270f, useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(stroke / 2, stroke / 2),
            size = Size(size.width - stroke, size.height - stroke),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }
}

/**
 * The app's real waits ([AuraWaits]): the current one as a playing [AuraRun], or null. One run per wait; its outcome is fed in when the wait
 * ends. In red night mode no run is made (the wait is cleared at once), as the aura never shows there.
 */
@Composable
fun rememberAuraWaitRun(waits: AuraWaits, nightRed: Boolean): Pair<AuraWait, AuraRun>? {
    val wait by waits.current.collectAsState()
    val w = wait ?: return null
    if (nightRed) {
        LaunchedEffect(w.id) { waits.clear(w.id) }
        return null
    }
    val run = remember(w.id) { AuraRun(AuraKind.FULL, w.swirlMaxMs) }
    LaunchedEffect(w.id, w.success) { w.success?.let { run.finish(it) } }
    return w to run
}

/** Draws [current]'s overlay and clears the wait when it has played. */
@Composable
fun AuraWaitOverlay(waits: AuraWaits, current: Pair<AuraWait, AuraRun>?) {
    val (wait, run) = current ?: return
    androidx.compose.runtime.key(wait.id) {
        AuraOverlay(run = run, status = wait.status, result = wait.result, onDone = { waits.clear(wait.id) })
    }
}
