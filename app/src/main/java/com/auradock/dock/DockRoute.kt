package com.auradock.dock

import com.auradock.ui.theme.AuraDockMotion
import android.util.Log
import android.view.Window
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import com.auradock.dock.world.WorldUiState
import androidx.compose.runtime.collectAsState
import com.auradock.ui.components.BurnInProtection
import com.auradock.dock.lines.DockLineActions
import com.auradock.dock.lines.DockLines
import com.auradock.data.meetingCountdown
import com.auradock.intention.intentionLine
import com.auradock.intention.RESUME_SHOWN_MS
import com.auradock.intention.needsOffer
import com.auradock.intention.resumeTitle
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import com.auradock.weather.usableAt
import com.auradock.dock.menu.DockMenuController
import com.auradock.dock.menu.DockEditFrame
import com.auradock.dock.nav.DockPager
import com.auradock.dock.night.nightRedMode
import com.auradock.ui.components.rememberTick
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first


/** Screen brightness (0..1) while the dock is red: the lowest the window can ask for (the system holds it at its own minimum). */
private const val NIGHT_BRIGHTNESS = 0.01f

/**
 * The live dock: reads the saved template and the minute clock from [DockData], draws [DockContent], keeps it
 * drifting slowly ([BurnInProtection], so no pixel stays lit in the same place on an OLED), and dims the
 * screen.
 *
 * Used by BOTH the screensaver and the in-app dock, passing their own [window]. Because there is one
 * composable, they look identical by construction.
 */
