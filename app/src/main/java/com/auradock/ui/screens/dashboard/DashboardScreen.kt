package com.auradock.ui.screens.dashboard

import com.auradock.ui.components.textScrim
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.ui.res.stringResource
import com.auradock.R
import com.auradock.ui.components.QuickActionButton
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.auradock.data.CalendarEvent
import com.auradock.dock.DockTemplate
import com.auradock.dock.DockUiState
import com.auradock.screensaver.ScreensaverBanner
import com.auradock.sessions.SessionSummary
import com.auradock.sessions.summaryIsFresh
import com.auradock.tasks.TaskEntity
import com.auradock.time.formatDashboardDate
import com.auradock.time.homeGreeting
import com.auradock.ui.onboarding.PermissionRows
import com.auradock.ui.onboarding.SetupPermission
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.theme.AuraDockUiType
import com.auradock.ui.theme.fromScreenBottom
import com.auradock.ui.theme.fromScreenTop
import com.auradock.ui.viewmodel.CalendarPermissionUiState
import com.auradock.weather.Weather
import java.util.Date

/** Everything Home shows. The ViewModel's flows are folded into this by DashboardRoute. */
data class DashboardUiState(
    val template: DockTemplate,
    val timeMillis: Long,
    val accents: com.auradock.dock.FaceAccents = com.auradock.dock.FaceAccents(),
    val world: com.auradock.dock.world.WorldUiState = com.auradock.dock.world.WorldUiState(),
    val split: com.auradock.dock.SplitUiState = com.auradock.dock.SplitUiState(),
    /** For the dock preview only. */
    val weather: Weather? = null,
    /** Null until the first load finishes. */
    val events: List<CalendarEvent>? = emptyList(),
    /** Null until the first load finishes. */
    val tasks: List<TaskEntity>? = emptyList(),
    val calendarPermission: CalendarPermissionUiState = CalendarPermissionUiState.DENIED,
    /** A focus session just ended: its card shows for three seconds (null: no card). */
    val undockSummary: SessionSummary? = null,
    /** The undock card gets a second step: "What's first tomorrow?" (an evening session, not yet asked this evening). */
    val offerShutdown: Boolean = false,
    /** A quiet line about the screensaver test, if there is one to say. */
    val screensaverBanner: ScreensaverBanner = ScreensaverBanner.NONE,
    /** Empty: the greeting has no name. */
    val firstName: String = "",
    /** Dock now asks "Focus while docked?" first (the "Ask" choice, and no session running). */
    val askBeforeDocking: Boolean = true,
    val lastFocusMinutes: Int = 50,
    /** Asked about and still not allowed. */
    val refused: Set<SetupPermission> = emptySet(),
    /** A timer is on (running, paused or finished): the Timer button brings it full screen instead of asking for a length. */
    val timerRunning: Boolean = false,
    /** The length the last timer had, in minutes (it shows first on the quick timer sheet). */
    val lastTimerMinutes: Int? = null,
    /** Only an inexact end alarm is possible: the quick timer sheet says the timer may ring a little late. */
    val timerInexact: Boolean = false
)

/** What the user can do on Home. */
data class DashboardActions(
    val onToggleTask: (TaskEntity) -> Unit = {},
    val onOpenTemplates: () -> Unit = {},
    val onOpenTasks: () -> Unit = {},
    /** Dock now, with no question to ask. */
    val onDockNow: () -> Unit = {},
    val onStartFocusAndDock: (minutes: Int, dontAskAgain: Boolean) -> Unit = { _, _ -> },
    val onJustDock: (dontAskAgain: Boolean) -> Unit = {},
    val onEnableCalendarAccess: () -> Unit = {},
    val onDismissUndockSummary: () -> Unit = {},
    /** The "What's first tomorrow?" step was shown, for the session that ended at this time. */
    val onShutdownShown: (endedAt: Long) -> Unit = {},
    val onSaveTomorrow: (title: String, dueAt: Long?) -> Unit = { _, _ -> },
    val onDismissScreensaverNote: () -> Unit = {},
    val onTryScreensaverAgain: () -> Unit = {},
    val onTurnOn: (SetupPermission) -> Unit = {},
    /** A chip on the quick timer sheet: starts the timer at once. */
    val onStartTimer: (minutes: Int) -> Unit = {},
    val onShowTimer: () -> Unit = {},
    /** Opens the Ben sheet (null: not offered). */
    val onOpenBen: (() -> Unit)? = null
)

