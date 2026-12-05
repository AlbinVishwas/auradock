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
import kotlinx.coroutines.flow.MutableStateFlow

/** Screen brightness (0..1) for the dimmed Minimal template. */
private const val MINIMAL_BRIGHTNESS = 0.05f

/** Screen brightness (0..1) while the dock is red: the lowest the window can ask for (the system holds it at its own minimum). */
private const val NIGHT_BRIGHTNESS = 0.01f

/**
 * The live dock: reads the saved template and the minute clock from [DockData], draws [DockContent], keeps it
 * drifting slowly ([BurnInProtection], so no pixel stays lit in the same place on an OLED), and dims the
 * screen for Minimal.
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
    val intention by dockData.intention.collectAsState(initial = null)
    val intentionEntry = intention?.entry
    val intentionNow = intentionLine(intentionEntry)

    // The first dock of the day asks its question (only where touches work). Once asked it is not asked again today.
    var prompt by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(interactive, intention) {
        val today = intention ?: return@LaunchedEffect
        if (interactive && prompt == null && needsOffer(today.entry)) {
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

    // "Pick up: <task>" for the first 30 seconds of a dock (not on the dock that asks the morning question). It follows the
    // session's start, so a screensaver handing over to the app does not start another half minute.
    val sessionStart = session?.startedAt
    var askedThisDock by remember { mutableStateOf(false) }
    LaunchedEffect(prompt) { if (prompt != null) askedThisDock = true }
    val resumeActive by produceState(false, sessionStart) {
        val left = if (sessionStart == null) 0L else sessionStart + RESUME_SHOWN_MS - System.currentTimeMillis()
        value = left > 0
        if (left > 0) { delay(left); value = false }
    }
    val resume = if (resumeActive && !askedThisDock) resumeTitle(intentionNow, tasks, time) else null

    DockBrightness(window, template, nightRed)

    // Red night mode listens to the light sensor only while a dock is showing.
    DisposableEffect(dockData) {
        val release = dockData.nightDockShown()
        onDispose { release() }
    }

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    // The dock menu: a long press opens it (with a light tick); the one-time hint waits for the morning question and the strip to clear.
    val tick = rememberTick()
    val touch = remember(menu, tick) {
        menu?.let { m -> DockTouch(onLongPress = { pos, width -> tick(); m.onLongPress(pos.x, width, dockData.selectedTemplate.value) }) }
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
    LaunchedEffect(menu, visible, prompt, stripShowing) {
        menu?.onDockConditions(showing = visible, promptShowing = prompt != null, stripShowing = stripShowing)
    }

    AnimatedVisibility(visible = visible, enter = fadeIn(animationSpec = AuraDockMotion.tween(AuraDockMotion.DockFade))) {
        BurnInProtection(modifier = modifier.nightRedMode(nightRed)) { drift ->
            // StandBy navigation (Widgets ⟷ Clocks, faces up and down) inside edit mode's frame; both inside the burn-in drift.
            // The live activities (timer, focus, Now playing) draw above the pager, inside the same drift.
            Box(drift.fillMaxSize()) {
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
                        onChoose = onChoosePhotos
                    )
                }
            ) { shown ->
            DockContent(
                template = shown,
                state = DockUiState(timeMillis = time, weather = weather.usableAt(time), events = events, tasks = tasks,
                    notifications = notifications, showMessageText = showText,
                    session = session?.let { SessionSnapshot(it.startedAt, it.counts.held, it.counts.through) },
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
                    split = splitActions
                ),
                modifier = Modifier.fillMaxSize()
            )
            }
            }
            }
            com.auradock.dock.live.LiveActivityLayer(dockData)
            }
        }
    }
}

/**
 * Sets the window's brightness while the dock is showing: the system minimum in red night mode, very low for Minimal, the user's normal setting
 * for the others, and puts back what it found when the dock leaves.
 */
@Composable
private fun DockBrightness(window: Window?, template: DockTemplate, nightRed: Boolean) {
    DisposableEffect(window, template, nightRed) {
        val params = window?.attributes
        val original = params?.screenBrightness
        if (window != null && params != null) {
            params.screenBrightness =
                if (nightRed) NIGHT_BRIGHTNESS
                else if (template == DockTemplate.MINIMAL) MINIMAL_BRIGHTNESS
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
