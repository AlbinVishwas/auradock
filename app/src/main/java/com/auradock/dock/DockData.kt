package com.auradock.dock

import kotlinx.coroutines.flow.flow
import com.auradock.ui.theme.BoldPalette
import android.content.Context
import com.auradock.data.CalendarEvent
import com.auradock.data.CalendarRepository
import com.auradock.data.NotificationItem
import com.auradock.data.NotificationRepository
import com.auradock.data.latestPerApp
import com.auradock.focus.FocusSettings
import com.auradock.intention.IntentionRepository
import com.auradock.intention.IntentionToday
import com.auradock.permissions.isNotificationAccessEnabled
import com.auradock.tasks.TaskEntity
import com.auradock.tasks.TaskRepository
import com.auradock.sessions.LiveSession
import com.auradock.sessions.SessionTracker
import com.auradock.time.MinuteClock
import com.auradock.weather.Weather
import com.auradock.weather.WeatherRepository
import com.auradock.ui.viewmodel.CalendarPermissionUiState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Everything the dock screen shows, as plain singletons.
 *
 * The screensaver ([DockDreamService]) cannot use [com.auradock.ui.viewmodel.StandbyViewModel]:
 * ViewModels are tied to an Activity and a screensaver has none. Anything injected from here lives for
 * the whole app process, so both the Activity and the screensaver can read the same data.
 */
