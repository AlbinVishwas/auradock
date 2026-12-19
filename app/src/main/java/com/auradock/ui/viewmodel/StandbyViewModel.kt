package com.auradock.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auradock.data.CalendarEvent
import com.auradock.dock.DockModeState
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.auradock.focus.AppCatalog
import com.auradock.focus.AppEntry
import com.auradock.focus.DndController
import com.auradock.analytics.AnalyticsEvents
import com.auradock.dock.menu.DockHintStore
import com.auradock.dock.menu.DockMenuAction
import com.auradock.dock.menu.DockMenuController
import com.auradock.ui.screens.ComingSoonTemplate
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.permissions.PermissionPrompts
import com.auradock.ui.onboarding.SetupPermission
import com.auradock.focus.DockFocusController
import com.auradock.focus.vip.Vip
import com.auradock.focus.vip.VipContacts
import com.auradock.focus.FocusSettings
import com.auradock.onboarding.OnboardingState
import com.auradock.permissions.canScheduleExactAlarms
import com.auradock.dock.DockTemplate
import com.auradock.dock.TemplateRepository
import com.auradock.ui.theme.BoldPalette
import com.auradock.tasks.TaskEntity
import com.auradock.tasks.TaskRepository
import com.auradock.weather.Weather
import com.auradock.weather.WeatherRepository
import com.auradock.data.CalendarRepository
import com.auradock.intention.IntentionRepository
import com.auradock.intention.IntentionLine
import com.auradock.intention.intentionLine
import com.auradock.sessions.FocusStats
import com.auradock.sessions.SessionSummary
import com.auradock.sessions.WeeklyFocus
import com.auradock.sessions.SessionTracker
import com.auradock.time.MinuteClock
import android.content.Context
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StandbyViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val calendarRepository: CalendarRepository,
    private val appCatalog: AppCatalog,
    private val templateRepository: TemplateRepository,
    private val splitRepository: com.auradock.dock.split.SplitRepository,
    private val taskRepository: TaskRepository,
    private val weatherRepository: WeatherRepository,
    private val focusSettings: FocusSettings,
    private val dndController: DndController,
    private val dockFocus: DockFocusController,
    private val vipContacts: VipContacts,
    private val screensaverTest: com.auradock.screensaver.ScreensaverTest,
    private val events: com.auradock.analytics.EventLog,
    private val onboardingState: OnboardingState,
    private val focusSession: com.auradock.focus.FocusSession,
    private val sessions: SessionTracker,
    private val intentions: IntentionRepository,
    private val dockHints: DockHintStore,
    private val night: com.auradock.dock.night.NightRepository,
    focusStats: FocusStats,
    minuteClock: MinuteClock,
    private val profile: com.auradock.profile.UserProfile,
    benFactory: com.auradock.ben.BenFactory,
    private val benSettings: com.auradock.ben.BenSettings,
    val wake: com.auradock.ben.wake.WakeWordController
) : ViewModel() {

    private val _benMicRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val _benContactsRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** The system's microphone prompt is wanted (the first mic tap): the Activity shows it, then calls [com.auradock.ben.BenController.onMicGranted]. */
    val benMicRequests: SharedFlow<Unit> = _benMicRequests

    /** Same for Contacts, when Ben needs it to find a person. */
    val benContactsRequests: SharedFlow<Unit> = _benContactsRequests

    /** "Listen for 'Hey Ben'" (0.5.0): off until the user turns it on. */
    val heyBen: StateFlow<Boolean> = benSettings.heyBen
    private val micAllowed = MutableStateFlow(wake.micAllowed())

    /** What the switch's row says: off, needs the microphone, getting the speech files, failed, or listening while the dock is on. */
    val heyBenStatus: StateFlow<com.auradock.ben.wake.HeyBenStatus> =
        combine(benSettings.heyBen, micAllowed, wake.model.status) { on, mic, model -> com.auradock.ben.wake.HeyBenStatus.of(on, mic, model) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, com.auradock.ben.wake.HeyBenStatus.OFF)

    /**
     * Turning it on asks for the microphone (the first time) and fetches the speech files once; turning it off stops listening at once. Nothing is
     * heard until a dock is on screen and all of it is ready ([com.auradock.ben.wake.WakeWordRules]).
     */
    fun setHeyBen(on: Boolean) {
        benSettings.setHeyBen(on)
        if (on) {
            if (!wake.micAllowed()) _benMicRequests.tryEmit(Unit)
            viewModelScope.launch {
                wake.model.reset()
                wake.model.download()
                wake.reevaluate()
            }
        } else wake.reevaluate()
    }

    /** The microphone prompt was answered (or the user came back from Settings): read it again and look at whether to listen. */
    fun refreshMic() {
        micAllowed.value = wake.micAllowed()
        wake.reevaluate()
    }

    /** Ben (0.5.0): one per app window. Home's "Ask Ben" and the dock's Ben button open his sheet. */
    val ben: com.auradock.ben.BenController = benFactory.create(
        viewModelScope,
        requestMic = { _benMicRequests.tryEmit(Unit) },
        requestContacts = { _benContactsRequests.tryEmit(Unit) }
    )


    /** Shown in Home's greeting only. Never logged or sent anywhere. */
    val firstName: StateFlow<String> = profile.firstName
    fun setFirstName(name: String) = profile.setFirstName(name)

    /** Focus time over the last seven days. Null until the first read, so the line does not flash "start a session". */
    val weeklyFocus: StateFlow<WeeklyFocus?> = focusStats.weekly
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** True while the card of a finished session may ask "Tomorrow's top task?" (an evening session, not yet asked this evening). */
    val shutdownOffer: StateFlow<Boolean> = sessions.summary.map { com.auradock.Features.FEATURE_RITUALS && it != null && intentions.shutdownEligible(it.endedAt) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** The question was shown: not again this evening. */
    fun shutdownShown(endedAt: Long) = intentions.markShutdownOffered(endedAt)

    /** Tomorrow's top task: a task that appears tomorrow (at [dueAt] if given), and tomorrow's suggested morning intention. */
    fun saveTomorrowTask(title: String, dueAt: Long?) {
        viewModelScope.launch {
            val now = minuteClockNow()
            taskRepository.add(title, dueAt, showFrom = com.auradock.intention.tomorrowStart(now))
            intentions.suggestForTomorrow(title)
            events.log(AnalyticsEvents.SHUTDOWN_USED)
        }
        if (dueAt != null) askOnFirstUse(*PermissionPrompts.forTimedTask(grantedPermissions(), askedPermissions()).toTypedArray())
    }
    private fun minuteClockNow() = currentTimeMillis.value

    /** Today's morning intention for the top of the Today card (null when there is none). */
    val intention: StateFlow<IntentionLine?> = intentions.today.map { if (com.auradock.Features.FEATURE_RITUALS) intentionLine(it.entry) else null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun setIntentionDone(done: Boolean) { intentions.setDone(done) }

    /** The guided screensaver test: which of its three steps are done, and the note the dashboard shows about it. */
    val screensaverSteps: StateFlow<com.auradock.screensaver.ScreensaverTestUiState> = screensaverTest.steps
    val screensaverBanner: StateFlow<com.auradock.screensaver.ScreensaverBanner> = screensaverTest.banner
    fun dismissScreensaverNote() = screensaverTest.dismissBanner()
    fun snoozeScreensaverHint() = screensaverTest.snoozeHint()

    /** The card shown after a focus session of two minutes or more, until it is dismissed. */
    val undockSummary: StateFlow<SessionSummary?> = sessions.summary
    fun dismissUndockSummary() = sessions.dismissSummary()


    /** Current time, refreshed at the start of every minute. Shared by the clock, preview and dashboard date. */
    val currentTimeMillis: StateFlow<Long> = minuteClock.minutes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), minuteClock.currentMillis())

    /** The saved template choice (shared with the screensaver). */
    val currentTemplate: StateFlow<DockTemplate> = templateRepository.selected

    /** The Split dock's stacks (the gallery and the dashboard draw its card with them). */
    val splitStacks: StateFlow<com.auradock.dock.split.SplitStacks> = splitRepository.stacks

    /** The World dock: where the weather was read (home) and the extra cities picked in the gallery. */
    val worldHome: StateFlow<com.auradock.dock.world.GeoPoint?> = weatherRepository.place
    val worldCities: StateFlow<List<com.auradock.dock.world.WorldCity>> = templateRepository.worldCities
    fun setWorldCities(cities: List<com.auradock.dock.world.WorldCity>) = templateRepository.setWorldCities(cities)

    /** Each face's accent (saved; the gallery previews it live as each dot is tapped). */
    val accents: StateFlow<com.auradock.dock.FaceAccents> = templateRepository.accents
    fun setAccent(template: DockTemplate, accent: BoldPalette) = templateRepository.selectAccent(template, accent)

    // Whether the in-app dock is showing ("Dock now"). Lives here so rotation does not lose it.
    private val dockMode = MutableStateFlow(DockModeState())
    val dockVisible: StateFlow<Boolean> = dockMode.map { it.visible }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        // Housekeeping: finished tasks from before today are hidden already; delete them.
        viewModelScope.launch { taskRepository.purgeOldDone() }
        // Alarms can be lost (a restart, a force-stop); set the pending ones again whenever the app opens.
        viewModelScope.launch { taskRepository.rescheduleAlarms() }
    }

    /** Null until the first load finishes, so the screen never claims "nothing planned" before it knows. */
    val tasks: StateFlow<List<TaskEntity>?> = taskRepository.todayTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Every task of every day: the day strip's lists. */
    val allTasks: StateFlow<List<TaskEntity>> = taskRepository.allTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Adds a task when [id] is null, otherwise edits that task. [showFrom] is the start of the task's day. */
    fun saveTask(id: Long?, title: String, dueAt: Long?, showFrom: Long) {
        viewModelScope.launch {
            if (id == null) taskRepository.add(title, dueAt, showFrom) else taskRepository.edit(id, title, dueAt, showFrom)
        }
        if (dueAt != null) askOnFirstUse(*PermissionPrompts.forTimedTask(grantedPermissions(), askedPermissions()).toTypedArray())
    }

    /** True if AuraDock may set exact alarms (Android 12+ asks the user in settings). */
    private val _exactAlarmsAllowed = MutableStateFlow(canScheduleExactAlarms(context))
    val exactAlarmsAllowed: StateFlow<Boolean> = _exactAlarmsAllowed.asStateFlow()

    fun refreshExactAlarmAccess() {
        _exactAlarmsAllowed.value = canScheduleExactAlarms(context)
    }

    fun openExactAlarmSettings() {
        _permissionActions.tryEmit(PermissionAction.OpenExactAlarmSettings)
    }

    private val _postNotificationsGranted = MutableStateFlow(notificationsAllowed())
    /** True if AuraDock may show notifications (always true before Android 13, unless switched off in settings). */
    val postNotificationsGranted: StateFlow<Boolean> = _postNotificationsGranted.asStateFlow()
    private var postNotificationsBlocked = false // the system will not ask again: only app settings can allow it

    private fun notificationsAllowed() = androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun refreshPostNotifications() {
        _postNotificationsGranted.value = notificationsAllowed()
    }

    fun onPostNotificationsResult(granted: Boolean, permanentlyDenied: Boolean) {
        postNotificationsBlocked = !granted && permanentlyDenied
        refreshPostNotifications()
    }

    /** The user tapped "Allow" for notifications: the system dialog, or app settings once the dialog will not show. */
    fun requestPostNotifications() {
        val canAsk = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU && !postNotificationsBlocked
        _permissionActions.tryEmit(if (canAsk) PermissionAction.RequestNotificationPermission else PermissionAction.OpenAppSettings)
    }

    fun setTaskDone(task: TaskEntity, done: Boolean) {
        viewModelScope.launch { taskRepository.setDone(task.id, done) }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch { taskRepository.delete(task.id) }
    }

    val weather: StateFlow<Weather?> = weatherRepository.weather

    private val _locationPermissionState = MutableStateFlow(locationState())
    val locationPermissionState: StateFlow<CalendarPermissionUiState> = _locationPermissionState.asStateFlow()

    private fun locationState() =
        if (weatherRepository.hasLocationPermission()) CalendarPermissionUiState.GRANTED else CalendarPermissionUiState.DENIED

    fun refreshLocationPermission() {
        // keep "permanently denied" until the user grants it: only Android settings can undo it
        _locationPermissionState.value =
            if (weatherRepository.hasLocationPermission()) CalendarPermissionUiState.GRANTED
            else if (_locationPermissionState.value == CalendarPermissionUiState.PERMANENTLY_DENIED) CalendarPermissionUiState.PERMANENTLY_DENIED
            else CalendarPermissionUiState.DENIED
    }

    fun onLocationPermissionResult(granted: Boolean, permanentlyDenied: Boolean) {
        _locationPermissionState.value = when {
            granted -> CalendarPermissionUiState.GRANTED
            permanentlyDenied -> CalendarPermissionUiState.PERMANENTLY_DENIED
            else -> CalendarPermissionUiState.DENIED
        }
        if (granted) weatherRepository.refreshIfStale()
    }

    /** The user tapped "Allow location for weather". */
    fun requestLocationPermission() {
        when (_locationPermissionState.value) {
            CalendarPermissionUiState.GRANTED -> Unit
            CalendarPermissionUiState.DENIED -> _permissionActions.tryEmit(PermissionAction.RequestLocationPermission)
            CalendarPermissionUiState.PERMANENTLY_DENIED -> _permissionActions.tryEmit(PermissionAction.OpenAppSettings)
        }
    }

    /** The app is visible: refresh the weather if the cache is 30+ minutes old. */
    fun refreshWeather() = weatherRepository.refreshIfStale()

    // ── Permission sheets: each permission is asked when its feature is first used ──────────────

    private val promptPrefs = context.getSharedPreferences("auradock_prefs", Context.MODE_PRIVATE)
    private val promptQueue = MutableStateFlow<List<SetupPermission>>(emptyList())

    /** The permission whose card is showing as a sheet right now, or null. */
    val permissionPrompt: StateFlow<SetupPermission?> = promptQueue.map { it.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** The permissions AuraDock has already asked about (the first-use sheet shows only once for each). */
    private fun askedPermissions(): Set<String> {
        val asked = promptPrefs.getStringSet("permissions_asked", emptySet()).orEmpty()
        return if (promptPrefs.getBoolean("asked_post_notifications", false)) asked + SetupPermission.POST_NOTIFICATIONS.name else asked
    }

    private val _asked by lazy { MutableStateFlow(askedPermissions()) }

    /** Names of the permissions already asked about: one that is still not allowed shows "Turn on ... to use this" where it is needed. */
    val asked: StateFlow<Set<String>> get() = _asked.asStateFlow()

    private fun markAsked(permission: SetupPermission) {
        promptPrefs.edit().putStringSet("permissions_asked", askedPermissions() + permission.name).apply()
        _asked.value = askedPermissions()
    }

    private val _batteryUnrestricted = MutableStateFlow(backgroundAllowed())
    /** False only when the user (or the phone) has restricted AuraDock's background use. */
    val batteryUnrestricted: StateFlow<Boolean> = _batteryUnrestricted.asStateFlow()

    private fun backgroundAllowed() = android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.P ||
        context.getSystemService(android.app.ActivityManager::class.java)?.isBackgroundRestricted != true

    /** Work waiting for the sheets (and Android's page after "Continue") to be done with: opening the dock, starting a timer. */
    private var afterPrompts: (() -> Unit)? = null
    private var awaitingReturn = false

    private fun runAfterPrompts() {
        if (promptQueue.value.isNotEmpty() || awaitingReturn) return
        afterPrompts?.let { afterPrompts = null; it() }
    }

    /** The app is back in front (from Android's prompt or settings page, or just opened). */
    fun onReturned() {
        _batteryUnrestricted.value = backgroundAllowed()
        if (!awaitingReturn) return
        awaitingReturn = false
        runAfterPrompts()
    }

    /** Runs [then] after showing, once each, the sheets of those [permissions] still to be asked. */
    private fun afterAsking(permissions: List<SetupPermission>, then: () -> Unit) {
        val ask = permissions.filter { PermissionPrompts.askOnFirstUse(it, isGranted(it), askedPermissions()) }
        if (ask.isEmpty()) then() else {
            afterPrompts = then
            ask.forEach(::enqueue)
        }
    }

    fun isGranted(permission: SetupPermission): Boolean = when (permission) {
        SetupPermission.CALENDAR -> _calendarPermissionState.value == CalendarPermissionUiState.GRANTED
        SetupPermission.NOTIFICATION_ACCESS -> hasNotificationAccess.value
        SetupPermission.DND_ACCESS -> _dndAccessGranted.value
        SetupPermission.LOCATION -> _locationPermissionState.value == CalendarPermissionUiState.GRANTED
        SetupPermission.POST_NOTIFICATIONS -> _postNotificationsGranted.value
        SetupPermission.EXACT_ALARMS -> _exactAlarmsAllowed.value
        SetupPermission.CONTACTS -> vipContacts.canRead()
        SetupPermission.BATTERY -> _batteryUnrestricted.value
        SetupPermission.SCREENSAVER -> com.auradock.permissions.isAuraDockScreensaver(context)
    }

    /** Records each permission the first time it is seen allowed (from the sheet, from Setup or from Android's own settings). */
    fun noteGrantedPermissions() {
        val logged = promptPrefs.getStringSet("permissions_logged", emptySet()).orEmpty()
        // Unrestricted battery is Android's default, not something the user allowed.
        val fresh = grantedPermissions().minus(SetupPermission.BATTERY).map { it.name }.toSet() - logged
        if (fresh.isEmpty()) return
        fresh.forEach { events.log(AnalyticsEvents.PERMISSION_GRANTED, it) }
        promptPrefs.edit().putStringSet("permissions_logged", logged + fresh).apply()
    }

    private fun grantedPermissions(): Set<SetupPermission> = SetupPermission.entries.filter { isGranted(it) }.toSet()

    private fun enqueue(permission: SetupPermission) {
        promptQueue.update { if (permission in it) it else it + permission }
    }

    /** The user tapped an "Allow" for a feature: its permission card shows as a sheet (unless it is already allowed). */
    fun askPermission(permission: SetupPermission) {
        if (!isGranted(permission)) enqueue(permission)
    }

    /** A feature is being used for the first time: show the card once, never again by itself. */
    private fun askOnFirstUse(vararg permissions: SetupPermission) {
        permissions.filter { PermissionPrompts.askOnFirstUse(it, isGranted(it), askedPermissions()) }.forEach(::enqueue)
    }

    /** The sheet was answered: "Allow" goes on to Android, "Skip" just closes it. */
    fun answerPrompt(allow: Boolean) {
        val permission = promptQueue.value.firstOrNull() ?: return
        markAsked(permission)
        if (!allow) events.log(AnalyticsEvents.PERMISSION_SKIPPED, permission.name)
        promptQueue.update { it.drop(1) }
        if (!allow && permission == SetupPermission.DND_ACCESS) pendingFocusMinutes = null
        if (allow) {
            awaitingReturn = true
            allow(permission, pickAfterGrant = permission == SetupPermission.CONTACTS && pickContactAfterSheet)
        }
        runAfterPrompts()
    }

    /** Goes straight to Android's own prompt or settings page for [permission] (used by the sheet and by the Setup page). */
    fun allow(permission: SetupPermission, pickAfterGrant: Boolean = false) {
        when (permission) {
            SetupPermission.CALENDAR -> requestCalendarPermission()
            SetupPermission.NOTIFICATION_ACCESS -> openNotificationSettings()
            SetupPermission.DND_ACCESS -> openDndAccessSettings()
            SetupPermission.LOCATION -> requestLocationPermission()
            SetupPermission.POST_NOTIFICATIONS -> requestPostNotifications()
            SetupPermission.EXACT_ALARMS -> openExactAlarmSettings()
            SetupPermission.CONTACTS -> {
                pickAfterContactsGrant = pickAfterGrant
                _permissionActions.tryEmit(PermissionAction.RequestContactsRead)
            }
            SetupPermission.BATTERY -> _permissionActions.tryEmit(PermissionAction.OpenBatterySettings)
            SetupPermission.SCREENSAVER -> _permissionActions.tryEmit(PermissionAction.OpenScreensaverSettings)
        }
    }

    // ── Focus (Do Not Disturb while docked) ───────────────────────────────────


    private val _dndAccessGranted = MutableStateFlow(dndController.hasAccess())
    val dndAccessGranted: StateFlow<Boolean> = _dndAccessGranted.asStateFlow()

    /** The user may have just granted DND access on the system page. */
    fun refreshDndAccess() {
        startPendingFocus()
        _dndAccessGranted.value = dndController.hasAccess()
        dockFocus.refreshRespectingGrace()
    }

    fun openDndAccessSettings() {
        _permissionActions.tryEmit(PermissionAction.OpenDndAccessSettings)
    }

    // ── People whose calls ring through ───────────────────────────────────────

    val vips: StateFlow<List<Vip>> = focusSettings.vips

    private val _canWriteContacts = MutableStateFlow(vipContacts.canWrite())

    /** On only if the switch is on *and* the permission to change contacts is still granted. */
    val vipRingThrough: StateFlow<Boolean> = combine(focusSettings.vipRingThrough, _canWriteContacts) { on, can -> on && can }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** How many people AuraDock is still holding a loaned mark for (0 unless something went wrong). */
    val vipsOnLoan: StateFlow<Int> = vipContacts.onLoan

    /** "Add a person": ask for the contacts permission only now, then open the contact picker. */
    fun addVipTapped() {
        pickContactAfterSheet = true
        if (vipContacts.canRead()) _permissionActions.tryEmit(PermissionAction.PickContact) else askPermission(SetupPermission.CONTACTS)
    }

    /** The contacts sheet was opened by "Add a person" (the picker follows), not from Setup. */
    private var pickContactAfterSheet = false

    /** An "Allow" on the Setup page: the sheet first, or Android's page straight away to manage one already allowed. */
    fun setupAllow(permission: SetupPermission) {
        pickContactAfterSheet = false
        if (isGranted(permission)) allow(permission) else askPermission(permission)
    }

    /** After a contacts permission from "Add a person" the picker opens; from Setup it does not. */
    private var pickAfterContactsGrant = false

    fun onContactsReadResult(granted: Boolean, permanentlyDenied: Boolean) {
        _contactsGranted.value = vipContacts.canRead()
        when {
            granted && pickAfterContactsGrant -> _permissionActions.tryEmit(PermissionAction.PickContact)
            permanentlyDenied -> _permissionActions.tryEmit(PermissionAction.OpenAppSettings)
        }
    }

    fun onContactPicked(contact: android.net.Uri) {
        vipContacts.read(contact)?.let { focusSettings.addVip(it) }
        dockFocus.refresh()
    }

    fun removeVip(vip: Vip) {
        focusSettings.removeVip(vip.lookupKey)
        dockFocus.refresh()
    }

    private val _vipConfirming = MutableStateFlow(false)

    /** True while the one-time "Favourites can sync" sheet is showing. */
    val vipConfirming: StateFlow<Boolean> = _vipConfirming.asStateFlow()

    /** "Turn on": the sheet is only ever shown once; then the switch goes on (after the contacts permission, if still needed). */
    fun confirmVipRingThrough() {
        focusSettings.markVipConfirmed()
        _vipConfirming.value = false
        setVipRingThrough(true)
    }

    fun cancelVipRingThrough() {
        _vipConfirming.value = false
    }

    /** The first time it is switched on, a sheet explains the Favourites mark; after that the switch just works. */
    fun setVipRingThrough(enabled: Boolean) {
        if (enabled && !focusSettings.vipConfirmed.value) {
            _vipConfirming.value = true
            return
        }
        if (enabled && !vipContacts.canWrite()) {
            _permissionActions.tryEmit(PermissionAction.RequestContactsWrite)
            return
        }
        focusSettings.setVipRingThrough(enabled)
        dockFocus.refresh() // off: anything loaned goes back at once
    }

    fun onContactsWriteResult(granted: Boolean, permanentlyDenied: Boolean) {
        _canWriteContacts.value = vipContacts.canWrite()
        when {
            granted -> setVipRingThrough(true)
            permanentlyDenied -> _permissionActions.tryEmit(PermissionAction.OpenAppSettings)
        }
    }

    private val _contactsGranted = MutableStateFlow(vipContacts.canRead())

    /** True while the contacts permission is allowed (for the Setup page). */
    val contactsGranted: StateFlow<Boolean> = _contactsGranted.asStateFlow()

    /** The user may have just changed the contacts permissions in system settings. */
    fun refreshContactsAccess() {
        _contactsGranted.value = vipContacts.canRead()
        _canWriteContacts.value = vipContacts.canWrite()
        dockFocus.refresh()
    }

    /** "Put back": gives every loaned mark back now. */
    fun putVipsBack() = vipContacts.giveBack()

    // ── Apps whose notifications the dock shows ───────────────────────────────

    val pickedApps: StateFlow<List<String>> = focusSettings.pickedApps

    val showMessageText: StateFlow<Boolean> = focusSettings.showMessageText

    fun setShowMessageText(show: Boolean) = focusSettings.setShowMessageText(show)

    val nowPlayingAutoOpen: StateFlow<Boolean> = focusSettings.nowPlayingAutoOpen

    fun setNowPlayingAutoOpen(enabled: Boolean) {
        focusSettings.setNowPlayingAutoOpen(enabled)
        if (enabled) askOnFirstUse(SetupPermission.NOTIFICATION_ACCESS) // reading what is playing needs it
    }

    /** A face with weather (or the sun where you are) was chosen: ask for location the first time. */
    fun askForWeather(template: DockTemplate) {
        if (template.usesLocation) askOnFirstUse(SetupPermission.LOCATION)
    }

    private val _apps = MutableStateFlow<List<AppEntry>?>(null)

    /** The launchable apps, or null until loaded. */
    val apps: StateFlow<List<AppEntry>?> = _apps.asStateFlow()

    fun loadApps() {
        if (_apps.value == null) viewModelScope.launch { _apps.value = appCatalog.launchableApps() }
    }

    fun toggleApp(packageName: String) {
        focusSettings.toggleApp(packageName)
        if (!hasNotificationAccess.value) askOnFirstUse(SetupPermission.NOTIFICATION_ACCESS) // the dock strip needs it
    }

    suspend fun appIcon(packageName: String): androidx.compose.ui.graphics.ImageBitmap? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        appCatalog.icon(packageName)?.toBitmap(96, 96)?.asImageBitmap()
    }

    /** False until the first-launch walkthrough has been finished. */
    val onboardingDone: StateFlow<Boolean> = onboardingState.done

    fun finishOnboarding() {
        events.log(AnalyticsEvents.ONBOARDING_STEP, "done")
        // The first setup. It is quick today (one saved flag), so under the aura's 600 ms threshold nothing shows; if it ever grows past
        // that, "Setting up your dock" plays over the app (0.4.2).
        com.auradock.ui.aura.AuraWaits.app.run(
            scope = viewModelScope,
            status = context.getString(com.auradock.R.string.onb_setup_status),
            resultOf = { _: Unit -> context.getString(com.auradock.R.string.onb_setup_done) },
            block = { onboardingState.complete() }
        )
    }

    /** The walkthrough moved to [step] (welcome, how, template, notifications). */
    fun onboardingStep(step: String) = events.log(AnalyticsEvents.ONBOARDING_STEP, step)

    private val _onboardingPreviewing = MutableStateFlow(false)

    /** True while the first-run dock preview shows: the window turns landscape and the system bars hide, like a real dock. */
    val onboardingPreviewing: StateFlow<Boolean> = _onboardingPreviewing.asStateFlow()

    fun setOnboardingPreviewing(previewing: Boolean) {
        _onboardingPreviewing.value = previewing
    }

    fun enterDock(source: String = "dock_now") {
        com.auradock.monitoring.Monitoring.markDockStart(source)
        dockMode.update { it.enterManual() }
    }

    /**
     * The in-app dock's long-press menu: Exit dock closes the dock, End focus puts Do Not Disturb back, Edit widgets opens Split's edit
     * mode (handled by the controller itself). It lives here, so it survives the Activity being recreated when the phone turns over.
     */
    val dockMenu = DockMenuController(viewModelScope, dockFocus.focusOn, dockHints, com.auradock.dock.menu.VoiceAssist(context), com.auradock.dock.live.LiveActivities.timerEntry, canStartFocus = { dockFocus.canOfferStart() }, benEntry = { ben.open() }) { action ->
        when (action) {
            DockMenuAction.EXIT -> dismissDock()
            DockMenuAction.START_FOCUS -> startFocusSession(focusSettings.lastFocusMinutes.value)
            DockMenuAction.UNDO_FOCUS -> undoFocus()
            DockMenuAction.EDIT_WIDGETS -> Unit
        }
    }

    init {
        // The dock closed (unplugged, Back, Exit dock): the menu, its timers, a chosen action and Split's edit mode go with it.
        viewModelScope.launch { dockVisible.collect { if (!it) dockMenu.onDockHidden() } }
    }

    /** "End focus": Do Not Disturb goes back to how it was, for this dock session; the dock stays open. */
    fun undoFocus() {
        events.log(AnalyticsEvents.FOCUS_UNDONE)
        dockFocus.endFocus()
    }

    /** Opens the dock, after the first-dock sheets: a restricted battery, and location for a face that uses it. */
    private fun dockAfterAsking() = afterAsking(
        listOfNotNull(SetupPermission.BATTERY, SetupPermission.SCREENSAVER, SetupPermission.LOCATION.takeIf { currentTemplate.value.usesLocation })
    ) { enterDock() }

    /**
     * "Dock now" from a timer. The first time, with Focus on and no Do Not Disturb access, that sheet comes first; the dock opens
     * once it is answered.
     */
    fun dockNow() {
        afterAsking(PermissionPrompts.forFirstDock(focusSettings.whenIDock.value == com.auradock.focus.WhenIDock.ALWAYS_FOCUS, grantedPermissions(), askedPermissions())) { dockAfterAsking() }
    }
    // ── Dock now and its focus question (0.4.4) ────────────────────────────────

    val whenIDock: StateFlow<com.auradock.focus.WhenIDock> = focusSettings.whenIDock
    val idleDock: StateFlow<com.auradock.dock.idle.IdleDockAfter> = focusSettings.idleDock
    fun setIdleDock(after: com.auradock.dock.idle.IdleDockAfter) = focusSettings.setIdleDock(after)
    val lastFocusMinutes: StateFlow<Int> = focusSettings.lastFocusMinutes
    fun setWhenIDock(choice: com.auradock.focus.WhenIDock) {
        focusSettings.setWhenIDock(choice)
        dockFocus.refresh() // leaving "Always focus" while docked puts the user's settings back at once
    }

    /** A session asked for before Do Not Disturb access was allowed: started on the way back from Android's settings. */
    private var pendingFocusMinutes: Int? = null

    private val dockNowFlow by lazy {
        com.auradock.focus.DockNowFlow(
            focusRunning = { (focusSession.endsAt.value ?: 0L) > System.currentTimeMillis() },
            remember = focusSettings::setWhenIDock,
            startFocusAndDock = ::startFocusAndDock,
            dock = { withoutFocus ->
                if (withoutFocus) dockFocus.undoFocus()
                dockAfterAsking()
            }
        )
    }

    fun dockNowTapped() = dockNowFlow.tap(focusSettings.whenIDock.value, focusSettings.lastFocusMinutes.value)
    fun dockSheetStartFocus(minutes: Int, dontAskAgain: Boolean) = dockNowFlow.startFocus(minutes, dontAskAgain)
    fun dockSheetJustDock(dontAskAgain: Boolean) = dockNowFlow.justDock(dontAskAgain)

    private fun startFocusAndDock(minutes: Int) {
        focusSettings.setLastFocusMinutes(minutes)
        if (!focusSession.hasAccess()) {
            pendingFocusMinutes = minutes
            afterPrompts = {
                startPendingFocus()
                dockAfterAsking()
            }
            enqueue(SetupPermission.DND_ACCESS)
            return
        }
        viewModelScope.launch {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { focusSession.start(minutes) }
            dockAfterAsking()
        }
    }

    private fun startPendingFocus() {
        val minutes = pendingFocusMinutes ?: return
        if (promptQueue.value.isNotEmpty()) return // the card is still up: not back from settings yet
        pendingFocusMinutes = null
        if (focusSession.hasAccess() && (focusSession.endsAt.value ?: 0L) <= System.currentTimeMillis()) focusSession.start(minutes)
    }

    /** A focus session started from the dashboard (0.4.2): when it ends, or null. */
    val focusSessionEndsAt: StateFlow<Long?> = focusSession.endsAt

    /**
     * The Focus sheet's Start: turns Do Not Disturb on for [minutes], under the aura ("Turning on Focus…", then "Focus on · 50 min"). Without
     * Do Not Disturb access the existing permission card shows instead. If Do Not Disturb does not come on, the glow fades with no bloom.
     */
    fun startFocusSession(minutes: Int) {
        if ((focusSession.endsAt.value ?: 0L) > System.currentTimeMillis()) return // one session, never two
        focusSettings.setLastFocusMinutes(minutes)
        if (!focusSession.hasAccess()) {
            pendingFocusMinutes = minutes // starts on the way back from Android's settings
            enqueue(SetupPermission.DND_ACCESS)
            return
        }
        com.auradock.ui.aura.AuraWaits.app.runNow(
            scope = viewModelScope,
            status = context.getString(com.auradock.R.string.onb_turning_on_focus),
            swirlMaxMs = com.auradock.ui.theme.AuraDockMotion.AuraSwirlMaxFocus.toLong(),
            resultOf = { on: Boolean -> if (on) com.auradock.focus.focusOnLine(minutes) else null },
            block = { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { focusSession.start(minutes) } }
        )
    }

    /** Ends the running focus session now. */
    fun endFocusSession() = focusSession.end()

    /** The Timer sheet's preset: starts the timer and opens the dock on it ("Dock now"). */
    fun startTimerAndDock(minutes: Int, timers: com.auradock.dock.live.TimerEntry = com.auradock.dock.live.LiveActivities.timerEntry) {
        // The first timer asks to notify and to ring on the minute, before it is set.
        afterAsking(PermissionPrompts.forTimedTask(grantedPermissions(), askedPermissions())) {
            com.auradock.ui.screens.dashboard.startTimerAndDock(timers, minutes, ::dockNow)
        }
    }

    /** The Timer row while a timer is on: opens the dock on it. */
    fun showTimerAndDock(timers: com.auradock.dock.live.TimerEntry = com.auradock.dock.live.LiveActivities.timerEntry) {
        com.auradock.ui.screens.dashboard.showTimerAndDock(timers, ::dockNow)
    }

    fun dismissDock() = dockMode.update { it.dismiss() }

    private val _hasCalendarPermission = MutableStateFlow(calendarRepository.hasCalendarPermission())
    val hasCalendarPermission: StateFlow<Boolean> = _hasCalendarPermission.asStateFlow()
    private val _calendarPermissionState = MutableStateFlow(
        if (_hasCalendarPermission.value) CalendarPermissionUiState.GRANTED else CalendarPermissionUiState.DENIED
    )
    val calendarPermissionState: StateFlow<CalendarPermissionUiState> = _calendarPermissionState.asStateFlow()
    private val _hasNotificationAccess = MutableStateFlow(false)
    val hasNotificationAccess: StateFlow<Boolean> = _hasNotificationAccess.asStateFlow()
    private val _permissionActions = MutableSharedFlow<PermissionAction>(extraBufferCapacity = 1)
    val permissionActions: SharedFlow<PermissionAction> = _permissionActions
    /** Null until the first load finishes, so the screen never claims "no events" before it knows. */
    val todayEvents: StateFlow<List<CalendarEvent>?> = calendarRepository.observeTodayEvents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setTemplate(template: DockTemplate) {
        // The gallery choice belongs to the charger the phone is on now, which is the one the dock will open on.
        templateRepository.setChargerType(com.auradock.dock.currentChargerType(context))
        templateRepository.select(template)
        events.log(AnalyticsEvents.TEMPLATE_CHANGED, com.auradock.analytics.templateChangeDetail(template, com.auradock.analytics.TemplateChangeSource.GALLERY))
    }

    private val _interestMessage = MutableStateFlow<ComingSoonTemplate?>(null)
    /** The card that was tapped, for a few seconds after the tap (null otherwise): the gallery shows its thank-you line on that card only. */
    val interestMessage: StateFlow<ComingSoonTemplate?> = _interestMessage.asStateFlow()
    private var interestJob: kotlinx.coroutines.Job? = null

    /** A tap on a Coming soon card (or its pill): one `template_interest` event per tap, and the thank-you line for three seconds. */
    fun templateInterest(card: ComingSoonTemplate) {
        events.log(AnalyticsEvents.TEMPLATE_INTEREST, card.code)
        _interestMessage.value = card
        interestJob?.cancel()
        interestJob = viewModelScope.launch {
            kotlinx.coroutines.delay(AuraDockMotion.InterestMessage.toLong())
            _interestMessage.value = null
        }
    }

    /** The gallery was left: the thank-you line goes with it. */
    fun clearInterestMessage() {
        interestJob?.cancel()
        _interestMessage.value = null
    }

    /** "Red night mode" (Focus settings): Auto, Always or Off; saved on the phone. */
    val nightMode: StateFlow<com.auradock.dock.night.NightMode> = night.mode
    fun setNightMode(mode: com.auradock.dock.night.NightMode) = night.setMode(mode)

    /** "Share crash reports" (Setup): on by default; turning it off stops all Sentry sending at once. */
    private val _shareCrashReports = MutableStateFlow(com.auradock.monitoring.Monitoring.isSharing(context))
    val shareCrashReports: StateFlow<Boolean> = _shareCrashReports.asStateFlow()
    fun setShareCrashReports(share: Boolean) {
        _shareCrashReports.value = share
        com.auradock.monitoring.Monitoring.setSharing(context.applicationContext as android.app.Application, share)
    }

    /** "Share usage analytics" (Setup): on by default; turning it off calls PostHog.optOut() at once. */
    private val _shareAnalytics = MutableStateFlow(com.auradock.analytics.Analytics.isSharing(context))
    val shareAnalytics: StateFlow<Boolean> = _shareAnalytics.asStateFlow()
    fun setShareAnalytics(share: Boolean) {
        _shareAnalytics.value = share
        com.auradock.analytics.Analytics.setSharing(context, share)
    }

    /** Debug builds only (the debug page's button): sends a test crash and a non-fatal report to the Sentry dev environment. */
    fun sendTestEvents() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) { com.auradock.monitoring.Monitoring.sendTestEvents(context.applicationContext as android.app.Application) }
    }

    /** The version shown at the bottom of Setup, e.g. "0.2.2 (8)". */
    val versionLabel: String = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        @Suppress("DEPRECATION") "${info.versionName} (${info.versionCode})"
    }.getOrDefault("")

    /** The numbers for the hidden debug page, worked out from the local event log. */
    suspend fun debugSummary(): com.auradock.analytics.ActivationSummary {
        val installedAt = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime }.getOrDefault(0L)
        return com.auradock.analytics.activationSummary(events.events(), installedAt, System.currentTimeMillis())
    }

    fun refreshCalendarPermission() {
        val granted = calendarRepository.hasCalendarPermission()
        _hasCalendarPermission.value = granted
        _calendarPermissionState.value = if (granted) {
            CalendarPermissionUiState.GRANTED
        } else {
            CalendarPermissionUiState.DENIED
        }
    }

    fun onCalendarPermissionResult(granted: Boolean, permanentlyDenied: Boolean) {
        _hasCalendarPermission.value = granted
        _calendarPermissionState.value = when {
            granted -> CalendarPermissionUiState.GRANTED
            permanentlyDenied -> CalendarPermissionUiState.PERMANENTLY_DENIED
            else -> CalendarPermissionUiState.DENIED
        }
    }

    fun updateNotificationAccess(granted: Boolean) {
        _hasNotificationAccess.value = granted
    }

    fun requestCalendarPermission() {
        when (_calendarPermissionState.value) {
            CalendarPermissionUiState.GRANTED -> Unit
            CalendarPermissionUiState.DENIED -> _permissionActions.tryEmit(PermissionAction.RequestCalendarPermission)
            CalendarPermissionUiState.PERMANENTLY_DENIED -> _permissionActions.tryEmit(PermissionAction.OpenAppSettings)
        }
    }

    fun openNotificationSettings() {
        _permissionActions.tryEmit(PermissionAction.OpenNotificationSettings)
    }
}
