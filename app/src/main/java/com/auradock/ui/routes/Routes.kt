package com.auradock.ui.routes

import androidx.compose.ui.res.stringResource
import com.auradock.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.auradock.dock.DockUiState
import com.auradock.ui.debug.DebugScreen
import com.auradock.ui.focus.FocusSettingsActions
import com.auradock.ui.focus.FocusSettingsScreen
import com.auradock.ui.focus.FocusSettingsUiState
import com.auradock.ui.focus.VipActions
import com.auradock.ui.focus.VipUiState
import com.auradock.ui.onboarding.OnboardingActions
import com.auradock.ui.onboarding.OnboardingScreen
import com.auradock.ui.onboarding.OnboardingUiState
import com.auradock.ui.onboarding.ScreensaverTestActions
import com.auradock.ui.onboarding.ScreensaverTestScreen
import com.auradock.ui.onboarding.SetupActions
import com.auradock.ui.onboarding.SetupPermission
import com.auradock.ui.onboarding.SetupScreen
import com.auradock.ui.onboarding.SetupUiState
import com.auradock.dock.SplitUiState
import com.auradock.dock.world.WorldUiState
import com.auradock.ui.screens.ComingSoonTemplate
import com.auradock.ui.screens.TemplateGalleryUiState
import com.auradock.ui.screens.dashboard.DashboardActions
import com.auradock.ui.screens.dashboard.DashboardScreen
import com.auradock.ui.screens.dashboard.DashboardUiState
import com.auradock.ui.viewmodel.CalendarPermissionUiState
import com.auradock.ui.viewmodel.StandbyViewModel
import com.auradock.weather.usableAt

/*
 * The "routes": the thin layer between the ViewModel and the screens.
 *
 * A route collects the ViewModel's flows, folds them into the screen's UiState, and maps each screen action onto a ViewModel
 * call. It holds no layout and no logic of its own. The screens themselves (DashboardScreen, FocusSettingsScreen, ...) are
 * stateless, so a redesign only ever touches those, never this file. See docs/design/DESIGN.md.
 */

/** Things only the Activity can do (open a system settings page), and what it knows about the system. */
data class SystemSettings(
    val screensaverSelected: Boolean,
    val openScreensaverSettings: () -> Unit,
    val openDisplaySettings: () -> Unit
)

/** Moving between the pages that hang off the dashboard. */
data class Navigation(
    val openTemplates: () -> Unit = {},
    val openFocus: () -> Unit = {},
    val openSetup: () -> Unit = {},
    val openScreensaverTest: () -> Unit = {},
    val openDebug: () -> Unit = {},
    val openPhotos: () -> Unit = {},
    val openTasks: () -> Unit = {},
    val backToDashboard: () -> Unit = {}
)

