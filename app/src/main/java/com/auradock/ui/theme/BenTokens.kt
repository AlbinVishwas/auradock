package com.auradock.ui.theme

import androidx.compose.ui.unit.dp

/** Measures of Ben's sheet and avatar (0.5.0). Colours and motion come from [AuraDockUi] and [AuraDockMotion]. */
object AuraDockBen {
    /** The avatar's diameter in the sheet's header. */
    val Avatar = 44.dp

    /** How much larger the avatar grows at the top of its pulse while listening: a slow swell, no bounce. */
    const val PulseScale = 1.14f

    /** The soft ring behind the avatar while it pulses. */
    const val HaloAlpha = 0.22f

    /** The gap between the header, the lines and the cards in the sheet. */
    val Gap = AuraDockSpacing.mdl

    /** The mic and send buttons beside the text field. */
    val InputButton = 48.dp

    /** Most lines Ben's reply may take before it is cut: replies are one sentence, this only guards a long answer. */
    const val ReplyMaxLines = 4
}