@Composable
fun DockScreen(
    dockData: DockData,
    window: Window?,
    modifier: Modifier = Modifier,
    interactive: Boolean = false,
    /** The dock menu behind a long press (null: no menu, no hint). The owner draws the sheet itself, outside the burn-in drift. */
    menu: DockMenuController? = null,
    /** Opens the system photo picker for the empty Photos page (only the in-app dock can launch it); null: the empty page is just a line of text. */
    onChoosePhotos: (() -> Unit)? = null,
    /**
     * The app dock passes the flow that adds other apps' widgets (bind prompt, widget settings: both need an Activity). Null in the screensaver:
     * its widgets are not run there (a quiet placeholder shows) and adding is not offered.
     */
    appWidgetAdder: com.auradock.dock.split.AppWidgetAdder? = null,
    /** A tapped widget's "Open" opened an app: the owner leaves the dock as Exit dock does (closes the in-app dock, or finishes the screensaver). */
    onExitDock: () -> Unit = {}
) {
    // The dock remembers its place per charger: pick the wired or wireless memory before anything below reads it.
    remember(dockData) { dockData.dockOpened() }
    val template by dockData.selectedTemplate.collectAsState()
    val nightRed by dockData.nightRed.collectAsState()
    val accents by dockData.accents.collectAsState()
    val worldHome by dockData.worldHome.collectAsState()
    val worldCities by dockData.worldCities.collectAsState()
    val splitStacks by dockData.splitStacks.collectAsState()
    val monthEventDays by dockData.monthEventDays.collectAsState(initial = emptySet())
    val nowPlaying by dockData.nowPlaying.collectAsState()
    val smartPause by dockData.smartPause.collectAsState()
    val time by dockData.timeMillis.collectAsState(initial = dockData.currentTimeMillis())
    val weather by dockData.weather.collectAsState()
    // The next alarm (Digital's column, Float on Bold): read while the dock shows, each minute and when the system says it changed.
    val nextAlarm = rememberNextAlarm(time, dockData::nextAlarm)
    val events by dockData.todayEvents.collectAsState(initial = emptyList())
    val tasks by dockData.todayTasks.collectAsState(initial = emptyList())
    val notifications by dockData.stripNotifications.collectAsState(initial = emptyList())
    val showText by dockData.showMessageText.collectAsState()
    val session by dockData.session.collectAsState()
    val focusOn by dockData.focusOn.collectAsState()
    val intention by dockData.intention.collectAsState(initial = null)
    val intentionEntry = intention?.entry
    val rituals = com.auradock.Features.FEATURE_RITUALS
    val intentionNow = if (rituals) intentionLine(intentionEntry) else null

    // The first dock of the day asks its question (only where touches work). Once asked it is not asked again today.
    var prompt by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(interactive, intention) {
        val today = intention ?: return@LaunchedEffect
        if (rituals && interactive && prompt == null && needsOffer(today.entry)) {
            prompt = today.entry?.text.orEmpty()
            dockData.intentionOffered()
        }
    }

    // The dock just appeared: refresh the weather if it is 30+ minutes old (does nothing otherwise).
    LaunchedEffect(Unit) { dockData.refreshWeather(); dockData.startNowPlaying() }

    // Other apps' widgets: the host asks them for updates only while this dock shows one it can run. A dock that opens with no edit going on
    // gives back the host ids no stack uses (an add that was cut off).
    val hasAppWidget = splitStacks.appIds.isNotEmpty()
    DisposableEffect(appWidgetAdder != null, hasAppWidget) {
        if (appWidgetAdder != null && hasAppWidget) dockData.appWidgets.startListening()
        onDispose { if (appWidgetAdder != null && hasAppWidget) dockData.appWidgets.stopListening() }
    }

    // The dock is on screen: ends its start trace and starts the one that covers the time it is up (its slow and frozen frames).
    DisposableEffect(Unit) {
        com.auradock.monitoring.Monitoring.dockShown()
        onDispose { com.auradock.monitoring.Monitoring.dockHidden() }
    }

    // "Resume: <task>" for the first 30 seconds of a dock (not on the dock that asks the morning question). It follows the
    // session's start, so a screensaver handing over to the app does not start another half minute.
    val sessionStart = session?.startedAt
    var askedThisDock by remember { mutableStateOf(false) }
    LaunchedEffect(prompt) { if (prompt != null) askedThisDock = true }
    val resumeActive by produceState(false, sessionStart) {
        val left = if (sessionStart == null) 0L else sessionStart + RESUME_SHOWN_MS - System.currentTimeMillis()
        value = left > 0
        if (left > 0) { delay(left); value = false }
    }
    val resume = if (rituals && resumeActive && !askedThisDock) resumeTitle(intentionNow, tasks, time) else null

    DockBrightness(window, template, nightRed)

    // Red night mode listens to the light sensor only while a dock is showing.
    DisposableEffect(dockData) {
        val release = dockData.nightDockShown()
        onDispose { release() }
    }

    // The aura on entering the dock (0.4.2): the glow rises from the bottom edge, swirls, blooms and fades as the clock fades in, about 1.5 s.
    // Decided once, on entry: not within five minutes of leaving the dock, never in red night mode or with animations removed, and not in
    // a dark room either (red night mode needs ten seconds of dark to switch on, so on entry the room's light is read first, waiting up to
    // 300 ms for the sensor). It sits outside the burn-in drift and the red layer. The dock is composed at once; only its fade-in follows the
    // glow's last phase, and it shows straight away if the aura is skipped.
    val reducedMotion = com.auradock.ui.aura.rememberAnimationsRemoved()
    val entryRun = remember {
        val now = System.currentTimeMillis()
        val plays = com.auradock.ui.aura.AuraGate.allowed(reducedMotion, dockData.nightRed.value) &&
            com.auradock.ui.aura.AuraGate.dockEntryPlays(com.auradock.ui.aura.AuraDockEntry.lastLeftAtMs, now)
        if (com.auradock.BuildConfig.DEBUG) android.util.Log.d("Aura", "dock entry plays=$plays reduced=$reducedMotion nightRed=${dockData.nightRed.value}")
        com.auradock.ui.aura.AuraDockEntry.entered(now)
        if (plays) com.auradock.ui.aura.AuraRun(com.auradock.ui.aura.AuraKind.DOCK_ENTRY) else null
    }
    DisposableEffect(Unit) { onDispose { com.auradock.ui.aura.AuraDockEntry.left(System.currentTimeMillis()) } }
    var entryPlaying by remember { mutableStateOf(entryRun != null) }
    var entryArmed by remember { mutableStateOf(false) }
    LaunchedEffect(entryRun) {
        if (entryRun == null) return@LaunchedEffect
        kotlinx.coroutines.withTimeoutOrNull(com.auradock.ui.aura.AuraGate.LIGHT_WAIT_MS) { dockData.lux.filterNotNull().first() }
        if (dockData.roomDarkNow()) entryPlaying = false else entryArmed = true
    }
    val entryAlpha: () -> Float = {
        if (entryRun == null || !entryPlaying) 1f
        else if (!entryArmed) 0f
        else {
            val f = entryRun.frame()
            when (f.phase) {
                com.auradock.ui.aura.AuraPhase.EXIT -> AuraDockMotion.EasingStandBy.transform(f.progress)
                com.auradock.ui.aura.AuraPhase.DONE -> 1f
                else -> 0f
            }
        }
    }

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    // The dock menu: a long press opens it (with a light tick); the one-time hint waits for the morning question and the strip to clear.
    val tick = rememberTick()
    val touch = remember(menu, tick) {
        menu?.let { m -> DockTouch(onLongPress = { pos, width -> tick(); m.onLongPress(pos.x, width, dockData.selectedTemplate.value) }) }
    }
    val photosTouch = remember(menu, tick) {
        menu?.let { m -> DockTouch(onLongPress = { pos, width -> tick(); m.onLongPress(pos.x, width, dockData.selectedTemplate.value, photos = true) }) }
    }
    val hint by (menu?.hint ?: remember { MutableStateFlow(false) }).collectAsState()
    val focusOffNotice by (menu?.focusOffNotice ?: remember { MutableStateFlow(false) }).collectAsState()
    val splitEditing by (menu?.splitEditing ?: remember { MutableStateFlow(null) }).collectAsState()
    LaunchedEffect(appWidgetAdder != null) { if (appWidgetAdder != null && splitEditing == null) dockData.pruneAppWidgets() }
    val exitDock = rememberUpdatedState(onExitDock)
    val splitActions = remember(dockData, appWidgetAdder) {
        com.auradock.dock.split.SplitActions(
            onStackEdit = dockData::saveSplitStack,
            onSmartPause = dockData::pauseSmartRotate,
            launch = com.auradock.dock.split.LaunchActions(
                resolve = dockData.launchActions.resolve,
                open = { target -> dockData.launchActions.open(target); exitDock.value() }
            ),
            appWidgets = com.auradock.dock.split.AppWidgetActions(
                controller = dockData.appWidgets, live = appWidgetAdder != null, adder = appWidgetAdder, release = dockData.appWidgets::release
            )
        )
    }
    // Edit mode's state is read only by the frame and by the pager's gesture check, never here, so opening it does not recompose the dock.
    val menuState = (menu?.menu ?: remember { MutableStateFlow(com.auradock.dock.menu.DockMenuState()) }).collectAsState()
    val promptState = rememberUpdatedState(prompt)
    val splitEditingState = rememberUpdatedState(splitEditing)
    val nav by dockData.nav.collectAsState()
    // Photos (Build 3): the albums, and the pages on offer (Photos steps aside in red night mode, and Clocks shows in its place).
    val library by dockData.photos.state.collectAsState()
    val showPlaces by dockData.photos.showPlaces.collectAsState()
    val pages = remember(nightRed) { com.auradock.dock.nav.pagesOnOffer(nightRed) }
    val use24Hour = android.text.format.DateFormat.is24HourFormat(androidx.compose.ui.platform.LocalContext.current)
    val photoFiles = remember(library) { dockData.photos.selectedFiles() }
    // The faces on offer are read once per dock: the World flag does not change under a dock that is showing.
    val faces = remember { com.auradock.dock.nav.clockFaces() }
    val stripShowing = notifications.isNotEmpty()
    // Build 6: the arrival pop-up and its details view. A tap on the strip opens the newest one's details (only when message text is allowed).
    val arrivals = remember { com.auradock.dock.notify.ArrivalController() }
    val latestNotifications = rememberUpdatedState(notifications)
    val onStripTap = remember(dockData, arrivals) {
        {
            latestNotifications.value.maxByOrNull { it.postedAt }?.let { dockData.notificationDetails(it.key) }?.let {
                arrivals.openDetails(it)
                dockData.notificationDetailsOpened()
            }
            Unit
        }
    }
    LaunchedEffect(menu, visible, prompt, stripShowing) {
        menu?.onDockConditions(showing = visible, promptShowing = prompt != null, stripShowing = stripShowing)
    }

    // A tap on the dock that no control took shows the small control group (Exit dock, Timer) for a few seconds. Controls under the finger (task
    // circles, play, the strip) and the swipes of the pager take the touch first, so they never also show it; a long press opens edit mode instead.
    Box(Modifier.fillMaxSize().then(if (menu == null) Modifier else Modifier.pointerInput(menu) {
        // Not over a call: the call screen owns the touches while the phone rings or a call is on.
        detectTapGestures(onTap = { if (promptState.value == null && dockData.incomingCall.value == null) menu.onDockTapped() })
    })) {
    AnimatedVisibility(visible = visible, enter = fadeIn(animationSpec = AuraDockMotion.tween(AuraDockMotion.DockFade))) {
        BurnInProtection(modifier = modifier.graphicsLayer { alpha = entryAlpha() }.nightRedMode(nightRed)) { drift ->
            // StandBy navigation (Widgets ⟷ Clocks, faces up and down) inside edit mode's frame; both inside the burn-in drift.
            // The live activities (timer, focus, Now playing) draw above the pager, inside the same drift.
            Box(drift.fillMaxSize()) {
            androidx.compose.runtime.CompositionLocalProvider(com.auradock.dock.notify.LocalAppIcons provides dockData.appIcons) {
            DockEditFrame(open = { menuState.value.open }, modifier = Modifier.fillMaxSize()) {
            androidx.compose.runtime.CompositionLocalProvider(com.auradock.dock.photos.LocalPhotoFiles provides photoFiles) {
            DockPager(
                nav = nav,
                faces = faces,
                enabled = { !menuState.value.open && splitEditingState.value == null && promptState.value == null },
                onPage = dockData::setDockPage,
                onFace = dockData::setDockFace,
                pages = pages,
                albumCount = library.albums.size,
                albumIndex = library.selectedIndex,
                onAlbum = dockData.photos::select,
                photos = { index ->
                    val album = library.albums.getOrNull(index)
                    com.auradock.dock.photos.PhotosPage(
                        album = album,
                        fileOf = { entry -> dockData.photos.fileOf(album?.id.orEmpty(), entry) },
                        timeMillis = time,
                        use24Hour = use24Hour,
                        showPlaces = showPlaces,
                        onChoose = onChoosePhotos,
                        // Press and hold opens edit mode here too, as on every face.
                        modifier = Modifier.fillMaxSize().dockTouch(photosTouch)
                    )
                }
            ) { shown ->
            DockContent(
                template = shown,
                state = DockUiState(timeMillis = time, weather = weather.usableAt(time), events = events, tasks = tasks,
                    notifications = notifications, showMessageText = showText,
                    session = dockSessionShown(session, focusOn),
                    lines = DockLines(resume = resume, meeting = meetingCountdown(events, time), intention = intentionNow),
                    intentionPrompt = prompt, accents = accents, nextAlarmMillis = nextAlarm, world = WorldUiState(worldHome, worldCities), split = SplitUiState(splitStacks, monthEventDays, nowPlaying, editing = splitEditing, smartPausedAt = smartPause), hint = hint,
                    focusOffNotice = focusOffNotice),
                actions = DockActions(
                    touch = touch,
                    onStackChange = dockData::setSplitStack,
                    media = dockData.mediaControls,
                    onTaskToggle = dockData::setTaskDone,
                    onSplitEdit = { menu?.setSplitEditing(it) },
                    lines = DockLineActions(onToggleIntention = dockData::setIntentionDone),
                    onSaveIntention = { prompt = null; dockData.saveIntention(it) },
                    onSkipIntention = { prompt = null; dockData.skipIntention() },
                    split = splitActions,
                    onStripTap = onStripTap
                ),
                modifier = Modifier.fillMaxSize()
            )
            }
            }
            }
            com.auradock.dock.live.LiveActivityLayer(dockData)
            // Build 6: the arrival, then the call screen above everything. Inside the drift, so they drift and turn red at night too.
            // "Dock when idle" (0.5.0): the battery level while the dock runs off the battery, in the corner.
            IdleBatteryLabel(dockData)
            DockNotifyLayers(
                dockData = dockData,
                arrivals = arrivals,
                blocked = { menuState.value.open || splitEditingState.value != null || promptState.value != null },
                showText = showText,
                accent = accents.of(template).tone(0),
                onExitDock = exitDock
            )
            }
            }
        }
    }
    if (entryRun != null && entryPlaying && entryArmed) {
        com.auradock.ui.aura.AuraClock(entryRun) { entryPlaying = false }
        com.auradock.ui.aura.AuraGlow(entryRun, Modifier.fillMaxSize())
    }
    }
}

