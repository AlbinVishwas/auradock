package com.auradock.dock

import com.auradock.R
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.res.stringResource
import android.graphics.Paint as NativePaint
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Path as NativePath
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect as NativeRect
import android.graphics.Region
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.auradock.ui.theme.AuraDockDigital
import com.auradock.ui.theme.AuraDockMotion
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.util.lerp
import com.auradock.ui.theme.AuraDockBold
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockDockLayout
import com.auradock.ui.theme.AuraDockTypography
import com.auradock.ui.theme.BoldPalette
import java.time.Instant
import java.time.ZoneId

/**
 * The time as the Bold template writes it: "12:30", "9:41", "10:08" on a 12-hour clock (no leading zero), "07:05" on a
 * 24-hour clock. [use24Hour] follows the phone's setting.
 */
fun boldTimeString(timeMillis: Long, use24Hour: Boolean, zone: ZoneId = ZoneId.systemDefault()): String {
    val t = Instant.ofEpochMilli(timeMillis).atZone(zone)
    val hour = if (use24Hour) t.hour else (t.hour % 12).let { if (it == 0) 12 else it }
    return (if (use24Hour) "%02d".format(hour) else hour.toString()) + ":" + "%02d".format(t.minute)
}

/** Digits are measured at this size (px) to read their ink; the numbers are then divided back to em. */
private const val MEASURE_PX = 1000f

/** The tight pixel bounds of [path] (exact, unlike the control-point bounds a curve's path reports). */
private fun inkBounds(path: NativePath, region: Region, clip: Region): NativeRect {
    region.setPath(path, clip)
    return region.bounds
}

/**
 * The ink of each digit in [typeface], in em, as it is drawn: leaning by its tilt about its own centre, so the layout and the
 * centring see the real shape.
 */
private fun measureInks(faces: Map<Char, Typeface>): Map<Char, Ink> {
    val paint = NativePaint().apply { textSize = MEASURE_PX }
    val clip = Region(-MEASURE_PX.toInt() * 2, -MEASURE_PX.toInt() * 2, MEASURE_PX.toInt() * 2, MEASURE_PX.toInt() * 2)
    val region = Region()
    val path = NativePath()
    val matrix = Matrix()
    return ('0'..'9').associateWith { c ->
        path.rewind()
        paint.typeface = faces.getValue(c)
        paint.getTextPath(c.toString(), 0, 1, 0f, 0f, path)
        val flat = inkBounds(path, region, clip)
        val degrees = AuraDockBold.tiltDegrees(c)
        val cx = flat.exactCenterX()
        val cy = flat.exactCenterY()
        matrix.setRotate(degrees, cx, cy)
        path.transform(matrix)
        val tilted = inkBounds(path, region, clip)
        Ink(
            tilted.left / MEASURE_PX, tilted.top / MEASURE_PX, tilted.right / MEASURE_PX, tilted.bottom / MEASURE_PX,
            degrees = degrees, pivotX = cx / MEASURE_PX, pivotY = cy / MEASURE_PX,
            flatTop = flat.top / MEASURE_PX, flatBottom = flat.bottom / MEASURE_PX,
            flatLeft = flat.left / MEASURE_PX, flatRight = flat.right / MEASURE_PX
        )
    }
}

/**
 * Bold: nothing but the time, as big as the safe area allows. Fredoka Bold digits (rounded, STANDBY_BUILDS), each leaning a little, alternating coral and light coral,
 * each placed by its ink so every pair overlaps by the same amount; the colon is two dots in the gap. The whole time is laid out
 * in landscape coordinates (the dock turns the finished layer when the window is portrait), its combined ink box centred in the
 * safe area, or in the area above the notification strip when there is one. Pure black behind.
 */
@Composable
fun BoldClock(timeMillis: Long, use24Hour: Boolean, modifier: Modifier = Modifier, palette: BoldPalette = BoldPalette.default, safeSide: androidx.compose.ui.unit.Dp = AuraDockBold.SafeSide, safeVertical: androidx.compose.ui.unit.Dp = AuraDockBold.SafeVertical, strip: List<String> = emptyList(), caption: String? = null, alarm: String? = null) {
    val stripShown = strip.isNotEmpty() || caption != null
    val text = remember(timeMillis, use24Hour) { boldTimeString(timeMillis, use24Hour) }
    val resolver = LocalFontFamilyResolver.current
    // Nunito for the digits, except the 1, which keeps its Fredoka shape (Nunito's 1 has a foot).
    val faces = remember(resolver) {
        fun face(style: androidx.compose.ui.text.TextStyle) = resolver.resolve(style.fontFamily, style.fontWeight ?: FontWeight.Normal).value as Typeface
        val main = face(AuraDockTypography.BoldDigits)
        val one = face(AuraDockTypography.BoldDigitOne)
        ('0'..'9').associateWith { if (it == '1') one else main }
    }
    val inks = remember(faces) { measureInks(faces) }

    Column(modifier = modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        // The minute rolls: the digits that change move up one slot as one strip, clipped by the clock's area (MOTION_STUDY §1).
        val roll = rememberMinuteRoll(text)
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            BoldDigits(roll, faces, inks, palette, safeSide, safeVertical, Modifier.fillMaxSize())
            FloatAlarm(alarm, palette, Modifier.align(Alignment.BottomEnd).padding(end = safeSide, bottom = AuraDockDigital.FloatAlarmInset))
        }
        if (stripShown) {
            Column(
                modifier = Modifier.padding(top = AuraDockBold.StripGap, bottom = AuraDockBold.SafeVertical),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AuraDockBold.StripLineGap)
            ) {
                // The held-for-you counts sit next to the last notification line (alone when there is none), a step quieter.
                strip.forEachIndexed { i, line -> BoldStripLine(line, if (i == strip.lastIndex) caption else null) }
                if (strip.isEmpty() && caption != null) Text(text = caption, color = AuraDockColors.HeldCaption, style = AuraDockTypography.BoldStrip, maxLines = 1)
            }
        }
    }
}