@Singleton
class DockData @Inject constructor(
    @ApplicationContext private val context: Context,
    private val calendarRepository: CalendarRepository,
    private val notificationRepository: NotificationRepository,
    focusSettings: FocusSettings,
    private val minuteClock: MinuteClock,
    private val templateRepository: TemplateRepository,
    private val weatherRepository: WeatherRepository,
    taskRepository: TaskRepository,
    sessionTracker: SessionTracker,
    dockFocus: com.auradock.focus.DockFocusController,
    private val intentions: IntentionRepository,
    private val splitRepository: com.auradock.dock.split.SplitRepository,
    private val nowPlayingRepository: com.auradock.dock.split.NowPlayingRepository,
    private val tasks: TaskRepository,
    private val events: com.auradock.analytics.EventLog,
    private val night: com.auradock.dock.night.NightRepository,
    /** The photo albums (Build 3): the Photos page and the Photo widget read them; the app's album screen edits them. */
    val photos: com.auradock.dock.photos.PhotoLibrary,
    /** Other apps' widgets, and the app a tapped widget opens (Build 5). */
    val appWidgets: com.auradock.dock.split.AppWidgetController,
    private val appLauncher: com.auradock.dock.split.AppLauncher
) {
    /** True while focus (Do Not Disturb) is on: only then does the dock show a focus timer. */
    val focusOn: StateFlow<Boolean> = dockFocus.focusOn

    /** The docked session going on now (it starts with every docking; what the dock draws of it goes through [dockSessionShown]). */
    val session: StateFlow<LiveSession?> = sessionTracker.live

    /** Today's morning intention (null until it has been read). */
    val intention: Flow<IntentionToday> = intentions.today
    fun intentionOffered() { intentions.markOffered() }
    fun saveIntention(text: String) { intentions.save(text) }
    fun skipIntention() { intentions.skip() }
    fun setIntentionDone(done: Boolean) { intentions.setDone(done) }

    val selectedTemplate: StateFlow<DockTemplate> = templateRepository.selected

    /** Where the dock is (the page, and the face on the Clocks page). The dock opens here. */
    val nav: StateFlow<com.auradock.dock.nav.DockNavState> = templateRepository.nav

    /**
     * The dock just opened: remember its page and face for the charger the phone is on (wired, wireless; not charging counts as wired).
     * Called before the dock draws, so it opens on that charger's place.
     */
    fun dockOpened(): ChargerType = currentChargerType(context).also(templateRepository::setChargerType)

    /** True while the dock is drawn in red night mode. The Photos page (Build 3) reads this to hide itself and show Clocks instead. */
    val nightRed: StateFlow<Boolean> = night.nightRed

    /** The light now, and whether the room is dark by the red mode's on-threshold (no hold): for the aura's gate. */
    val lux: StateFlow<Float?> = night.lux
    fun roomDarkNow(): Boolean = night.darkNow()

    /** A dock is on screen: the light sensor is listened to until the returned function is called. */
    fun nightDockShown(): () -> Unit = night.dockShown()

    /** A page swipe on the dock: saved, and logged as `template_changed` from `dock_swipe` (Split, or the face swiped back to). */
    fun setDockPage(page: com.auradock.dock.nav.DockPage) {
        templateRepository.setPage(page)
        logTemplateChange(templateRepository.selected.value, com.auradock.analytics.TemplateChangeSource.DOCK_SWIPE)
    }

    /** A face swipe on the dock's Clocks page. */
    fun setDockFace(face: DockTemplate) {
        templateRepository.setFace(face)
        logTemplateChange(face, com.auradock.analytics.TemplateChangeSource.DOCK_SWIPE)
    }

    /** A colour dot in edit mode, for the face being edited: the same saved choice as the dots under that face's card in Templates. */
    fun setAccent(template: DockTemplate, accent: BoldPalette) = templateRepository.selectAccent(template, accent)

    /** When the next alarm on the phone rings, or null (read from the system; see [NextAlarm]). */
    fun nextAlarm(): Long? = readNextAlarm(context)

    private fun logTemplateChange(template: DockTemplate, source: com.auradock.analytics.TemplateChangeSource) =
        events.log(com.auradock.analytics.AnalyticsEvents.TEMPLATE_CHANGED, com.auradock.analytics.templateChangeDetail(template, source))

    /** The Split dock's two stacks, and the days of this month with events (read every 15 minutes). */
    val splitStacks = splitRepository.stacks
    val monthEventDays: Flow<Set<Int>> = flow {
        while (true) {
            emit(calendarRepository.fetchMonthEventDays())
            kotlinx.coroutines.delay(15 * 60_000L)
        }
    }
    /** What is playing now (null: nothing), and the controls. Listening starts when the dock appears and notification access is on. */
    val nowPlaying = nowPlayingRepository.state
    fun startNowPlaying() = nowPlayingRepository.start()
    val mediaControls = com.auradock.dock.split.MediaControls(nowPlayingRepository::playPause, nowPlayingRepository::next, nowPlayingRepository::previous)

    private val ticker = TaskTicker(CoroutineScope(SupervisorJob() + Dispatchers.IO), tasks)

    /** Ticks a task off (or back on) from the dock. The write runs in this singleton's own scope, so it finishes even if the dock or the dream goes away straight after. */
    fun setTaskDone(id: Long, done: Boolean) = ticker.setDone(id, done)

    fun setSplitStack(side: com.auradock.dock.split.SplitSide, stack: List<com.auradock.dock.split.WidgetKind>) = splitRepository.setStack(side, stack)

    /** "Done" in Split's edit panel: the stack's widgets, its app widget and Smart Rotate (see SplitRepository.save). */
    fun saveSplitStack(side: com.auradock.dock.split.SplitSide, edit: com.auradock.dock.split.StackEdit) = splitRepository.save(side, edit)

    /** Smart Rotate's pauses: a manual swipe on a stack holds rotation back for 30 minutes. */
    val smartPause: StateFlow<Map<com.auradock.dock.split.SplitSide, Long>> = splitRepository.smartPause
    fun pauseSmartRotate(side: com.auradock.dock.split.SplitSide, atMillis: Long) = splitRepository.pauseSmartRotate(side, atMillis)

    /** The app dock opened with no edit going on: app widget ids that no stack uses are given back. */
    fun pruneAppWidgets() = splitRepository.pruneAppWidgets()

    /** Launch confirm: the app a tapped widget opens, and starting it. The open only starts the app; the dock's owner then leaves the dock. */
    val launchActions = com.auradock.dock.split.LaunchActions(resolve = appLauncher::resolve, open = { appLauncher.open(it) })

    /** Home for the World dock, and the extra cities picked. */
    val worldHome = weatherRepository.place
    val worldCities = templateRepository.worldCities

    /** Each face's accent. */
    val accents: StateFlow<FaceAccents> = templateRepository.accents

    /** The latest weather (may be old: use usableAt before showing it). */
    val weather: StateFlow<Weather?> = weatherRepository.weather

    /** Call when the dock or app becomes visible: refreshes only if the cache is 30+ minutes old. */
    fun refreshWeather() = weatherRepository.refreshIfStale()

    /** Ticks at the start of every minute (see [MinuteClock]). */
    val timeMillis: Flow<Long> get() = minuteClock.minutes
    fun currentTimeMillis(): Long = minuteClock.currentMillis()

    val todayTasks: Flow<List<TaskEntity>> = taskRepository.todayTasks

    val todayEvents: Flow<List<CalendarEvent>> get() = calendarRepository.observeTodayEvents()
    val notifications: StateFlow<List<NotificationItem>> = notificationRepository.items

    /** What the dock strip shows: the latest notification from each picked app. */
    val stripNotifications: Flow<List<NotificationItem>> =
        combine(notificationRepository.items, focusSettings.pickedApps, ::latestPerApp)
    val showMessageText: StateFlow<Boolean> = focusSettings.showMessageText

    /** The setting that opens Now playing full screen when music starts while docked (off by default). */
    val nowPlayingAutoOpen: StateFlow<Boolean> = focusSettings.nowPlayingAutoOpen

    /** Only GRANTED/DENIED here: asking again (and "permanently denied") needs an Activity. */
    fun calendarPermissionState(): CalendarPermissionUiState =
        if (calendarRepository.hasCalendarPermission()) CalendarPermissionUiState.GRANTED
        else CalendarPermissionUiState.DENIED

    fun hasNotificationAccess(): Boolean = isNotificationAccessEnabled(context)

    // ── Build 6: arrivals and calls ─────────────────────────────────────────────────────────────────────────────────────

    /** A new notification that pops up on the dock (none replayed: a dock that opens later shows no old one). */
    val arrivals: kotlinx.coroutines.flow.SharedFlow<com.auradock.data.NotificationArrival> = notificationRepository.arrivals

    /** The call ringing now, or null. */
    val incomingCall: StateFlow<com.auradock.data.IncomingCall?> = notificationRepository.incomingCall

    /** The details view for a notification in the strip, or null when it has gone. */
    fun notificationDetails(key: String): com.auradock.data.NotificationArrival? = notificationRepository.details(key)

    /** Other apps' icons for the strip and the arrival's badge, in memory only. */
    val appIcons: com.auradock.dock.notify.AppIcons by lazy { com.auradock.dock.notify.PackageAppIcons(context.packageManager) }

    /** "Open" in the details view: the notification's own intent (or the app, when it has none). False: nothing opened, the dock stays. */
    fun openNotification(arrival: com.auradock.data.NotificationArrival): Boolean =
        sendPendingIntent(arrival.contentIntent) ||
            appLauncher.open(com.auradock.dock.split.LaunchTarget(arrival.packageName))

    /** The in-app dock was opened by "Dock when idle" (0.5.0), so it shows the battery level while the charger is out. Cleared when the dock closes. */
    private val _idleDocked = kotlinx.coroutines.flow.MutableStateFlow(false)
    val idleDocked: StateFlow<Boolean> = _idleDocked
    fun setIdleDocked(on: Boolean) { _idleDocked.value = on }

    /** True once a call button needed the call stack and `ANSWER_PHONE_CALLS` was missing: the call screen then asks, once, with its reason. */
    private val _callPermissionNeeded = kotlinx.coroutines.flow.MutableStateFlow(false)
    val callPermissionNeeded: kotlinx.coroutines.flow.StateFlow<Boolean> = _callPermissionNeeded

    private val callScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main.immediate)

    /** The call screen's buttons: the phone app's own intents first, then the call stack (see [com.auradock.dock.notify.CallActionRunner]). */
    val callRunner: com.auradock.dock.notify.CallActionRunner by lazy {
        com.auradock.dock.notify.CallActionRunner(
            scope = callScope,
            send = { if (com.auradock.BuildConfig.DEBUG && com.auradock.dock.notify.CallDebug.skipIntents) false else sendPendingIntent(it) },
            telecom = com.auradock.dock.notify.SystemTelecomCalls(context),
            audio = com.auradock.dock.notify.SystemCallAudio(context),
            ringingKey = { incomingCall.value?.takeIf { !it.ongoing }?.key },
            // Only where an activity can show Android's prompt (the dock in the app), never in the screensaver.
            onPermissionNeeded = { if (callPermissionRequests.subscriptionCount.value > 0) _callPermissionNeeded.value = true }
        )
    }

    fun answerCall(call: com.auradock.data.IncomingCall) {
        callRunner.answer(call)
        events.log(com.auradock.analytics.AnalyticsEvents.CALL_ANSWERED)
    }

    fun declineCall(call: com.auradock.data.IncomingCall) {
        callRunner.decline(call)
        events.log(com.auradock.analytics.AnalyticsEvents.CALL_DECLINED)
    }

    fun hangUpCall(call: com.auradock.data.IncomingCall) = callRunner.hangUp(call)
    fun muteCall() = callRunner.toggleMute()
    fun speakerCall() = callRunner.toggleSpeaker()
    fun keypadCall(call: com.auradock.data.IncomingCall) = callRunner.keypad(call)
    fun refreshCallControls() = callRunner.refresh()
    fun callPermissionAnswered() { _callPermissionNeeded.value = false }

    /** MainActivity listens and shows Android's own prompt; the screensaver has no activity, so there the note is not shown. */
    val callPermissionRequests = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    fun requestCallPermission() { callPermissionRequests.tryEmit(Unit) }

    fun callShown() = events.log(com.auradock.analytics.AnalyticsEvents.CALL_SHOWN)
    fun arrivalShown() = events.log(com.auradock.analytics.AnalyticsEvents.NOTIFICATION_ARRIVAL_SHOWN)
    fun notificationDetailsOpened() = events.log(com.auradock.analytics.AnalyticsEvents.NOTIFICATION_DETAILS_OPENED)

    /**
     * Sends another app's PendingIntent from the dock (which is on screen, so it may start that app's activity). Android 14+ wants the sender to
     * say so explicitly.
     */
    private fun sendPendingIntent(intent: android.app.PendingIntent?): Boolean {
        if (intent == null) return false
        return runCatching {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                @Suppress("DEPRECATION")
                val options = android.app.ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                    .toBundle()
                intent.send(context, 0, null, null, null, null, options)
            } else {
                intent.send()
            }
        }.isSuccess
    }
}