/** Home: the greeting, the dock card and today. Stateless apart from whether the Dock now sheet is open. */
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    actions: DashboardActions,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val timeFormat = remember(context) { DateFormat.getTimeFormat(context) }
    var dockSheet by rememberSaveable { mutableStateOf(false) }
    var timerSheet by rememberSaveable { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = AuraDockUiDims.Margin, end = AuraDockUiDims.Margin, top = fromScreenTop(AuraDockSpacing.huge), bottom = fromScreenBottom(AuraDockUiDims.SectionGap)),
            verticalArrangement = Arrangement.spacedBy(AuraDockUiDims.SectionGap)
        ) {
            // No entrance of its own (0.4.5): a staggered blur-in held the cards back for up to half a second after the first frame.
            Box {
                Column(Modifier.textScrim()) {
                    Text(text = homeGreeting(state.timeMillis, state.firstName), style = AuraDockUiType.Title, color = AuraDockUi.TextPrimary)
                    Text(text = formatDashboardDate(state.timeMillis), style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary, modifier = Modifier.padding(top = AuraDockSpacing.xs))
                    if (com.auradock.Features.FEATURE_HOME_SCREENSAVER_NOTE) ScreensaverNote(state.screensaverBanner, onDone = actions.onDismissScreensaverNote, onTryAgain = actions.onTryScreensaverAgain)
                }
            }
            Box {
                DockCard(
                    template = state.template,
                    dockState = DockUiState(state.timeMillis, state.weather, state.events.orEmpty(), state.tasks.orEmpty(), accents = state.accents, world = state.world, split = state.split),
                    onChange = actions.onOpenTemplates,
                    asks = state.askBeforeDocking,
                    onAsk = { dockSheet = true },
                    onDockNow = actions.onDockNow
                )
            }
            // Quick actions (0.5.0): Timer (two taps to any preset) and Ben.
            Row(horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm)) {
                QuickActionButton(
                    text = stringResource(if (state.timerRunning) R.string.home_timer_running else R.string.home_timer),
                    icon = Icons.Outlined.Timer,
                    onClick = { if (state.timerRunning) actions.onShowTimer() else timerSheet = true }
                )
                actions.onOpenBen?.let { QuickActionButton(text = stringResource(R.string.home_ben), icon = Icons.Outlined.AutoAwesome, onClick = it) }
            }
            // The dock's own permissions, when one was refused.
            PermissionRows(
                listOfNotNull(SetupPermission.BATTERY, SetupPermission.LOCATION.takeIf { state.template.usesLocation }).filter { it in state.refused },
                actions.onTurnOn
            )
            Box {
                TodayCard(
                    events = state.events,
                    tasks = state.tasks,
                    permission = state.calendarPermission,
                    nowMillis = state.timeMillis,
                    formatTime = { timeFormat.format(Date(it)) },
                    onToggleTask = actions.onToggleTask,
                    onSeeAll = actions.onOpenTasks,
                    onConnectCalendar = actions.onEnableCalendarAccess
                )
            }
        }
        if (timerSheet) {
            QuickTimerSheet(
                last = state.lastTimerMinutes,
                inexact = state.timerInexact,
                onStart = { minutes -> timerSheet = false; actions.onStartTimer(minutes) },
                onDismiss = { timerSheet = false }
            )
        }
        if (dockSheet) {
            DockNowSheet(
                lastMinutes = state.lastFocusMinutes,
                onStartFocus = { minutes, dontAsk -> dockSheet = false; actions.onStartFocusAndDock(minutes, dontAsk) },
                onJustDock = { dontAsk -> dockSheet = false; actions.onJustDock(dontAsk) },
                onDismiss = { dockSheet = false }
            )
        }
        state.undockSummary?.takeIf { summaryIsFresh(it.endedAt, state.timeMillis) }?.let {
            UndockSummaryCard(
                summary = it,
                offerShutdown = state.offerShutdown,
                nowMillis = state.timeMillis,
                onShutdownShown = { actions.onShutdownShown(it.endedAt) },
                onSaveTomorrow = actions.onSaveTomorrow,
                onDismiss = actions.onDismissUndockSummary,
                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = AuraDockUiDims.Margin).padding(bottom = fromScreenBottom(AuraDockSpacing.xl))
            )
        }
    }
}
