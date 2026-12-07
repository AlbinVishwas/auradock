package com.auradock.ui.onboarding

import com.auradock.ui.theme.AuraDockUi
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import com.auradock.ui.focus.DockFromAnywhereCard
import com.auradock.ui.theme.AuraDockMotion
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.sp
import com.auradock.dock.DockContent
import com.auradock.dock.DockUiState
import com.auradock.dock.DockTemplate
import com.auradock.screensaver.ScreensaverTestUiState
import com.auradock.ui.components.BlurIn
import com.auradock.ui.components.SecondaryButton
import com.auradock.ui.components.PrimaryButton
import com.auradock.ui.components.ProgressDots
import com.auradock.ui.screens.TemplateGalleryUiState
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockGallery
import com.auradock.ui.theme.AuraDockIllustration
import com.auradock.ui.theme.AuraDockRadii
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockTypography
import com.auradock.ui.theme.fromScreenBottom
import com.auradock.ui.theme.fromScreenTop

/*
 * The walkthrough pieces of before 0.4.4: no longer shown (OnboardingScreen has its own four pages), kept in the tree.
 * The screensaver test and "Dock from anywhere" are reached from Settings and Focus settings.
 */

/**
 * "This is AuraDock": the Bold dock, full screen, for about five seconds (or until it is touched). The window turns landscape while
 * it shows, as the real dock does.
 */
@Composable
internal fun DockPreview(dockState: DockUiState, onPreviewing: (Boolean) -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier) {
    DisposableEffect(Unit) {
        onPreviewing(true)
        onDispose { onPreviewing(false) }
    }
    LaunchedEffect(Unit) {
        delay(AuraDockMotion.OnboardingPreview.toLong())
        onDone()
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDone)
    ) {
        DockContent(template = DockTemplate.BOLD, state = dockState)
        BlurIn {
            Text(
                text = "This is AuraDock",
                color = AuraDockUi.TextSecondary,
                style = AuraDockTypography.Secondary,
                modifier = Modifier.align(Alignment.TopStart).padding(start = AuraDockSpacing.xl, top = AuraDockSpacing.xl)
            )
        }
    }
}

/** The optional pill that starts the dock from any app (it was in the first walkthrough and is back after the screensaver step). */
@Composable
internal fun DockFromAnywhereStep(enabled: Boolean, overlayGranted: Boolean, onToggle: (Boolean) -> Unit, onAllowOverlay: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.md)) {
        Text(text = "Start it from anywhere", color = AuraDockUi.TextPrimary, style = AuraDockTypography.StepTitle)
        Text(
            text = "Optional. You can turn this on later in Focus settings.",
            color = AuraDockUi.TextSecondary,
            style = AuraDockTypography.StepBody
        )
        DockFromAnywhereCard(
            enabled = enabled,
            overlayGranted = overlayGranted,
            onToggle = onToggle,
            onAllowOverlay = onAllowOverlay
        )
    }
}

@Composable
internal fun DeskWelcome(dockState: DockUiState) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(text = "AuraDock", color = AuraDockUi.TextPrimary, style = AuraDockTypography.WelcomeTitle)
        Text(
            text = "Your phone, calm and useful on the desk",
            color = AuraDockUi.TextSecondary,
            style = AuraDockTypography.WelcomeSubtitle,
            modifier = Modifier.padding(top = AuraDockSpacing.md).widthIn(max = AuraDockGallery.welcomeSubtitleWidth)
        )
        // The desk: a small screen on a stand, showing the dock, centred in the space that is left.
        Column(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            val device = RoundedCornerShape(AuraDockRadii.device)
            Box(
                modifier = Modifier
                    .size(AuraDockGallery.deviceWidth, AuraDockGallery.deviceHeight)
                    .clip(device)
                    .border(AuraDockGallery.deviceBorder, AuraDockUi.SurfaceRaised, device)
                    
                    .padding(AuraDockGallery.deviceBorder)
            ) { DockContent(template = DockTemplate.BOLD, state = dockState) }
            Box(
                Modifier
                    .size(AuraDockGallery.deviceNeckWidth, AuraDockGallery.deviceNeck)
                    .clip(RoundedCornerShape(bottomStart = AuraDockRadii.badge, bottomEnd = AuraDockRadii.badge))
                    .background(AuraDockUi.SurfaceRaised)
            )
            Box(
                Modifier
                    .padding(top = AuraDockSpacing.xxs)
                    .size(AuraDockGallery.deviceBaseWidth, AuraDockGallery.deviceBaseHeight)
                    .clip(RoundedCornerShape(AuraDockSpacing.xs))
                    .background(AuraDockUi.SurfaceRaised)
            )
        }
    }
}

@Composable
internal fun ScreensaverStep(test: ScreensaverTestUiState) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().padding(top = AuraDockSpacing.sm, bottom = AuraDockSpacing.lg), contentAlignment = Alignment.Center) { ScreensaverIllustration() }
        Text(text = "Opens on its own", color = AuraDockUi.TextPrimary, style = AuraDockTypography.ScreenTitle)
        Text(
            text = "Charging, sideways on a stand, screen timed out. Three steps to see it work:",
            color = AuraDockUi.TextSecondary,
            style = AuraDockTypography.StepBody,
            modifier = Modifier.padding(top = AuraDockSpacing.smd + AuraDockSpacing.xxs, bottom = AuraDockSpacing.md)
        )
        ScreensaverTestSteps(test)
    }
}

/** A phone resting sideways on a stand, plugged in, showing the dock clock (drawn at the handoff's 320 x 210). */
@Composable
private fun ScreensaverIllustration() {
    val measurer = rememberTextMeasurer()
    val style = AuraDockTypography.IllustrationBoldClock.copy(color = AuraDockColors.Coral.copy(alpha = AuraDockIllustration.ClockAlpha))
    Canvas(Modifier.size(AuraDockIllustration.sceneWidth, AuraDockIllustration.sceneHeight)) {
        val u = size.width / 320f
        fun p(v: Float) = v * u
        val line = Stroke(width = p(3f), cap = StrokeCap.Round)
        drawRoundRect(AuraDockColors.Background, Offset(p(44f), p(30f)), Size(p(232f), p(108f)), CornerRadius(p(18f)))
        drawRoundRect(AuraDockUi.Hairline, Offset(p(44f), p(30f)), Size(p(232f), p(108f)), CornerRadius(p(18f)), style = line)
        val text = measurer.measure("12:30", style.copy(fontSize = (p(64f) / density).sp))
        drawText(text, topLeft = Offset(p(160f) - text.size.width / 2f, p(105f) - text.firstBaseline))
        val legs = Path().apply { moveTo(p(118f), p(138f)); lineTo(p(100f), p(186f)); moveTo(p(202f), p(138f)); lineTo(p(220f), p(186f)) }
        drawPath(legs, AuraDockUi.Hairline, style = line)
        drawRoundRect(AuraDockUi.SurfaceRaised, Offset(p(72f), p(186f)), Size(p(176f), p(10f)), CornerRadius(p(5f)))
        val cable = Path().apply { moveTo(p(276f), p(84f)); cubicTo(p(302f), p(84f), p(306f), p(150f), p(294f), p(206f)) }
        drawPath(cable, AuraDockColors.Outline, style = line)
    }
}
