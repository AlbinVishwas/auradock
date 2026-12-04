package com.auradock.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The Photos page and the Photo widget (STANDBY_BUILDS Build 3): the soft gradient, the big light time, and the shuffle timings.
 * The corner of the widget is [AuraDockRadii.dockCard] (28 dp).
 */
object AuraDockPhotos {
    /** Every [ShuffleMs] the next photo crossfades in over [CrossfadeMs]. */
    const val ShuffleMs = 30_000
    const val CrossfadeMs = 800

    /** The Ken Burns zoom: the current photo grows from 1.00 to [ZoomEnd] over one [ShuffleMs]. */
    const val ZoomEnd = 1.04f

    /** The Photo widget changes photo every five minutes (the crossfade is the same [CrossfadeMs]). */
    const val WidgetMs = 5 * 60_000

    /** Photos are copied into the app at this size on the long edge (the dock is read from a distance, so a screen's worth is plenty). */
    const val MaxEdgePx = 2560

    /** The JPEG quality of the copy. */
    const val JpegQuality = 88

    /** An album holds at most this many photos (each copy is a few hundred KB of private storage). */
    const val MaxPhotosPerAlbum = 100

    /** The gradient at the bottom of the page: clear at the top to 20% black at the bottom edge, over the lower [GradientHeightShare] of the page. */
    val GradientEnd: Color = AuraDockPalette.Black.copy(alpha = 0.2f)
    const val GradientHeightShare = 0.4f

    /** The time at the top left is this share of the page's height tall (its font size), Host Grotesk Light. */
    const val TimeHeightShare = 0.18f
    val TimeStyle = TextStyle(fontFamily = DisplayGrotesk, fontWeight = FontWeight.Light, letterSpacing = (-2).sp)

    /** Space between the date and the place name at the bottom left. */
    val CaptionGap: Dp = 12.dp

    /** Air around the Photo widget's square inside its half. */
    val WidgetInset: Dp = AuraDockSpacing.md
}
