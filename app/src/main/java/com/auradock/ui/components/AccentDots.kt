package com.auradock.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockEdit
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.BoldPalette

/** Test tag of the ring around the picked colour dot. */
const val ACCENT_RING_TAG = "accent_ring"

/**
 * The row of accent colours (all of [BoldPalette], in its fixed order): [dot]-sized dots [gap] apart, each in a touch target
 * [dot] + [gap] wide and [hitHeight] high. The picked one ([current]) has a [AuraDockEdit.RingStroke] ring with a [AuraDockEdit.RingGap]
 * gap, which scales from [AuraDockMotion.RingFrom] to 1 over [AuraDockMotion.PickerIn] each time a dot is picked (MOTION_STUDY §6).
 * Used by edit mode (its default sizes) and the gallery.
 */
@Composable
fun AccentDots(
    current: BoldPalette,
    onPick: (BoldPalette) -> Unit,
    modifier: Modifier = Modifier,
    dot: Dp = AuraDockEdit.Dot,
    gap: Dp = AuraDockEdit.DotGap,
    hitHeight: Dp = AuraDockEdit.RingSize,
    ringColor: Color = AuraDockColors.EditRing,
    enabled: Boolean = true
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        BoldPalette.entries.forEach { palette ->
            val chosen = palette == current
            Box(
                modifier = Modifier
                    .size(dot + gap, hitHeight)
                    .clickable(enabled = enabled, role = Role.RadioButton, onClickLabel = palette.label) { onPick(palette) }
                    .semantics { contentDescription = "${palette.label} colour"; selected = chosen },
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.size(dot).clip(CircleShape).background(palette.tone(0)))
                // The ring is composed fresh on the dot just picked, so it scales in again.
                if (chosen) AccentRing(dot, ringColor)
            }
        }
    }
}

@Composable
private fun AccentRing(dot: Dp, color: Color) {
    val scale = remember { Animatable(AuraDockMotion.RingFrom) }
    LaunchedEffect(Unit) { scale.animateTo(1f, AuraDockMotion.tween(AuraDockMotion.PickerIn, AuraDockMotion.EasingStandBy)) }
    Box(
        Modifier
            .testTag(ACCENT_RING_TAG)
            .requiredSize(dot + (AuraDockEdit.RingGap + AuraDockEdit.RingStroke) * 2)
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .border(AuraDockEdit.RingStroke, color, CircleShape)
    )
}