@Composable
fun DashboardRoute(viewModel: StandbyViewModel, navigation: Navigation, modifier: Modifier = Modifier) {
    val template by viewModel.currentTemplate.collectAsState()
    val time by viewModel.currentTimeMillis.collectAsState()
    val weather by viewModel.weather.collectAsState()
    val events by viewModel.todayEvents.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val calendarPermission by viewModel.calendarPermissionState.collectAsState()
    val summary by viewModel.undockSummary.collectAsState()
    val shutdownOffer by viewModel.shutdownOffer.collectAsState()
    val screensaverBanner by viewModel.screensaverBanner.collectAsState()
    val firstName by viewModel.firstName.collectAsState()
    val whenIDock by viewModel.whenIDock.collectAsState()
    val lastFocusMinutes by viewModel.lastFocusMinutes.collectAsState()
    val focusSessionEndsAt by viewModel.focusSessionEndsAt.collectAsState()
    val accents by viewModel.accents.collectAsState()
    val dashWorldHome by viewModel.worldHome.collectAsState()
    val dashWorldCities by viewModel.worldCities.collectAsState()
    val dashSplitStacks by viewModel.splitStacks.collectAsState()
    val dashTimer by com.auradock.dock.live.LiveActivities.hub.timer.state.collectAsState()
    val dashExactAlarms by viewModel.exactAlarmsAllowed.collectAsState()

    DashboardScreen(
        state = DashboardUiState(
            template = template,
            accents = accents,
            world = WorldUiState(dashWorldHome, dashWorldCities),
            split = SplitUiState(dashSplitStacks),
            timeMillis = time,
            weather = weather.usableAt(time),
            events = events,
            tasks = tasks,
            calendarPermission = calendarPermission,
            undockSummary = summary,
            offerShutdown = shutdownOffer,
            screensaverBanner = screensaverBanner,
            firstName = firstName,
            askBeforeDocking = whenIDock == com.auradock.focus.WhenIDock.ASK && (focusSessionEndsAt ?: 0L) <= System.currentTimeMillis(),
            lastFocusMinutes = lastFocusMinutes,
            refused = rememberRefused(viewModel),
            timerRunning = dashTimer.phase != com.auradock.dock.live.TimerPhase.IDLE,
            lastTimerMinutes = com.auradock.dock.live.LiveActivities.timerEntry.lastMinutes,
            timerInexact = !dashExactAlarms
        ),
        actions = DashboardActions(
            onOpenBen = { viewModel.ben.open() },
            onStartTimer = { viewModel.startTimerAndDock(it) },
            onShowTimer = { viewModel.showTimerAndDock() },
            onTurnOn = { viewModel.allow(it) },
            onToggleTask = { viewModel.setTaskDone(it, !it.done) },
            onOpenTemplates = navigation.openTemplates,
            onOpenTasks = navigation.openTasks,
            onDockNow = { viewModel.dockNowTapped() },
            onStartFocusAndDock = viewModel::dockSheetStartFocus,
            onJustDock = viewModel::dockSheetJustDock,
            onEnableCalendarAccess = { viewModel.askPermission(SetupPermission.CALENDAR) },
            onDismissUndockSummary = { viewModel.dismissUndockSummary() },
            onShutdownShown = { viewModel.shutdownShown(it) },
            onSaveTomorrow = { title, dueAt -> viewModel.saveTomorrowTask(title, dueAt) },
            onDismissScreensaverNote = { viewModel.dismissScreensaverNote() },
            onTryScreensaverAgain = {
                viewModel.snoozeScreensaverHint()
                navigation.openScreensaverTest()
            }
        ),
        modifier = modifier
    )
}

@Composable
fun TasksRoute(viewModel: StandbyViewModel, modifier: Modifier = Modifier) {
    val time by viewModel.currentTimeMillis.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val intention by viewModel.intention.collectAsState()
    val exactAlarmsAllowed by viewModel.exactAlarmsAllowed.collectAsState()
    val allTasks by viewModel.allTasks.collectAsState()
    com.auradock.ui.tasks.TasksScreen(
        state = com.auradock.ui.tasks.TasksUiState(timeMillis = time, tasks = tasks, intention = intention, exactAlarmsAllowed = exactAlarmsAllowed, refused = rememberRefused(viewModel), allTasks = allTasks),
        actions = com.auradock.ui.tasks.TasksActions(
            onTurnOn = { viewModel.allow(it) },
            onAllowExactAlarms = { viewModel.askPermission(SetupPermission.EXACT_ALARMS) },
            onSave = { id, title, dueAt, showFrom -> viewModel.saveTask(id, title, dueAt, showFrom) },
            onToggle = { viewModel.setTaskDone(it, !it.done) },
            onDelete = { viewModel.deleteTask(it) },
            onToggleIntention = { viewModel.setIntentionDone(it) }
        ),
        modifier = modifier
    )
}

@Composable
private fun rememberGalleryState(viewModel: StandbyViewModel): TemplateGalleryUiState {
    val template by viewModel.currentTemplate.collectAsState()
    val time by viewModel.currentTimeMillis.collectAsState()
    val weather by viewModel.weather.collectAsState()
    val events by viewModel.todayEvents.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val accents by viewModel.accents.collectAsState()
    val worldHome by viewModel.worldHome.collectAsState()
    val worldCities by viewModel.worldCities.collectAsState()
    val splitStacks by viewModel.splitStacks.collectAsState()
    return TemplateGalleryUiState(
        selected = template,
        dockState = DockUiState(time, weather.usableAt(time), events.orEmpty(), tasks.orEmpty(), accents = accents, world = WorldUiState(worldHome, worldCities), split = SplitUiState(splitStacks))
    )
}

