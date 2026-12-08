package com.auradock.ui.components

import androidx.compose.ui.graphics.vector.ImageVector
import com.auradock.ui.theme.AuraDockUiType
import com.auradock.ui.theme.AuraDockUiDims
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import com.auradock.ui.theme.AuraDockUi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.auradock.ui.preview.PreviewComponent
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockRadii
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockTheme
import com.auradock.ui.theme.AuraDockTypography

// The style guide's components (docs/design/STYLE_GUIDE.md): pills, toggle, checkbox, badge, progress dots, blur to focus.

/** The primary button: a 48 dp pill with a blue gradient, a lighter top edge and a soft glow under it. One per screen. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    val shape = RoundedCornerShape(AuraDockRadii.pill)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(AuraDockUiDims.ButtonHeight)
            .drawBehind {
                if (!enabled) return@drawBehind
                // A glow without a shadow: a few faint pills, each a little larger and lower than the button.
                val step = AuraDockUiDims.ButtonGlow.toPx() / 4
                for (i in 1..4) {
                    val grow = step * i
                    val s = Size(size.width + grow, size.height + grow)
                    drawRoundRect(AuraDockUi.Blue600.copy(alpha = 0.07f), Offset(-grow / 2, -grow / 2 + grow / 2), s, CornerRadius(s.height / 2))
                }
            }
            .clip(shape)
            .background(if (enabled) Brush.verticalGradient(listOf(AuraDockUi.Blue600, AuraDockUi.Blue700)) else SolidColor(AuraDockUi.Hairline))
            .border(AuraDockUi.HairlineWidth, Brush.verticalGradient(listOf(AuraDockUi.Blue100.copy(alpha = if (enabled) 0.5f else 0.1f), Color.Transparent)), shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm)) {
            val tint = if (enabled) AuraDockUi.TextPrimary else AuraDockUi.TextTertiary
            if (icon != null) Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(AuraDockUiDims.Icon))
            Text(text = text, style = AuraDockUiType.Button, color = tint, maxLines = 1)
        }
    }
}

/** The quiet pill: `#2E2E2E`, for the actions that are not the one main thing on the screen. */
@Composable
fun QuietPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = AuraDockSizes.touchTarget)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .height(AuraDockSizes.quietPill)
                .clip(RoundedCornerShape(AuraDockRadii.pill))
                .background(if (LocalAppUi.current) AuraDockUi.Hairline else AuraDockColors.QuietPill)
                .padding(horizontal = AuraDockSpacing.md),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs)) {
                if (icon != null) Icon(icon, contentDescription = null, tint = AuraDockUi.Accent, modifier = Modifier.size(AuraDockSizes.badgeIcon))
                Text(text = text, style = AuraDockTypography.Caption, color = AuraDockUi.TextPrimary, maxLines = 1)
            }
        }
    }
}

/** The secondary button: text only. "Not now". On the dock it keeps its grey. */
@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = AuraDockSizes.touchTarget)
            .clickable(onClick = onClick)
            .padding(horizontal = AuraDockSpacing.md),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, style = AuraDockUiType.Button, color = if (LocalAppUi.current) AuraDockUi.AccentLight else AuraDockColors.OnSurfaceVariant, maxLines = 1)
    }
}

/** A toggle: accent track with a black thumb when on; grey track and thumb when off. */
@Composable
fun AuraSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val track by animateColorAsState(if (checked) AuraDockUi.Accent else AuraDockUi.Hairline, label = "track")
    val thumb by animateColorAsState(if (checked) AuraDockUi.OnAccent else AuraDockUi.TextTertiary, label = "thumb")
    val pad = (AuraDockSizes.toggleHeight - AuraDockSizes.toggleThumb) / 2
    val x by animateDpAsState(
        if (checked) AuraDockSizes.toggleWidth - AuraDockSizes.toggleThumb - pad else pad,
        animationSpec = AuraDockMotion.softSpring(), label = "thumbX"
    )
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = AuraDockSizes.touchTarget, minWidth = AuraDockSizes.touchTarget)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            )
            .alpha(if (enabled) 1f else 0.4f),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(AuraDockSizes.toggleWidth, AuraDockSizes.toggleHeight)
                .clip(CircleShape)
                .background(track)
        ) {
            Box(
                modifier = Modifier
                    .offset(x = x, y = pad)
                    .size(AuraDockSizes.toggleThumb)
                    .clip(CircleShape)
                    .background(thumb)
            )
        }
    }
}

/**
 * A checkbox: selected (accent fill, black tick), empty (outline), or dimmed (an empty one that cannot be picked because
 * the limit is reached).
 */
