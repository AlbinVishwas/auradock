package com.auradock.ui.onboarding

import androidx.compose.runtime.Composable
import com.auradock.dock.DockTemplate
import com.auradock.screensaver.ScreensaverTestUiState
import com.auradock.ui.preview.PreviewComponent
import com.auradock.ui.preview.PreviewData
import com.auradock.ui.preview.PreviewPortrait
import com.auradock.ui.screens.TemplateGalleryUiState
import com.auradock.ui.theme.AuraDockTheme

private val FirstRun = OnboardingUiState(gallery = TemplateGalleryUiState(DockTemplate.BOLD, PreviewData.dockFull))

@PreviewPortrait
@Composable
private fun OnboardingWelcome() = AuraDockTheme { OnboardingScreen(FirstRun, OnboardingActions(), initialStep = 0) }

@PreviewPortrait
@Composable
private fun OnboardingHow() = AuraDockTheme { OnboardingScreen(FirstRun, OnboardingActions(), initialStep = 1) }

@PreviewPortrait
@Composable
private fun OnboardingNameAndDock() = AuraDockTheme { OnboardingScreen(FirstRun, OnboardingActions(), initialStep = 2) }

@PreviewPortrait
@Composable
private fun OnboardingNotifications() = AuraDockTheme { OnboardingScreen(FirstRun, OnboardingActions(), initialStep = 3) }

/** A refused permission, where its feature lives. */
@PreviewComponent
@Composable
private fun PermissionRefused() = AuraDockTheme { PermissionRows(listOf(SetupPermission.DND_ACCESS, SetupPermission.EXACT_ALARMS), onTurnOn = {}) }

/** A permission asked when its feature is first used: the card as a sheet. */
@PreviewPortrait
@Composable
private fun PermissionSheetCalendar() = AuraDockTheme { PermissionSheet(SetupPermission.CALENDAR, onAllow = {}, onSkip = {}) }

@PreviewPortrait
@Composable
private fun PermissionSheetContacts() = AuraDockTheme { PermissionSheet(SetupPermission.CONTACTS, onAllow = {}, onSkip = {}) }

@PreviewPortrait
@Composable
private fun SetupNothingGranted() = AuraDockTheme { SetupScreen(SetupUiState(emptySet()), SetupActions()) }

@PreviewPortrait
@Composable
private fun SetupEverythingGranted() = AuraDockTheme {
    SetupScreen(SetupUiState(SetupPermission.entries.toSet()), SetupActions())
}

@PreviewPortrait
@Composable
private fun SetupSomeGranted() = AuraDockTheme {
    SetupScreen(SetupUiState(setOf(SetupPermission.CALENDAR, SetupPermission.POST_NOTIFICATIONS)), SetupActions())
}

@PreviewComponent
@Composable
private fun PermissionCardNotGranted() = AuraDockTheme { PermissionCard(SetupPermission.CALENDAR, granted = false, onAllow = {}) }

@PreviewComponent
@Composable
private fun PermissionCardGranted() = AuraDockTheme { PermissionCard(SetupPermission.DND_ACCESS, granted = true, onAllow = {}) }

private val TestAppeared = ScreensaverTestUiState(selected = true, timeoutOk = true, appeared = true)

@PreviewPortrait
@Composable
private fun ScreensaverTestPageStart() = AuraDockTheme { ScreensaverTestScreen(ScreensaverTestUiState(), ScreensaverTestActions()) }

@PreviewPortrait
@Composable
private fun ScreensaverTestPageAppeared() = AuraDockTheme { ScreensaverTestScreen(TestAppeared, ScreensaverTestActions()) }
