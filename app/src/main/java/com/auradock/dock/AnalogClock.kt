package com.auradock.dock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import com.auradock.ui.theme.AuraDockAnalog
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockDockLayout
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockTypography
import java.time.Instant
import java.time.ZoneId
import kotlin.math.cos
import kotlin.math.sin

/** Where Analog's hands point, in degrees clockwise from 12. */
data class HandAngles(val hour: Float, val minute: Float, val second: Float)

/**
 * The hands for [millis]: the hour hand moves on with each minute (half a degree a minute), the minute hand steps once a minute (it does
 * not creep with the seconds), and the second hand sweeps, to the millisecond.
 */
fun analogAngles(millis: Long, zone: ZoneId = ZoneId.systemDefault()): HandAngles {
    val t = Instant.ofEpochMilli(millis).atZone(zone)
    return HandAngles(
        hour = ((t.hour % 12) + t.minute / 60f) * 30f,
        minute = t.minute * 6f,
        second = (t.second + t.nano / 1_000_000_000f) * 6f
    )
}

/** Where to animate a hand to so it takes the short way round from [from] to [to] (12 is crossed forwards, never backwards round the dial). */
internal fun shortestTarget(from: Float, to: Float): Float {
    var delta = (to - from) % 360f
    if (delta > 180f) delta -= 360f
    if (delta <= -180f) delta += 360f
    return from + delta
}

/** Whether Analog draws its second hand: never at night (StandBy Build 2), so nothing moves on the bedside dock. */
fun analogShowsSecondHand(night: Boolean): Boolean = !night

/**
 * Analog (StandBy Build 2): a full-height dial, centred. Sixty fine minute ticks (hour ticks longer), numerals 1 to 12 in Fredoka,
 * near-white hour and minute hands with rounded ends, and a thin second hand in the face's [accent] with a small hub.
 *
 * Motion: the second hand sweeps smoothly (its angle is a draw-phase state updated each frame, so only the dial redraws; nothing recomposes);
 * the hour and minute hands step to each new minute over [AuraDockMotion.AnalogStep] on [AuraDockMotion.EasingStandBy]. At [night] there is
 * no second hand and the near-white tones step down to the night tones.
 */
@Composable
fun AnalogClock(timeMillis: Long, accent: Color, night: Boolean, modifier: Modifier = Modifier, zone: ZoneId = ZoneId.systemDefault()) {
    val target = remember(timeMillis, zone) { analogAngles(timeMillis, zone) }
    val hour = remember { Animatable(target.hour) }
    val minute = remember { Animatable(target.minute) }
    LaunchedEffect(target.hour) { stepTo(hour, target.hour) }
    LaunchedEffect(target.minute) { stepTo(minute, target.minute) }
    val seconds = analogShowsSecondHand(night)
    var second by remember { mutableFloatStateOf(target.second) }
    if (seconds) {
        LaunchedEffect(zone) {
            // Each frame only writes the angle; the dial reads it while drawing. Paused under tests and when animations are off.
            while (true) withInfiniteAnimationFrameNanos { second = analogAngles(System.currentTimeMillis(), zone).second }
        }
    }
    val handColor = if (night) AuraDockColors.AnalogHandNight else AuraDockColors.AnalogHand
    val numeralColor = if (night) AuraDockColors.AnalogNumeralNight else AuraDockColors.AnalogNumeral
    val tickColor = if (night) AuraDockColors.AnalogTickNight else AuraDockColors.AnalogTick
    val measurer = rememberTextMeasurer()

    BoxWithConstraints(
        modifier = modifier.fillMaxSize().padding(vertical = AuraDockDockLayout.safeVertical),
        contentAlignment = Alignment.Center
    ) {
        val fixed = Density(LocalDensity.current.density, fontScale = 1f)
        val radiusPx = minOf(constraints.maxWidth, constraints.maxHeight) / 2f
        val numerals = remember(radiusPx, numeralColor, fixed) {
            val style = AuraDockTypography.AnalogNumeral.copy(fontSize = with(fixed) { (radiusPx * AuraDockAnalog.NumeralSize).toSp() }, color = numeralColor)
            (1..12).map { measurer.measure(it.toString(), style, density = fixed) }
        }
        Canvas(modifier = Modifier.fillMaxSize().semantics { contentDescription = "Analog clock" }) {
            val c = center
            val r = minOf(size.width, size.height) / 2f
            if (r <= 0f) return@Canvas
            for (i in 0 until 60) {
                val isHour = i % 5 == 0
                val length = (if (isHour) AuraDockAnalog.HourTickLength else AuraDockAnalog.MinuteTickLength) * r
                val stroke = (if (isHour) AuraDockAnalog.HourTickStroke else AuraDockAnalog.MinuteTickStroke) * r
                drawLine(tickColor, at(c, i * 6f, r), at(c, i * 6f, r - length), stroke, StrokeCap.Round)
            }
            numerals.forEachIndexed { i, layout ->
                val p = at(c, (i + 1) * 30f, r * AuraDockAnalog.NumeralRadius)
                drawText(layout, topLeft = Offset(p.x - layout.size.width / 2f, p.y - layout.size.height / 2f))
            }
            hand(handColor, c, hour.value, AuraDockAnalog.HourHandLength * r, AuraDockAnalog.HourHandStroke * r)
            hand(handColor, c, minute.value, AuraDockAnalog.MinuteHandLength * r, AuraDockAnalog.MinuteHandStroke * r)
            if (seconds) {
                val a = second
                drawLine(accent, at(c, a + 180f, AuraDockAnalog.SecondHandTail * r), at(c, a, AuraDockAnalog.SecondHandLength * r), AuraDockAnalog.SecondHandStroke * r, StrokeCap.Round)
                drawCircle(accent, AuraDockAnalog.HubRadius * r, c)
            } else {
                drawCircle(handColor, AuraDockAnalog.HubRadius * r, c)
            }
        }
    }
}

/** Steps [hand] to [to] the short way round over [AuraDockMotion.AnalogStep], then settles its value back into 0..360. */
private suspend fun stepTo(hand: Animatable<Float, AnimationVector1D>, to: Float) {
    hand.animateTo(shortestTarget(hand.value, to), AuraDockMotion.tween(AuraDockMotion.AnalogStep, AuraDockMotion.EasingStandBy))
    hand.snapTo(((hand.value % 360f) + 360f) % 360f)
}

/** The point [radius] from [c] at [degrees] clockwise from 12. */
private fun at(c: Offset, degrees: Float, radius: Float): Offset {
    val a = Math.toRadians(degrees.toDouble())
    return Offset(c.x + (sin(a) * radius).toFloat(), c.y - (cos(a) * radius).toFloat())
}

private fun DrawScope.hand(color: Color, c: Offset, degrees: Float, length: Float, width: Float) =
    drawLine(color, c, at(c, degrees, length), width, StrokeCap.Round)