@Composable
fun TemplateGalleryRoute(viewModel: StandbyViewModel, navigation: Navigation, modifier: Modifier = Modifier) {
    DisposableEffect(viewModel) { onDispose { viewModel.clearInterestMessage() } }
    val interestMessage by viewModel.interestMessage.collectAsState()
    val gallery = rememberGalleryState(viewModel)
    val context = androidx.compose.ui.platform.LocalContext.current
    val nextAlarm = com.auradock.dock.rememberNextAlarm(gallery.dockState.timeMillis / 60_000L) { com.auradock.dock.readNextAlarm(context) }
    com.auradock.ui.screens.TemplatesScreen(
        // Only the Templates tab gets the Coming soon cards; onboarding shares rememberGalleryState and keeps the defaults (none).
        state = gallery.copy(
            dockState = gallery.dockState.copy(nextAlarmMillis = nextAlarm),
            comingSoon = ComingSoonTemplate.entries,
            interestMessage = interestMessage,
            nightMode = viewModel.nightMode.collectAsState().value
        ),
        onApply = {
            viewModel.setTemplate(it)
            viewModel.askForWeather(it)
            navigation.backToDashboard()
        },
        onPickPalette = viewModel::setAccent,
        onPickCities = viewModel::setWorldCities,
        onInterest = viewModel::templateInterest,
        modifier = modifier
    )
}

/** The permissions that are allowed right now. Each flow is re-checked when the app resumes (see MainActivity.onResume). */
@Composable
private fun rememberGrantedPermissions(viewModel: StandbyViewModel): Set<SetupPermission> {
    val calendar by viewModel.calendarPermissionState.collectAsState()
    val notificationAccess by viewModel.hasNotificationAccess.collectAsState()
    val dndAccess by viewModel.dndAccessGranted.collectAsState()
    val location by viewModel.locationPermissionState.collectAsState()
    val postNotifications by viewModel.postNotificationsGranted.collectAsState()
    val exactAlarms by viewModel.exactAlarmsAllowed.collectAsState()
    val contacts by viewModel.contactsGranted.collectAsState()
    val battery by viewModel.batteryUnrestricted.collectAsState()
    return buildSet {
        if (battery) add(SetupPermission.BATTERY)
        if (calendar == CalendarPermissionUiState.GRANTED) add(SetupPermission.CALENDAR)
        if (notificationAccess) add(SetupPermission.NOTIFICATION_ACCESS)
        if (dndAccess) add(SetupPermission.DND_ACCESS)
        if (location == CalendarPermissionUiState.GRANTED) add(SetupPermission.LOCATION)
        if (postNotifications) add(SetupPermission.POST_NOTIFICATIONS)
        if (exactAlarms) add(SetupPermission.EXACT_ALARMS)
        if (contacts) add(SetupPermission.CONTACTS)
    }
}

/** The permissions asked about and still not allowed: each feature shows "Turn on ... to use this" for its own. */
@Composable
private fun rememberRefused(viewModel: StandbyViewModel): Set<SetupPermission> {
    val asked by viewModel.asked.collectAsState()
    val granted = rememberGrantedPermissions(viewModel)
    return SetupPermission.entries.filter { it.name in asked && it !in granted }.toSet()
}

@Composable
fun SetupRoute(viewModel: StandbyViewModel, modifier: Modifier = Modifier) {
    SetupScreen(SetupUiState(granted = rememberGrantedPermissions(viewModel)), SetupActions(onAllowPermission = viewModel::setupAllow), modifier)
}

/** The Settings tab: the way to every sub-page. */
@Composable
fun SettingsRoute(viewModel: StandbyViewModel, onOpen: (com.auradock.ui.settings.SettingsEntry) -> Unit, modifier: Modifier = Modifier) {
    val granted = rememberGrantedPermissions(viewModel)
    val status = stringResource(R.string.focus_settings_allowed_count, granted.count { it.inSetup }, SetupPermission.entries.count { it.inSetup })
    com.auradock.ui.settings.SettingsScreen(status, onOpen, modifier)
}

@Composable
fun AboutRoute(viewModel: StandbyViewModel, onOpenDebug: () -> Unit, onOpenPrivacy: () -> Unit, onReplayOnboarding: () -> Unit, modifier: Modifier = Modifier) {
    com.auradock.ui.settings.AboutScreen(
        state = com.auradock.ui.settings.AboutUiState(
            version = viewModel.versionLabel,
            shareCrashReports = viewModel.shareCrashReports.collectAsState().value,
            shareAnalytics = viewModel.shareAnalytics.collectAsState().value
        ),
        actions = com.auradock.ui.settings.AboutActions(
            onShareCrashReports = viewModel::setShareCrashReports,
            onShareAnalytics = viewModel::setShareAnalytics,
            onOpenPrivacy = onOpenPrivacy,
            onReplayOnboarding = onReplayOnboarding,
            onOpenDebug = onOpenDebug
        ),
        modifier = modifier
    )
}

