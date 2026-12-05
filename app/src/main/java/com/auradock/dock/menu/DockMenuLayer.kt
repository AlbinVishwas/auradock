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
import com.auradock.dock.FaceAccents

/**
 * Edit mode's controls as the dock's owner draws them, above the dock and outside its burn-in drift: the overlay fed from [menu], Back
 * closing it while it is open, and the keyboard closed when it opens (it may open over the morning question). [dockData] supplies Bold's
 * colour dots (null: no dots). Used the same way by the app and the screensaver; the face's own scale is [DockEditFrame], in DockScreen.
 */
@Composable
fun DockMenuLayer(menu: DockMenuController, modifier: Modifier = Modifier, dockData: DockData? = null) {
    val state by menu.menu.collectAsState()
    // The dots show the accent of the face being edited, and a pick is saved for that face (StandBy Build 2). Split takes none: no dots.
    val accents = dockData?.accents?.collectAsState()?.value
    val palette = accents?.takeIf { FaceAccents.takesAccent(state.template) }?.of(state.template)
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
        palette = palette,
        onPickPalette = { dockData?.setAccent(state.template, it) },
        onVoice = menu::openVoice,
        onTimer = menu::startTimer,
        onShowTimer = menu::showTimer,
        modifier = modifier
    )
    // While the phone's assistant listens (Build 8): the orb, bottom centre. The assistant draws over the dock, so it shows only where that is translucent.
    VoiceOrb(visible = listening, modifier = modifier)
}
