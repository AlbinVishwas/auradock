package com.auradock.dock.menu

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import com.auradock.dock.DockData
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import com.auradock.dock.night.nightRedMode
import com.auradock.ui.screens.dashboard.QuickTimerSheet
import com.auradock.ui.theme.AuraDockSizes

/**
 * Edit mode's controls as the dock's owner draws them, above the dock and outside its burn-in drift: the overlay fed from [menu], Back
 * closing it while it is open, and the keyboard closed when it opens (it may open over the morning question). [dockData] supplies Bold's
 * colour dots (null: no dots). Used the same way by the app and the screensaver; the face's own scale is [DockEditFrame], in DockScreen.
 */
@Composable
fun DockMenuLayer(menu: DockMenuController, modifier: Modifier = Modifier, dockData: DockData? = null, ben: com.auradock.ben.BenController? = null) {
    val state by menu.menu.collectAsState()
    val focusManager = LocalFocusManager.current
    LaunchedEffect(state.open) { if (state.open) focusManager.clearFocus() }
    BackHandler(enabled = state.open) { menu.dismiss() }
    // The assistant closed and the dock is in front again: the orb goes (the screensaver's lifecycle never pauses, so only the timeout ends it there).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, menu) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) menu.onResumed() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val listening by menu.listening.collectAsState()
    DockEditOverlay(
        state = state,
        onAction = menu::choose,
        onDone = menu::dismiss,
        onTouched = menu::onSheetTouched,
        onGone = menu::onSheetGone,
        onVoice = menu::openVoice,
        modifier = modifier
    )
    // The control group a tap shows (Exit dock, Timer) and the quick timer sheet (0.5.0), in the dock's red at night like the dock itself.
    val controls by menu.controls.collectAsState()
    val timerSheet by menu.timerSheet.collectAsState()
    val timers = menu.timerEntry
    val nightRed = dockData?.nightRed?.collectAsState()?.value == true
    Box(modifier.fillMaxSize().nightRedMode(nightRed)) {
        DockControls(
            visible = controls,
            timerRunning = timers?.running == true,
            onExit = menu::exitFromControls,
            onTimer = if (timers != null) menu::onTimerTapped else null,
            onTouched = menu::onControlsTouched,
            onBen = if (menu.benAvailable) menu::onBenTapped else null
        )
        if (timerSheet && timers != null) {
            QuickTimerSheet(
                last = timers.lastMinutes,
                inexact = timers.inexactOnly,
                onStart = menu::startQuickTimer,
                onDismiss = menu::closeTimerSheet,
                maxWidth = AuraDockSizes.pageMaxWidth,
                onTouched = menu::onTimerSheetTouched
            )
        }
    }
    // Ben's sheet (0.5.0), in the dock's red at night.
    if (ben != null) com.auradock.ui.ben.BenLayer(ben, maxWidth = AuraDockSizes.pageMaxWidth, nightRed = nightRed)
    // While the phone's assistant listens (Build 8): the orb, bottom centre. The assistant draws over the dock, so it shows only where that is translucent.
    VoiceOrb(visible = listening, modifier = modifier)
}