@Composable
fun AuraCheckbox(checked: Boolean, modifier: Modifier = Modifier, dimmed: Boolean = false) {
    val shape = RoundedCornerShape(AuraDockRadii.checkbox)
    val tick = AuraDockUi.OnAccent
    val strokePx = with(androidx.compose.ui.platform.LocalDensity.current) { AuraDockSizes.checkStroke.toPx() }
    Box(
        modifier = modifier
            .size(AuraDockSizes.checkbox)
            .clip(shape)
            .then(
                if (checked) Modifier.background(AuraDockUi.Accent)
                else Modifier.border(AuraDockSizes.lineThick, if (dimmed) AuraDockUi.Hairline else AuraDockColors.Outline, shape)
            )
    ) {
        if (checked) {
            Canvas(Modifier.size(AuraDockSizes.checkbox)) {
                val p = Path().apply {
                    moveTo(size.width * 0.26f, size.height * 0.52f)
                    lineTo(size.width * 0.44f, size.height * 0.70f)
                    lineTo(size.width * 0.76f, size.height * 0.32f)
                }
                drawPath(p, tick, style = Stroke(strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/** The small outlined badge next to a template's name: "Default", or "In use" with a check ([checked]). Cream text, a faint warm outline. */
@Composable
fun Badge(text: String, modifier: Modifier = Modifier, checked: Boolean = false) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(AuraDockRadii.badge))
            .border(AuraDockSizes.line, AuraDockUi.Hairline, RoundedCornerShape(AuraDockRadii.badge))
            .padding(horizontal = AuraDockSpacing.sm, vertical = AuraDockSpacing.xxs + AuraDockSpacing.hairline),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs)
    ) {
        if (checked) Icon(Icons.Rounded.Check, contentDescription = null, tint = AuraDockUi.Accent, modifier = Modifier.size(AuraDockSizes.badgeIcon))
        Text(text = text, style = AuraDockTypography.SmallBadge, color = AuraDockUi.TextSecondary)
    }
}

/** Progress dots for a walkthrough: the current step is a longer accent pill, the rest are small grey dots. */
@Composable
fun ProgressDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            val w by animateDpAsState(if (i == current) AuraDockSizes.dotCurrent else AuraDockSizes.dot, AuraDockMotion.softSpring(), label = "dotW")
            val c by animateColorAsState(if (i == current) AuraDockColors.DotCurrent else AuraDockUi.Hairline, label = "dotC")
            Box(Modifier.size(w, AuraDockSizes.dot).clip(CircleShape).background(c))
        }
    }
}

/** The small dots under a carousel: the current one is white, the rest grey, all the same size. */
@Composable
fun PagerDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs + AuraDockSpacing.xxs), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            Box(Modifier.size(AuraDockSizes.pagerDot).clip(CircleShape).background(if (i == current) AuraDockColors.DotCurrent else AuraDockUi.Hairline))
        }
    }
}

/**
 * Blur to focus: new content goes from blur 12 to 0, opacity 0 to 1 and a 4 dp rise in 260 ms. [index] staggers a list by 40 ms a row.
 * (Blur only shows on Android 12 and up; older phones get the fade and the rise.)
 */
@Composable
fun BlurIn(modifier: Modifier = Modifier, index: Int = 0, content: @Composable () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay((index * AuraDockMotion.Stagger).toLong())
        progress.animateTo(1f, AuraDockMotion.tween(AuraDockMotion.BlurToFocus, AuraDockMotion.EasingEmphasized))
    }
    val p = progress.value
    Box(
        modifier = modifier
            .graphicsLayer { translationY = (1f - p) * AuraDockMotion.BlurToFocusRiseDp * density }
            .alpha(p)
            .then(if (p < 1f) Modifier.blur((AuraDockMotion.BlurToFocusRadiusDp * (1f - p)).dp) else Modifier)
    ) { content() }
}

@PreviewComponent
@Composable
private fun ControlsPreview() {
    AuraDockTheme {
        Column(Modifier.background(AuraDockColors.Background).padding(AuraDockSpacing.mdl), verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.md)) {
            PrimaryButton("Dock now", {})
            Row(horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd)) { QuietPill("Allow", {}); SecondaryButton("Skip", {}) }
            Row(horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd), verticalAlignment = Alignment.CenterVertically) {
                AuraSwitch(true, {}); AuraSwitch(false, {}); AuraCheckbox(true); AuraCheckbox(false); AuraCheckbox(false, dimmed = true); Badge("In use")
            }
            ProgressDots(5, 1)
        }
    }
}
