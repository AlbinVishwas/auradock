package com.auradock.dock.notify

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.lerp
import com.auradock.ui.theme.AuraDockNotify

/** The call screen's gradient: [top] at the top left, [bottom] at the bottom right. */
data class CallGradient(val top: Color, val bottom: Color)

private const val SAMPLE_SIDE = 8

/**
 * The photo's two dominant tones: the average of its upper half and of its lower half (androidx.palette is not a dependency; an 8 x 8
 * average is plenty for a soft full-screen gradient). [pixels] are ARGB, row by row, [width] x [height].
 */
fun halfAverages(pixels: IntArray, width: Int, height: Int): Pair<Color, Color> {
    fun average(fromRow: Int, toRow: Int): Color {
        var r = 0L; var g = 0L; var b = 0L; var n = 0
        for (y in fromRow until toRow) for (x in 0 until width) {
            val p = pixels[y * width + x]
            r += (p shr 16) and 0xFF; g += (p shr 8) and 0xFF; b += p and 0xFF; n++
        }
        if (n == 0) return Color.Black
        return Color(red = (r / n).toInt(), green = (g / n).toInt(), blue = (b / n).toInt())
    }
    if (height < 2) return average(0, height).let { it to it }
    val mid = height / 2
    return average(0, mid) to average(mid, height)
}

/** Warms two tones into the gradient: a share of [AuraDockNotify.Warm] in both, and the lower end darker. */
fun warmGradient(top: Color, bottom: Color): CallGradient = CallGradient(
    top = lerp(top, AuraDockNotify.Warm, AuraDockNotify.WarmMix),
    bottom = lerp(lerp(bottom, AuraDockNotify.Warm, AuraDockNotify.WarmMix), Color.Black, AuraDockNotify.GradientBottomDarken)
)

/** The gradient with no photo: the face's accent, warmed. */
fun accentGradient(accent: Color): CallGradient = warmGradient(accent, accent)

/** The gradient made from the caller's photo. */
fun photoGradient(photo: ImageBitmap): CallGradient {
    val bitmap = photo.asAndroidBitmap()
    val small = Bitmap.createScaledBitmap(bitmap, SAMPLE_SIDE, SAMPLE_SIDE, true)
    val pixels = IntArray(SAMPLE_SIDE * SAMPLE_SIDE)
    small.getPixels(pixels, 0, SAMPLE_SIDE, 0, 0, SAMPLE_SIDE, SAMPLE_SIDE)
    if (small !== bitmap) small.recycle()
    val (top, bottom) = halfAverages(pixels, SAMPLE_SIDE, SAMPLE_SIDE)
    return warmGradient(top, bottom)
}