/**
 * The time, drawn by ink into whatever area it is given. While [roll] runs, the digits that change roll: the old one moves from
 * its place up by the area's height and the new one rises from the area's height below into its place, together, clipped by the
 * area. Digits that stay glide from their old place and size to the new ones (the ink-centred layout refits every minute); the
 * colon glides with them and never rolls. Every glyph is drawn by the same code as at rest, only moved, so the colours, the
 * translucent overlaps and the frost stay exactly as they are.
 */
@Composable
private fun BoldDigits(roll: MinuteRollState, faces: Map<Char, Typeface>, inks: Map<Char, Ink>, palette: BoldPalette, safeSide: androidx.compose.ui.unit.Dp, safeVertical: androidx.compose.ui.unit.Dp, modifier: Modifier) {
    val plan = remember(roll.to, inks) { planBold(roll.to) { inks.getValue(it) } }
    val fromPlan = remember(roll.from, inks) { roll.from?.let { from -> planBold(from) { inks.getValue(it) } } }
    Canvas(modifier = modifier.graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
        alpha = AuraDockBold.Brightness
    }) {
        val safeW = size.width - 2 * safeSide.toPx()
        val safeH = size.height - 2 * safeVertical.toPx()
        val em = boldFontSizePx(plan, safeW, safeH)
        if (em <= 0f) return@Canvas
        // The combined ink box of the digits and the colon is centred on the area's centre.
        val at = BoldPlacement(plan, size.width / 2f - plan.centerX * em, size.height / 2f - plan.centerY * em, em)
        val paint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
            textSize = em
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        }
        val path = NativePath()
        val frost = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN) }

        // One digit, its pen at (x, originY), at font size fontPx.
        fun digit(d: BoldDigit, tone: androidx.compose.ui.graphics.Color, x: Float, originY: Float, fontPx: Float) {
            paint.textSize = fontPx
            paint.color = tone.copy(alpha = AuraDockBold.DigitAlpha).toArgb()
            drawIntoCanvas { canvas ->
                val c = canvas.nativeCanvas
                path.rewind()
                paint.typeface = faces.getValue(d.char)
                paint.getTextPath(d.char.toString(), 0, 1, x, originY, path)
                // Each digit leans about its own centre.
                c.save()
                c.rotate(d.ink.degrees, x + d.ink.pivotX * fontPx, originY + d.ink.pivotY * fontPx)
                c.drawPath(path, paint)
                // Frosted: a very soft lighter wash from the glyph's top edge, inside the glyph only. No blur, glow or shadow.
                val top = originY + d.ink.flatTop * fontPx
                frost.shader = LinearGradient(
                    0f, top, 0f, top + AuraDockBold.FrostReach * (d.ink.flatBottom - d.ink.flatTop) * fontPx,
                    AuraDockColors.BoldFrost.toArgb(), AuraDockColors.BoldFrost.copy(alpha = 0f).toArgb(), Shader.TileMode.CLAMP
                )
                c.save()
                c.clipPath(path)
                c.drawRect(x + d.ink.flatLeft * fontPx, top, x + d.ink.flatRight * fontPx, originY + d.ink.flatBottom * fontPx, frost)
                c.restore()
                c.restore()
            }
        }

        // The colon's two dots, centred on x, at upperY and lowerY, for font size fontPx.
        fun colon(x: Float, upperY: Float, lowerY: Float, fontPx: Float) {
            val r = AuraDockBold.ColonDiameterEm * fontPx / 2f
            paint.color = AuraDockColors.BoldColon.toArgb()
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawCircle(x, upperY, r, paint)
                canvas.nativeCanvas.drawCircle(x, lowerY, r, paint)
            }
        }

        val p = roll.progress.value // read here, so each frame of the roll only redraws
        val from = roll.from
        val fromEm = fromPlan?.let { boldFontSizePx(it, safeW, safeH) } ?: 0f
        if (p >= 1f || from == null || fromPlan == null || fromEm <= 0f) {
            // At rest.
            plan.digits.forEachIndexed { i, d -> digit(d, palette.tone(i), at.x(d), at.originY, em) }
            // The colon is drawn last, above the digits, with the same screen blend.
            plan.colonX?.let { x -> colon(at.originX + x * em, at.upperY, at.lowerY, em) }
            return@Canvas
        }
        val was = BoldPlacement(fromPlan, size.width / 2f - fromPlan.centerX * fromEm, size.height / 2f - fromPlan.centerY * fromEm, fromEm)
        val travel = size.height
        val newDigit = digitIndices(roll.to)
        val oldDigit = digitIndices(from)
        clipRect {
            // The new time: the changed digits rise from below, the others glide from where they were.
            roll.to.indices.forEach { j ->
                val k = newDigit[j]
                if (k < 0) return@forEach
                val d = plan.digits[k]
                if (j in roll.changed) {
                    digit(d, palette.tone(k), at.x(d), at.originY + travel * (1f - p), em)
                } else {
                    val old = fromPlan.digits[oldDigit[j]]
                    digit(d, palette.tone(k), lerp(was.x(old), at.x(d), p), lerp(was.originY, at.originY, p), lerp(fromEm, em, p))
                }
            }
            // The old time's changed digits leave upwards.
            roll.leaving.forEach { j ->
                val k = oldDigit[j]
                if (k >= 0) fromPlan.digits[k].let { d -> digit(d, palette.tone(k), was.x(d), was.originY - travel * p, fromEm) }
            }
            // The colon never rolls: it glides with the layout (or simply shows when only the new time has one).
            val newColon = plan.colonX
            val oldColon = fromPlan.colonX
            when {
                newColon != null && oldColon != null -> colon(
                    lerp(was.originX + oldColon * fromEm, at.originX + newColon * em, p),
                    lerp(was.upperY, at.upperY, p), lerp(was.lowerY, at.lowerY, p), lerp(fromEm, em, p)
                )
                newColon != null -> colon(at.originX + newColon * em, at.upperY, at.lowerY, em)
            }
        }
    }
}

