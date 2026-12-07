package com.auradock.dock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import com.auradock.dock.world.GeoPoint
import com.auradock.dock.world.Solar
import com.auradock.dock.world.WorldCities
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockDockLayout
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockSolar
import com.auradock.ui.theme.AuraDockTypography
import java.time.ZoneId
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

/** The four skies of the Solar face, one per time of day. */
enum class SolarPhase { NIGHT, DAWN, DAY, DUSK }

/** The sky's top and bottom colour. */
data class SkyColors(val top: Color, val bottom: Color)

/** The sky at each [SolarPhase] (named colours in [AuraDockColors]). */
fun skyOf(phase: SolarPhase): SkyColors = when (phase) {
    SolarPhase.NIGHT -> SkyColors(AuraDockColors.SolarNightTop, AuraDockColors.SolarNightBottom)
    SolarPhase.DAWN -> SkyColors(AuraDockColors.SolarDawnTop, AuraDockColors.SolarDawnBottom)
    SolarPhase.DAY -> SkyColors(AuraDockColors.SolarDayTop, AuraDockColors.SolarDayBottom)
    SolarPhase.DUSK -> SkyColors(AuraDockColors.SolarDuskTop, AuraDockColors.SolarDuskBottom)
}

/**
 * The two stops the sky is between at a sun height of [elevationDeg] degrees, and how far it is from the first to the second (0..1). Night
 * at or below [AuraDockSolar.NightBelow], dawn ([rising]) or dusk at [AuraDockSolar.TwilightAt], day at or above [AuraDockSolar.DayAbove].
 */
fun solarStops(elevationDeg: Double, rising: Boolean): Triple<SolarPhase, SolarPhase, Float> {
    val twilight = if (rising) SolarPhase.DAWN else SolarPhase.DUSK
    return when {
        elevationDeg <= AuraDockSolar.NightBelow -> Triple(SolarPhase.NIGHT, SolarPhase.NIGHT, 0f)
        elevationDeg < AuraDockSolar.TwilightAt ->
            Triple(SolarPhase.NIGHT, twilight, ((elevationDeg - AuraDockSolar.NightBelow) / (AuraDockSolar.TwilightAt - AuraDockSolar.NightBelow)).toFloat())
        elevationDeg < AuraDockSolar.DayAbove ->
            Triple(twilight, SolarPhase.DAY, ((elevationDeg - AuraDockSolar.TwilightAt) / (AuraDockSolar.DayAbove - AuraDockSolar.TwilightAt)).toFloat())
        else -> Triple(SolarPhase.DAY, SolarPhase.DAY, 0f)
    }
}

/** The sky at a sun height of [elevationDeg]: the two neighbouring stops blended, so it changes continuously as the sun moves. */
fun solarSky(elevationDeg: Double, rising: Boolean): SkyColors {
    val (from, to, t) = solarStops(elevationDeg, rising)
    val a = skyOf(from)
    val b = skyOf(to)
    return SkyColors(lerp(a.top, b.top, t), lerp(a.bottom, b.bottom, t))
}

/** The sun's height above the horizon at [point] at [millis], in degrees (below 0: under the horizon). */
fun sunElevation(millis: Long, point: GeoPoint): Double =
    Math.toDegrees(asin(Solar.sineAltitude(Solar.at(millis), point.lat, point.lon).coerceIn(-1.0, 1.0)))

/** Whether the sun is rising at [point] (morning: dawn) rather than setting (evening: dusk), from its height ten minutes on. */
fun sunRising(millis: Long, point: GeoPoint): Boolean = sunElevation(millis + RISING_LOOKAHEAD_MS, point) > sunElevation(millis, point)

private const val RISING_LOOKAHEAD_MS = 10 * 60_000L

/** Where Solar follows the sun: the weather location, or with none the time zone's city (as [com.auradock.dock.world.dockIsNight] does). */
fun solarPoint(timeMillis: Long, home: GeoPoint?, zone: ZoneId): GeoPoint = home ?: WorldCities.forZone(zone, timeMillis).point

/**
 * How much of the black the sky fades in from is still drawn, [elapsedMillis] after the face opened: 1 at first, 0 after
 * [AuraDockMotion.SolarFadeIn], on [AuraDockMotion.EasingStandBy].
 */
fun solarFadeAlpha(elapsedMillis: Long): Float {
    val t = (elapsedMillis.toFloat() / AuraDockMotion.SolarFadeIn).coerceIn(0f, 1f)
    return 1f - AuraDockMotion.EasingStandBy.transform(t)
}

/**
 * Solar's sky (StandBy Build 2): a full-screen soft top-to-bottom gradient that follows the sun's height at [point]. Drawn as the face's own
 * background inside the dock's burn-in drift, so the large fill shifts with it. On opening it fades in from black over
 * [AuraDockMotion.SolarFadeIn]; the fade is a draw-phase read, so it only redraws.
 */
