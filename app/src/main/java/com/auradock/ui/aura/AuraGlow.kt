package com.auradock.ui.aura

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.toArgb
import com.auradock.ui.theme.AuraDockAura
import com.auradock.ui.theme.AuraDockMotion
import kotlin.math.max
import kotlin.math.sin

/**
 * One playing aura: its kind, its clock and its outcome. The clock ([elapsedMs]) moves every frame, but only draw lambdas and
 * [phase]-derived state read it, so a frame redraws the glow and never recomposes the screen.
 */
@Stable
class AuraRun(val kind: AuraKind, private val swirlMaxMs: Long? = null) {
    var elapsedMs by mutableLongStateOf(0L)
        internal set
    var outcome by mutableStateOf<AuraOutcome?>(null)
        private set

    /** The wait ended. The first call wins; later ones are ignored. */
    fun finish(success: Boolean) {
        if (outcome == null) outcome = AuraOutcome(elapsedMs, success)
    }

    fun frame(): AuraFrame = AuraTimeline.frame(kind, elapsedMs, outcome, swirlMaxMs)
}

/**
 * Drives [run]'s clock from the frame clock until the sequence is [AuraPhase.DONE], then calls [onDone] once. Frames only come while the
 * window is drawing, so an aura off screen (screen off, app in the background) is paused for free.
 */
@Composable
fun AuraClock(run: AuraRun, onDone: () -> Unit) {
    LaunchedEffect(run) {
        val start = withFrameMillis { it }
        var last: AuraPhase? = null
        while (true) {
            withFrameMillis { run.elapsedMs = it - start }
            val phase = run.frame().phase
            if (phase != last && com.auradock.BuildConfig.DEBUG) {
                android.util.Log.d("Aura", "${run.kind} ${phase} at ${run.elapsedMs} ms") // phase codes and times only, for AURA_CHECK
                last = phase
            }
            if (phase == AuraPhase.DONE) break
        }
        onDone()
    }
}

/** How much of the glow shows, and how far it reaches from its edge (in screen heights), for [frame]. */
internal data class GlowLevel(val alpha: Float, val reach: Float)

private const val BLOOM_REACH = 1.8f

internal fun glowLevel(kind: AuraKind, frame: AuraFrame): GlowLevel {
    val e = AuraDockMotion.EasingStandBy.transform(frame.progress)
    val swirl = AuraDockAura.SwirlReach
    return when (frame.phase) {
        AuraPhase.DIM, AuraPhase.RESULT, AuraPhase.DONE -> GlowLevel(0f, 0f)
        AuraPhase.RISE -> GlowLevel(e, swirl * e)
        AuraPhase.SWIRL -> GlowLevel(1f, swirl)
        AuraPhase.BLOOM -> GlowLevel(1f, swirl + (BLOOM_REACH - swirl) * e)
        AuraPhase.COLLAPSE -> GlowLevel(1f - e, BLOOM_REACH)
        AuraPhase.EXIT -> when {
            kind == AuraKind.DOCK_ENTRY -> GlowLevel(1f - e, BLOOM_REACH)
            frame.success == false -> GlowLevel(1f - e, swirl) // a failure: the swirl just fades out, no bloom
            else -> GlowLevel(0f, 0f) // after a success the glow is already gone; only the result fades
        }
    }
}

/**
 * The glow itself: 3–4 soft colour blobs (coral, light coral, amber and a cream core) moving slowly, rising from [origin]. On API 33+
 * an AGSL mesh gradient with a slight liquid warp; on API 26–32, three radial gradients on slow sine paths. Never drawn in red night mode or
 * with animations off: callers check [AuraGate] first.
 */
