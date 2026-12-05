package com.auradock.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * The aura (0.4.2): its brand colours, sizes and strengths. Coral → light coral, warm amber and cream, on black. No purple.
 * The timings are in [AuraDockMotion] (Aura*). Where it may and may not appear: docs/design/STYLE_GUIDE.md, "Aura".
 */
object AuraDockAura {
    val Coral = AuraDockPalette.Coral
    val CoralLight = AuraDockPalette.CoralLight
    val Amber = AuraDockPalette.AuraAmber
    val Cream = AuraDockPalette.Cream
    val Black = AuraDockColors.Background

    /** The blobs, in drawing order (the last is the brightest, the cream core). */
    val Blobs: List<Color> = listOf(Coral, CoralLight, Amber, Cream)

    /** How far the glow climbs from its edge during the swirl, as a share of the screen's height. */
    const val SwirlReach = 0.42f
    /** How strong the cream core is next to the coloured blobs (0..1). */
    const val CoreStrength = 0.55f
    /** The backdrop blur at full dim (API 31+; older phones only dim). */
    val BackdropBlur = 24.dp

    /** The result dot. */
    val Dot = 10.dp
    /** The spinner: size and stroke. */
    val Spinner = 22.dp
    val SpinnerStroke = 2.dp
    /** Gap between the spinner (or dot) and its line of text. */
    val LineGap = 14.dp
}