/**
 * Sets the window's brightness while the dock is showing: the system minimum in red night mode, the user's normal setting
 * otherwise, and puts back what it found when the dock leaves.
 */
@Composable
private fun DockBrightness(window: Window?, template: DockTemplate, nightRed: Boolean) {
    DisposableEffect(window, template, nightRed) {
        val params = window?.attributes
        val original = params?.screenBrightness
        if (window != null && params != null) {
            params.screenBrightness =
                if (nightRed) NIGHT_BRIGHTNESS
                else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            window.attributes = params
            Log.d("DockScreen", "template=$template window brightness=${window.attributes.screenBrightness}")
        }
        onDispose {
            if (window != null && params != null && original != null) {
                params.screenBrightness = original
                window.attributes = params
            }
        }
    }
}

/**
 * The arrival layer and the call screen (Build 6). Arrivals are collected only while a dock shows (the dock and the screensaver, never the
 * dashboard). While edit mode, the morning question or the timer full screen is up ([blocked], or the hub's timer) an arrival does not pop up:
 * it just counts into the strip. Reads edit mode's state here, so opening it does not recompose the dock.
 */
@Composable
private fun DockNotifyLayers(
    dockData: DockData,
    arrivals: com.auradock.dock.notify.ArrivalController,
    blocked: () -> Boolean,
    showText: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onExitDock: androidx.compose.runtime.State<() -> Unit>
) {
    val liveFull by com.auradock.dock.live.LiveActivities.hub.fullScreen.collectAsState()
    val isBlocked = blocked() || liveFull == com.auradock.dock.live.LiveKind.TIMER
    val blockedNow = rememberUpdatedState(isBlocked)
    LaunchedEffect(isBlocked) { if (isBlocked) arrivals.clear() }
    LaunchedEffect(dockData, arrivals) {
        dockData.arrivals.collect { arrival ->
            if (!blockedNow.value) {
                arrivals.show(arrival)
                dockData.arrivalShown()
            }
        }
    }
    com.auradock.dock.notify.ArrivalLayer(
        controller = arrivals,
        showText = showText,
        accent = accent,
        actions = com.auradock.dock.notify.ArrivalActions(
            onOpen = { if (dockData.openNotification(it)) onExitDock.value() },
            onDetailsOpened = dockData::notificationDetailsOpened
        )
    )
    val call by dockData.incomingCall.collectAsState()
    val controls by dockData.callRunner.controls.collectAsState()
    val permissionNeeded by dockData.callPermissionNeeded.collectAsState()
    com.auradock.dock.notify.IncomingCallLayer(
        call = call,
        accent = accent,
        controls = controls,
        permissionNeeded = permissionNeeded,
        actions = com.auradock.dock.notify.CallActions(
            onAnswer = dockData::answerCall,
            onDecline = dockData::declineCall,
            onHangUp = dockData::hangUpCall,
            onMute = { dockData.muteCall() },
            onSpeaker = { dockData.speakerCall() },
            onKeypad = dockData::keypadCall,
            onAllowCalls = { dockData.requestCallPermission() },
            onNotNow = dockData::callPermissionAnswered,
            onShown = { dockData.callShown(); dockData.refreshCallControls() }
        )
    )
}

/** The battery level, top right, while the dock was opened by "Dock when idle" and no charger is in. Outside this the dock shows nothing of the kind. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.IdleBatteryLabel(dockData: DockData) {
    val idle by dockData.idleDocked.collectAsState()
    if (!idle) return
    val battery by com.auradock.dock.idle.rememberBatteryState()
    if (battery.charging) return
    val description = androidx.compose.ui.res.stringResource(com.auradock.R.string.idle_battery_description, battery.percent)
    androidx.compose.material3.Text(
        androidx.compose.ui.res.stringResource(com.auradock.R.string.idle_battery, battery.percent),
        style = com.auradock.ui.theme.AuraDockNotify.IdleBatteryStyle,
        color = com.auradock.ui.theme.AuraDockNotify.CallSubtitle,
        modifier = Modifier
            .align(androidx.compose.ui.Alignment.TopEnd)
            .padding(com.auradock.ui.theme.AuraDockNotify.IdleBatteryInset)
            .semantics { contentDescription = description }
    )
}