/** The guided screensaver test on its own page (from Setup, and from the dashboard's "Try again"). */
@Composable
fun ScreensaverTestRoute(viewModel: StandbyViewModel, system: SystemSettings, modifier: Modifier = Modifier) {
    val test by viewModel.screensaverSteps.collectAsState()
    ScreensaverTestScreen(
        state = test,
        actions = ScreensaverTestActions(onChoose = system.openScreensaverSettings, onSetTimeout = system.openDisplaySettings),
        modifier = modifier
    )
}

@Composable
fun OnboardingRoute(viewModel: StandbyViewModel, replay: Boolean = false, onExit: () -> Unit = {}, modifier: Modifier = Modifier) {
    val firstName by viewModel.firstName.collectAsState()
    val notifications by viewModel.postNotificationsGranted.collectAsState()
    val template by viewModel.currentTemplate.collectAsState()
    OnboardingScreen(
        state = OnboardingUiState(
            gallery = rememberGalleryState(viewModel),
            firstName = firstName,
            currentTemplate = if (replay) template else null,
            notificationsGranted = notifications,
            replay = replay,
            heyBen = viewModel.heyBen.collectAsState().value
        ),
        actions = OnboardingActions(
            onHeyBen = viewModel::setHeyBen,
            onName = viewModel::setFirstName,
            onPickTemplate = { viewModel.setTemplate(it) },
            onAllowNotifications = { if (!notifications) viewModel.requestPostNotifications() },
            onStep = { viewModel.onboardingStep(it) },
            onFinish = { if (replay) onExit() else viewModel.finishOnboarding() },
            onExit = onExit
        ),
        modifier = modifier
    )
}

/** The pages that share the Focus state and actions. */
enum class FocusPageKind { TAB, FOCUS, DOCK, NOTIFICATIONS }

