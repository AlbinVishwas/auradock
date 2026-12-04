package com.auradock.dock.menu

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import com.auradock.dock.DockData

/**
 * Edit mode's controls as the dock's owner draws them, above the dock and outside its burn-in drift: the overlay fed from [menu], Back
 * closing it while it is open, and the keyboard closed when it opens (it may open over the morning question). [dockData] supplies Bold's
 * colour dots (null: no dots). Used the same way by the app and the screensaver; the face's own scale is [DockEditFrame], in DockScreen.
 */
@Composable
fun DockMenuLayer(menu: DockMenuController, modifier: Modifier = Modifier, dockData: DockData? = null) {
    val state by menu.menu.collectAsState()
    val palette = dockData?.boldPalette?.collectAsState()?.value
    val focusManager = LocalFocusManager.current
    LaunchedEffect(state.open) { if (state.open) focusManager.clearFocus() }
    BackHandler(enabled = state.open) { menu.dismiss() }
    DockEditOverlay(
        state = state,
        onAction = menu::choose,
        onDone = menu::dismiss,
        onTouched = menu::onSheetTouched,
        onGone = menu::onSheetGone,
        palette = palette,
        onPickPalette = { dockData?.setBoldPalette(it) },
        modifier = modifier
    )
}
