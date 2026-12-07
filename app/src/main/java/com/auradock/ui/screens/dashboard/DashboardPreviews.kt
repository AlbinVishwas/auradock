package com.auradock.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.auradock.dock.DockTemplate
import com.auradock.sessions.SessionCounts
import com.auradock.sessions.SessionSummary
import com.auradock.ui.preview.PreviewData
import com.auradock.ui.preview.PreviewPortrait
import com.auradock.ui.theme.AuraDockTheme
import com.auradock.ui.viewmodel.CalendarPermissionUiState

private val Full = DashboardUiState(
    template = DockTemplate.FOCUS,
    timeMillis = PreviewData.now,
    weather = PreviewData.weather,
    events = PreviewData.events,
    tasks = PreviewData.tasks,
    calendarPermission = CalendarPermissionUiState.GRANTED
)

@PreviewPortrait
@Composable
private fun DashboardFull() = AuraDockTheme { DashboardScreen(Full, DashboardActions()) }

/** Nothing planned: no tasks, no events, no weather yet. */
@PreviewPortrait
@Composable
private fun DashboardEmpty() = AuraDockTheme {
    DashboardScreen(
        Full.copy(weather = null, events = emptyList(), tasks = emptyList(), calendarPermission = CalendarPermissionUiState.GRANTED),
        DashboardActions()
    )
}

/** First moments: calendar and tasks are still loading (null), so the cards show no body. */
@PreviewPortrait
@Composable
private fun DashboardLoading() = AuraDockTheme {
    DashboardScreen(Full.copy(weather = null, events = null, tasks = null), DashboardActions())
}

/** Calendar denied: the Today card offers to connect it. */
@PreviewPortrait
@Composable
private fun DashboardPermissionsMissing() = AuraDockTheme {
    DashboardScreen(Full.copy(weather = null, events = emptyList(), calendarPermission = CalendarPermissionUiState.DENIED), DashboardActions())
}

/** A long name and a long task title. */
@PreviewPortrait
@Composable
private fun DashboardLongText() = AuraDockTheme {
    DashboardScreen(
        Full.copy(firstName = "Alexandria", tasks = PreviewData.tasks.map { it.copy(title = "Send the revised proposal and the invoice to the client today") }),
        DashboardActions()
    )
}

@PreviewPortrait
@Composable
private fun DockQuestion() = AuraDockTheme { DockNowSheet(50, { _, _ -> }, {}, {}) }

// The card after a focus session: a normal one, one with nothing done and nothing held, and a long one.
private fun summary(minutes: Long, tasks: Int, held: Int, through: Int = 0) =
    SessionSummary(endedAt = PreviewData.now, durationMs = minutes * 60_000L, tasksCompleted = tasks, counts = SessionCounts(held, through))

@PreviewPortrait
@Composable
private fun DashboardUndockSummary() = AuraDockTheme { DashboardScreen(Full.copy(undockSummary = summary(72, 3, 6, 2)), DashboardActions()) }

@PreviewPortrait
@Composable
private fun DashboardUndockSummaryQuiet() = AuraDockTheme { DashboardScreen(Full.copy(undockSummary = summary(2, 0, 0)), DashboardActions()) }

@PreviewPortrait
@Composable
private fun DashboardUndockSummaryLong() = AuraDockTheme { DashboardScreen(Full.copy(undockSummary = summary(5 * 60 + 5, 1, 48)), DashboardActions()) }

// The evening shutdown: the undock card's second step.
@PreviewPortrait
@Composable
private fun UndockTomorrowStep() = AuraDockTheme {
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(com.auradock.ui.theme.AuraDockColors.Background).padding(horizontal = com.auradock.ui.theme.AuraDockSpacing.mdl), contentAlignment = androidx.compose.ui.Alignment.BottomCenter) {
        UndockSummaryCard(summary(72, 3, 6, 2), onDismiss = {}, offerShutdown = true, startOnTomorrow = true)
    }
}

/** The screensaver appeared on its own (shown once, until "Done"). */
@PreviewPortrait
@Composable
private fun DashboardScreensaverAppeared() = AuraDockTheme {
    DashboardScreen(Full.copy(screensaverBanner = com.auradock.screensaver.ScreensaverBanner.APPEARED), DashboardActions())
}

/** A day after install and no screensaver yet: a gentle hint with "Try again". */
@PreviewPortrait
@Composable
private fun DashboardScreensaverHint() = AuraDockTheme {
    DashboardScreen(Full.copy(screensaverBanner = com.auradock.screensaver.ScreensaverBanner.HINT), DashboardActions())
}