@Composable
fun SolarSky(timeMillis: Long, point: GeoPoint, modifier: Modifier = Modifier) {
    val still = LocalStillDock.current
    // A preview card always shows the dusk sky: by day the real one is lime and teal, which reads as a different product in a list.
    val picture = LocalDockPreview.current
    val sky = remember(timeMillis, point, picture) { if (picture) skyOf(SolarPhase.DUSK) else solarSky(sunElevation(timeMillis, point), sunRising(timeMillis, point)) }
    var fade by remember { mutableFloatStateOf(if (still) 0f else 1f) }
    LaunchedEffect(Unit) {
        val start = androidx.compose.runtime.withFrameNanos { it }
        while (fade > 0f) {
            androidx.compose.runtime.withFrameNanos { now -> fade = solarFadeAlpha((now - start) / 1_000_000L) }
        }
    }
    Box(
        modifier.fillMaxSize().drawBehind {
            drawRect(Brush.verticalGradient(listOf(sky.top, sky.bottom)))
            if (fade > 0f) drawRect(AuraDockColors.SolarFadeFrom, alpha = fade)
        }
    )
}

/**
 * Solar's time and glyph, over [SolarSky]: the time huge, thin (Host Grotesk Light) and centred, near-white at [AuraDockSolar.TimeAlpha],
 * rolling as the other clocks do; a small sun (by day) or moon (sun under the horizon) at the top centre, drawn on a Canvas, in the
 * face's [accent] once one is picked.
 */
@Composable
fun SolarTime(timeMillis: Long, use24Hour: Boolean, sunUp: Boolean, modifier: Modifier = Modifier, accent: Color? = null) {
    val text = remember(timeMillis, use24Hour) { boldTimeString(timeMillis, use24Hour) }
    val measurer = rememberTextMeasurer()
    val ink = AuraDockColors.SolarTime.copy(alpha = AuraDockSolar.TimeAlpha)
    val glyph = accent?.copy(alpha = AuraDockSolar.TimeAlpha) ?: ink
    Box(modifier.fillMaxSize()) {
        SunOrMoon(sunUp, glyph, Modifier.align(Alignment.TopCenter).padding(top = AuraDockSolar.GlyphTop).size(AuraDockSolar.Glyph))
        BoxWithConstraints(
            Modifier.fillMaxSize().padding(horizontal = AuraDockDockLayout.screenPadding, vertical = AuraDockDockLayout.safeVertical),
            contentAlignment = Alignment.Center
        ) {
            val fixed = Density(LocalDensity.current.density, fontScale = 1f)
            val style = AuraDockTypography.SolarTime
            val widest = text.map { if (it == ':') ':' else '0' }.joinToString("")
            val refPx = with(fixed) { style.fontSize.toPx() }
            val widthAtRef = remember(widest, fixed) { measurer.measure(widest, style, softWrap = false, density = fixed).size.width.toFloat() }
            val byHeight = constraints.maxHeight * AuraDockSolar.TimeHeightShare / AuraDockSolar.CapEm
            val byWidth = if (widthAtRef > 0f) constraints.maxWidth * AuraDockSolar.TimeWidthShare * refPx / widthAtRef else byHeight
            val em = minOf(byHeight, byWidth)
            val capPx = em * AuraDockSolar.CapEm
            RollingText(
                text = text,
                style = style.copy(fontSize = with(fixed) { em.toSp() }),
                color = ink,
                softWrap = false,
                maxLines = 1,
                modifier = Modifier.layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity, maxWidth = Constraints.Infinity))
                    val height = capPx.toInt()
                    layout(placeable.width, height) { placeable.place(0, -(placeable[FirstBaseline] - height)) }
                }
            )
        }
    }
}

/** A small sun (a disc and eight rays) or a crescent moon, in [color]. */
@Composable
private fun SunOrMoon(sunUp: Boolean, color: Color, modifier: Modifier) {
    Canvas(modifier.semantics { contentDescription = if (sunUp) "Sun" else "Moon" }) {
        val r = size.minDimension / 2f
        val c = center
        if (sunUp) {
            drawCircle(color, r * AuraDockSolar.SunCore, c)
            val stroke = AuraDockSolar.RayStroke.toPx()
            for (i in 0 until 8) {
                val a = Math.toRadians(i * 45.0)
                val dx = sin(a).toFloat()
                val dy = -cos(a).toFloat()
                drawLine(color, Offset(c.x + dx * r * AuraDockSolar.RayFrom, c.y + dy * r * AuraDockSolar.RayFrom), Offset(c.x + dx * (r - stroke / 2), c.y + dy * (r - stroke / 2)), stroke, StrokeCap.Round)
            }
        } else {
            val disc = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
            val cut = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(c.x + r * AuraDockSolar.MoonCut, c.y - r * AuraDockSolar.MoonCut), r)) }
            drawPath(Path().apply { op(disc, cut, PathOperation.Difference) }, color)
        }
    }
}