@Composable
fun AuraGlow(run: AuraRun, modifier: Modifier = Modifier, origin: AuraOrigin = AuraOrigin.BOTTOM, intensity: Float = 1f) {
    Box(
        modifier.drawWithCache {
            val fromTop = if (origin == AuraOrigin.TOP) 1f else 0f
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val shader = AuraShader.make()
                val brush = ShaderBrush(shader)
                onDrawBehind {
                    val level = glowLevel(run.kind, run.frame())
                    if (level.alpha <= 0f) return@onDrawBehind
                    AuraShader.set(shader, size.width, size.height, run.elapsedMs / AuraDockMotion.AuraSwirlTimeScale, level.reach,
                        level.alpha * intensity, fromTop)
                    // The glow is nil past 1.6 x its reach (plus a little) from the edge, so only that band is shaded: far fewer pixels while it rises.
                    val band = (AuraShader.bandShare(level.reach) * size.height).coerceAtMost(size.height)
                    val top = if (fromTop == 1f) 0f else size.height - band
                    drawRect(brush, topLeft = Offset(0f, top), size = androidx.compose.ui.geometry.Size(size.width, band))
                }
            } else {
                onDrawBehind {
                    val level = glowLevel(run.kind, run.frame())
                    if (level.alpha <= 0f) return@onDrawBehind
                    val t = run.elapsedMs / AuraDockMotion.AuraSwirlTimeScale
                    val h = size.height
                    val reachPx = max(level.reach * h, 1f)
                    fun y(share: Float) = if (fromTop == 1f) share * reachPx else h - share * reachPx
                    val blobs = listOf(
                        Triple(AuraDockAura.Coral, 0.30f + 0.12f * sin(t * 0.31f), 0.40f + 0.15f * sin(t * 0.23f + 1f)),
                        Triple(AuraDockAura.Amber, 0.70f + 0.12f * sin(t * 0.27f + 2f), 0.45f + 0.15f * sin(t * 0.29f + 3f)),
                        Triple(AuraDockAura.CoralLight, 0.50f + 0.18f * sin(t * 0.21f + 4f), 0.25f + 0.12f * sin(t * 0.33f + 5f))
                    )
                    val radius = 0.35f * size.width * 0.6f + 0.6f * reachPx
                    for ((color, x, yy) in blobs) {
                        val centre = Offset(x * size.width, y(yy))
                        drawRect(Brush.radialGradient(listOf(color.copy(alpha = level.alpha * intensity), Color.Transparent), centre, radius))
                    }
                }
            }
        }
    )
}

/** The AGSL source and its uniforms. Coordinates: y measured from the origin edge, in screen heights; x in the same unit. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object AuraShader {
    private const val SRC = """
        uniform float2 res;
        uniform float t;
        uniform float reach;
        uniform float alpha;
        uniform float fromTop;
        uniform float core;
        layout(color) uniform half4 c0;
        layout(color) uniform half4 c1;
        layout(color) uniform half4 c2;
        layout(color) uniform half4 c3;

        half4 main(float2 p) {
            float2 uv = p / res;
            float aspect = res.x / res.y;
            float y = mix(1.0 - uv.y, uv.y, fromTop);
            float2 q = float2(uv.x * aspect, y);
            q += 0.035 * float2(sin(q.y * 6.0 + t * 0.9), cos(q.x * 5.0 - t * 0.7));
            float h = max(reach, 0.001);
            float2 b0 = float2(aspect * (0.30 + 0.12 * sin(t * 0.31)),       h * (0.40 + 0.15 * sin(t * 0.23 + 1.0)));
            float2 b1 = float2(aspect * (0.70 + 0.12 * sin(t * 0.27 + 2.0)), h * (0.45 + 0.15 * sin(t * 0.29 + 3.0)));
            float2 b2 = float2(aspect * (0.50 + 0.18 * sin(t * 0.21 + 4.0)), h * (0.25 + 0.12 * sin(t * 0.33 + 5.0)));
            float2 b3 = float2(aspect * (0.50 + 0.10 * sin(t * 0.37 + 0.5)), h * (0.12 + 0.06 * sin(t * 0.41)));
            float r = 0.21 * aspect + 0.6 * h;
            float k = 1.0 / (r * r * 0.5);
            float w0 = exp(-dot(q - b0, q - b0) * k);
            float w1 = exp(-dot(q - b1, q - b1) * k);
            float w2 = exp(-dot(q - b2, q - b2) * k);
            float w3 = exp(-dot(q - b3, q - b3) * k * 1.6) * core;
            float sum = w0 + w1 + w2 + w3;
            half3 col = (c0.rgb * w0 + c1.rgb * w1 + c2.rgb * w2 + c3.rgb * w3) / max(sum, 0.0001);
            float a = clamp(sum, 0.0, 1.0) * alpha;
            a *= 1.0 - smoothstep(h * 0.5, h * 1.6 + 0.05, y);
            return half4(col * a, a);
        }
    """

    /** How much of the screen's height, from the origin edge, the glow can reach at [reach] (matches the shader's fall-off). */
    fun bandShare(reach: Float): Float = (max(reach, 0.001f) * 1.6f + 0.05f).coerceAtMost(1f)

    fun make(): RuntimeShader = RuntimeShader(SRC).apply {
        val c = AuraDockAura.Blobs
        setColorUniform("c0", c[0].toArgb())
        setColorUniform("c1", c[2].toArgb())
        setColorUniform("c2", c[1].toArgb())
        setColorUniform("c3", c[3].toArgb())
        setFloatUniform("core", AuraDockAura.CoreStrength)
    }

    fun set(shader: RuntimeShader, w: Float, h: Float, t: Float, reach: Float, alpha: Float, fromTop: Float) {
        shader.setFloatUniform("res", w, h)
        shader.setFloatUniform("t", t)
        shader.setFloatUniform("reach", reach)
        shader.setFloatUniform("alpha", alpha.coerceIn(0f, 1f))
        shader.setFloatUniform("fromTop", fromTop)
    }
}