/**
 * Float (StandBy Build 2): the next alarm at the bottom right, under the last digit, in the accent ([palette]'s first tone) with an alarm
 * icon. [alarm] null hides it. It fades in and out over [AuraDockMotion.ColourSwap]; while fading out it keeps the last time it showed.
 */
@Composable
private fun FloatAlarm(alarm: String?, palette: BoldPalette, modifier: Modifier) {
    var shown by remember { mutableStateOf(alarm) }
    if (alarm != null) shown = alarm
    AnimatedVisibility(
        visible = alarm != null,
        enter = fadeIn(AuraDockMotion.tween(AuraDockMotion.ColourSwap)),
        exit = fadeOut(AuraDockMotion.tween(AuraDockMotion.ColourSwap)),
        modifier = modifier
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AuraDockBold.StripIconGap)) {
            Icon(Icons.Rounded.Alarm, contentDescription = shown?.let { stringResource(R.string.dock_alarm_time, it) }, tint = palette.tone(0), modifier = Modifier.size(AuraDockDigital.FloatAlarmIcon))
            Text(text = shown.orEmpty(), color = palette.tone(0), style = AuraDockTypography.FloatAlarm, maxLines = 1, modifier = Modifier.clearAndSetSemantics {})
        }
    }
}

/** Where a [BoldPlan] sits in pixels: its origin, its font size, and the colon dots' heights. */
private class BoldPlacement(val plan: BoldPlan, val originX: Float, val originY: Float, val em: Float) {
    fun x(d: BoldDigit): Float = originX + d.penX * em
    val upperY: Float get() = originY + plan.colonUpperY * em
    val lowerY: Float get() = originY + plan.colonLowerY * em
}

/** For each index of [text], the index of its digit in the plan (the colon is skipped), or -1 for the colon. */
internal fun digitIndices(text: String): IntArray {
    var k = 0
    return IntArray(text.length) { j -> if (text[j] == ':') -1 else k++ }
}

/** One notification under the Bold clock: a chat-bubble icon and "Who · App", Inter Medium 16, grey. */
@Composable
internal fun BoldStripLine(text: String, caption: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AuraDockBold.StripIconGap)) {
        Icon(
            imageVector = Icons.Outlined.ChatBubbleOutline,
            contentDescription = null,
            tint = AuraDockColors.DockSecondary,
            modifier = Modifier.size(AuraDockBold.StripIcon)
        )
        Text(
            text = text,
            color = AuraDockColors.DockSecondary,
            style = AuraDockTypography.BoldStrip,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (caption != null) {
            Text(text = caption, color = AuraDockColors.HeldCaption, style = AuraDockTypography.BoldStrip, maxLines = 1, modifier = Modifier.padding(start = AuraDockDockLayout.captionGap))
        }
    }
}