@Composable
fun FocusSettingsRoute(
    viewModel: StandbyViewModel,
    modifier: Modifier = Modifier,
    kind: FocusPageKind = FocusPageKind.FOCUS,
    onOpenFocusSettings: () -> Unit = {},
    onOpenScreensaverTest: () -> Unit = {}
) {
    LaunchedEffect(Unit) { viewModel.loadApps() }
    val dndAccess by viewModel.dndAccessGranted.collectAsState()
    val notificationAccess by viewModel.hasNotificationAccess.collectAsState()
    val apps by viewModel.apps.collectAsState()
    val picked by viewModel.pickedApps.collectAsState()
    val showText by viewModel.showMessageText.collectAsState()
    val nowPlayingOpen by viewModel.nowPlayingAutoOpen.collectAsState()
    val vips by viewModel.vips.collectAsState()
    val ringThrough by viewModel.vipRingThrough.collectAsState()
    val onLoan by viewModel.vipsOnLoan.collectAsState()
    val vipConfirming by viewModel.vipConfirming.collectAsState()
    val time by viewModel.currentTimeMillis.collectAsState()
    val weekly by viewModel.weeklyFocus.collectAsState()
    val whenIDock by viewModel.whenIDock.collectAsState()
    val focusSessionEndsAt by viewModel.focusSessionEndsAt.collectAsState()
    val exactAlarmsAllowed by viewModel.exactAlarmsAllowed.collectAsState()
    val timerSnapshot by com.auradock.dock.live.LiveActivities.hub.timer.state.collectAsState()

    val lastFocusMinutes by viewModel.lastFocusMinutes.collectAsState()

    val state = FocusSettingsUiState(
            hasDndAccess = dndAccess,
            hasNotificationAccess = notificationAccess,
            apps = apps,
            pickedApps = picked,
            showMessageText = showText,
            nowPlayingAutoOpen = nowPlayingOpen,
            vip = VipUiState(vips = vips, ringThrough = ringThrough, onLoan = onLoan, confirming = vipConfirming),
            nightMode = viewModel.nightMode.collectAsState().value,
            nowMillis = time,
            weeklyFocus = weekly,
            whenIDock = whenIDock,
            idleDock = viewModel.idleDock.collectAsState().value,
            heyBen = viewModel.heyBen.collectAsState().value,
            heyBenStatus = viewModel.heyBenStatus.collectAsState().value,
            focusSessionEndsAt = focusSessionEndsAt,
            timerRunning = timerSnapshot.phase != com.auradock.dock.live.TimerPhase.IDLE,
            exactAlarmsAllowed = exactAlarmsAllowed,
            lastFocusMinutes = lastFocusMinutes,
            refused = rememberRefused(viewModel)
    )
    val actions = FocusSettingsActions(
            onHeyBen = viewModel::setHeyBen,
            onTurnOn = { viewModel.allow(it) },
            onOpenDndSettings = { viewModel.askPermission(SetupPermission.DND_ACCESS) },
            onOpenNotificationAccess = { viewModel.askPermission(SetupPermission.NOTIFICATION_ACCESS) },
            onToggleApp = { viewModel.toggleApp(it) },
            onToggleMessageText = { viewModel.setShowMessageText(it) },
            onToggleNowPlayingAutoOpen = { viewModel.setNowPlayingAutoOpen(it) },
            onNightMode = viewModel::setNightMode,
            onWhenIDock = viewModel::setWhenIDock,
            onIdleDock = viewModel::setIdleDock,
            onStartFocus = { viewModel.startFocusSession(it) },
            onEndFocus = { viewModel.endFocusSession() },
            onStartTimer = { viewModel.startTimerAndDock(it) },
            onShowTimer = { viewModel.showTimerAndDock() },
            vip = VipActions(
                onAdd = { viewModel.addVipTapped() },
                onRemove = { viewModel.removeVip(it) },
                onToggleRingThrough = { viewModel.setVipRingThrough(it) },
                onPutBack = { viewModel.putVipsBack() },
                onConfirm = { viewModel.confirmVipRingThrough() },
                onCancelConfirm = { viewModel.cancelVipRingThrough() }
            ),
            loadIcon = { viewModel.appIcon(it) }
    )
    when (kind) {
        FocusPageKind.TAB -> com.auradock.ui.focus.FocusScreen(state, actions, onOpenSettings = onOpenFocusSettings, modifier = modifier)
        FocusPageKind.FOCUS -> FocusSettingsScreen(state, actions, modifier = modifier)
        FocusPageKind.NOTIFICATIONS -> com.auradock.ui.focus.NotificationSettingsScreen(state, actions, modifier = modifier)
        FocusPageKind.DOCK -> com.auradock.ui.settings.DockSettingsScreen(
            state, actions,
            screensaverTest = viewModel.screensaverSteps.collectAsState().value,
            // The last reading, however old: the page says when it is from.
            weather = viewModel.weather.collectAsState().value,
            onOpenScreensaverTest = onOpenScreensaverTest,
            modifier = modifier
        )
    }
}

/**
 * The photo albums (Settings, Photos): the library is the same singleton the dock reads. [onChoosePhotos] opens the system photo picker for an
 * album from the Activity (the picked photos are copied in by the library); a new album is made first and then gets its photos.
 */
@Composable
fun PhotoAlbumsRoute(library: com.auradock.dock.photos.PhotoLibrary, onChoosePhotos: (albumId: String) -> Unit, modifier: Modifier = Modifier) {
    val state by library.state.collectAsState()
    val showPlaces by library.showPlaces.collectAsState()
    com.auradock.ui.photos.PhotoAlbumsScreen(
        state = com.auradock.ui.photos.PhotoAlbumsUiState(albums = state.albums, showPlaces = showPlaces),
        actions = com.auradock.ui.photos.PhotoAlbumsActions(
            onCreate = { name -> onChoosePhotos(library.createAlbum(name)) },
            onAddPhotos = onChoosePhotos,
            onRename = library::rename,
            onDelete = library::delete,
            onShowPlaces = library::setShowPlaces
        ),
        modifier = modifier
    )
}

/** The hidden debug page: activation numbers from the local event log. */
@Composable
fun DebugRoute(viewModel: StandbyViewModel, modifier: Modifier = Modifier) {
    val summary by androidx.compose.runtime.produceState<com.auradock.analytics.ActivationSummary?>(initialValue = null) { value = viewModel.debugSummary() }
    DebugScreen(summary = summary, version = viewModel.versionLabel, onSendTestEvents = viewModel::sendTestEvents, modifier = modifier)
}
