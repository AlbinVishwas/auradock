package com.auradock.dock.menu

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager

/**
 * The dock menu as its owner draws it, above the dock and outside its burn-in drift: the sheet fed from [menu], Back closing it while it
 * is open, and the keyboard closed when it opens (it may open over the morning question). Used the same way by the app and the screensaver.
 */
@Composable
fun DockMenuLayer(menu: DockMenuController, modifier: Modifier = Modifier) {
    val state by menu.menu.collectAsState()
    val focusManager = LocalFocusManager.current
    LaunchedEffect(state.open) { if (state.open) focusManager.clearFocus() }
    BackHandler(enabled = state.open) { menu.dismiss() }
    DockMenuSheet(
        state = state,
        onAction = menu::choose,
        onDismiss = menu::dismiss,
        onTouched = menu::onSheetTouched,
        onGone = menu::onSheetGone,
        modifier = modifier
    )
}
