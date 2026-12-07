package com.auradock.ui.settings

import androidx.compose.runtime.Composable
import com.auradock.screensaver.ScreensaverTestUiState
import com.auradock.ui.focus.FocusSettingsActions
import com.auradock.ui.focus.FocusSettingsUiState
import com.auradock.ui.focus.NotificationSettingsScreen
import com.auradock.ui.preview.PreviewData
import com.auradock.ui.preview.PreviewPortrait
import com.auradock.ui.theme.AuraDockTheme

private val Full = FocusSettingsUiState(
    focusWhileDocked = true, hasDndAccess = true, hasNotificationAccess = true, apps = PreviewData.apps,
    pickedApps = listOf("pkg.chat", "pkg.mail"), showMessageText = false, dockFromAnywhere = true, overlayGranted = true,
    nowMillis = PreviewData.weather.fetchedAt
)

private val Missing = Full.copy(hasNotificationAccess = false, pickedApps = emptyList(), overlayGranted = false)

@PreviewPortrait
@Composable
private fun SettingsTab() = AuraDockTheme { SettingsScreen("6 of 7", {}) }

@PreviewPortrait
@Composable
private fun DockFull() = AuraDockTheme { DockSettingsScreen(Full, FocusSettingsActions(), ScreensaverTestUiState(), PreviewData.weather, {}) }

/** No weather yet and the overlay not allowed. */
@PreviewPortrait
@Composable
private fun DockEmpty() = AuraDockTheme { DockSettingsScreen(Missing, FocusSettingsActions(), ScreensaverTestUiState(), null, {}) }

@PreviewPortrait
@Composable
private fun NotificationsFull() = AuraDockTheme { NotificationSettingsScreen(Full, FocusSettingsActions()) }

@PreviewPortrait
@Composable
private fun NotificationsPermissionMissing() = AuraDockTheme { NotificationSettingsScreen(Missing, FocusSettingsActions()) }

@PreviewPortrait
@Composable
private fun About() = AuraDockTheme { AboutScreen(AboutUiState(version = "0.4.4 (21)"), AboutActions()) }
