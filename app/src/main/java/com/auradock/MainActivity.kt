package com.auradock

import com.auradock.ui.theme.AuraDockSizes
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import android.Manifest
import android.content.pm.ActivityInfo
import android.os.Build
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import com.auradock.ui.aura.auraBackdrop
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.auradock.dock.DockData
import com.auradock.dock.DockScreen
import com.auradock.dock.DockUiState
import com.auradock.focus.DockFocusController
import com.auradock.focus.DockSource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import com.auradock.weather.usableAt
import com.auradock.permissions.isAuraDockScreensaver
import com.auradock.permissions.isNotificationAccessEnabled
import com.auradock.permissions.openDisplaySettings
import com.auradock.permissions.openAppSettings
import com.auradock.permissions.openDndAccessSettings
import com.auradock.permissions.openExactAlarmSettings
import com.auradock.ui.routes.DashboardRoute
import com.auradock.ui.routes.TasksRoute
import com.auradock.ui.components.GlassNav
import com.auradock.ui.components.NavCover
import com.auradock.ui.components.NavTab
import com.auradock.ui.theme.LocalNavSpace
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.routes.FocusSettingsRoute
import com.auradock.ui.routes.Navigation
import com.auradock.ui.routes.OnboardingRoute
import com.auradock.ui.routes.PhotoAlbumsRoute
import com.auradock.ui.routes.DebugRoute
import com.auradock.ui.routes.ScreensaverTestRoute
import com.auradock.ui.routes.SetupRoute
import com.auradock.ui.routes.SettingsRoute
import com.auradock.ui.routes.AboutRoute
import com.auradock.ui.routes.FocusPageKind
import com.auradock.ui.settings.SettingsEntry
import com.auradock.ui.routes.SystemSettings
import com.auradock.ui.routes.TemplateGalleryRoute
import com.auradock.permissions.openNotificationAccessSettings
import com.auradock.permissions.openScreensaverSettings
import com.auradock.ui.onboarding.OnboardingScreen
import com.auradock.ui.onboarding.PermissionSheet
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.dock.menu.DockMenuLayer
import com.auradock.ui.onboarding.SetupPermission
import com.auradock.ui.onboarding.SetupScreen
import com.auradock.ui.viewmodel.CalendarPermissionUiState
import com.auradock.ui.screens.TemplateGalleryScreen
import com.auradock.ui.screens.dashboard.DashboardScreen
import com.auradock.ui.components.DockMorphHost
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockTheme
import com.auradock.ui.viewmodel.PermissionAction
import com.auradock.ui.viewmodel.StandbyViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val standbyViewModel: StandbyViewModel by viewModels()

    /** Whether Android has AuraDock as the chosen screensaver; re-read in onResume. */
    private var screensaverSelected by androidx.compose.runtime.mutableStateOf(false)

    @Inject lateinit var dockData: DockData
    @Inject lateinit var dockFocus: DockFocusController
    @Inject lateinit var screensaverTest: com.auradock.screensaver.ScreensaverTest
    @Inject lateinit var sessions: com.auradock.sessions.SessionTracker

    /** Adds other apps' widgets to the Split dock: the bind prompt and a widget's own settings screen need this Activity (Build 5). */
    private val appWidgetFlow by lazy { com.auradock.dock.split.AppWidgetFlow(this, dockData.appWidgets) }

    @Suppress("DEPRECATION") // the widget host reports its prompt and settings screen through onActivityResult
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (!appWidgetFlow.onActivityResult(requestCode, resultCode, data)) super.onActivityResult(requestCode, resultCode, data)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // The launch theme (Theme.AuraDock.Starting) draws the splash; this hands over to Theme.AuraDock once the first frame is ready.
        installSplashScreen()
        // Edge to edge on every Android version (Android 15+ forces it): the window reaches under transparent bars and each screen pads itself
        // with the insets (see ui/theme/Insets.kt). The dock hides the bars altogether.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        // Do Not Disturb follows the dock: on while it is showing and this screen is visible, off when it closes or the
        // app goes to the background. The finally block also runs if the Activity is destroyed while docked.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                try {
                    standbyViewModel.dockVisible.collect { dockFocus.setActive(DockSource.APP, it) }
                } finally {
                    // A turn of the screen, or a font or theme change, destroys and recreates this Activity while the dock is still
                    // up: that is not the dock closing, so it must not end the session or switch Do Not Disturb off.
                    if (!isChangingConfigurations) dockFocus.setActive(DockSource.APP, false)
                }
            }
        }

        setContent {
            AuraDockTheme {
                val dockVisible by standbyViewModel.dockVisible.collectAsState()
                val onboardingDone by standbyViewModel.onboardingDone.collectAsState()
                // which page is open: "dashboard", "templates", "focus", "tasks" or "settings" (and the pages under them)
                var page by rememberSaveable { mutableStateOf("dashboard") }
                // Two pages have two doors: Back returns through the one used.
                var focusSettingsFrom by rememberSaveable { mutableStateOf("focus") }
                var screensaverFrom by rememberSaveable { mutableStateOf("dashboard") }
                val calendarPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    val permanentlyDenied = !granted &&
                        !ActivityCompat.shouldShowRequestPermissionRationale(
                            this@MainActivity,
                            Manifest.permission.READ_CALENDAR
                        )
                    standbyViewModel.onCalendarPermissionResult(granted, permanentlyDenied)
                }

                val locationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    val permanentlyDenied = !granted &&
                        !ActivityCompat.shouldShowRequestPermissionRationale(
                            this@MainActivity,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    standbyViewModel.onLocationPermissionResult(granted, permanentlyDenied)
                }
                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    val permanentlyDenied = !granted &&
                        !ActivityCompat.shouldShowRequestPermissionRationale(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS)
                    standbyViewModel.onPostNotificationsResult(granted, permanentlyDenied)
                }

                val contactsReadLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    val permanentlyDenied = !granted &&
                        !ActivityCompat.shouldShowRequestPermissionRationale(this@MainActivity, Manifest.permission.READ_CONTACTS)
                    standbyViewModel.onContactsReadResult(granted, permanentlyDenied)
                }
                val contactsWriteLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    val permanentlyDenied = !granted &&
                        !ActivityCompat.shouldShowRequestPermissionRationale(this@MainActivity, Manifest.permission.WRITE_CONTACTS)
                    standbyViewModel.onContactsWriteResult(granted, permanentlyDenied)
                }
                val contactPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickContact()
                ) { uri -> if (uri != null) standbyViewModel.onContactPicked(uri) }

                // The dock's call screen asks for ANSWER_PHONE_CALLS once, when Answer or Decline needs the phone's call stack and lacks it.
                val answerCallsLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { dockData.callPermissionAnswered() }
                // Ben asks for the microphone on the first mic tap and for Contacts when a call needs a name looked up, never before.
                val benMicLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> standbyViewModel.refreshMic(); if (granted) standbyViewModel.ben.onMicGranted() }
                val benContactsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> if (granted) standbyViewModel.ben.onContactsGranted() }
                LaunchedEffect(Unit) { standbyViewModel.benMicRequests.collect { benMicLauncher.launch(Manifest.permission.RECORD_AUDIO) } }
                LaunchedEffect(Unit) { standbyViewModel.benContactsRequests.collect { benContactsLauncher.launch(Manifest.permission.READ_CONTACTS) } }
                // The dock opened or closed: Ben's sheet from the other screen does not follow.
                LaunchedEffect(dockVisible) { standbyViewModel.ben.close() }
                // "Hey Ben" (off by default): the phone listens only while this dock is on screen and Ben's sheet is closed; when it hears the phrase, Ben opens listening.
                val benState by standbyViewModel.ben.state.collectAsState()
                val heyBenStatus by standbyViewModel.heyBenStatus.collectAsState()
                LaunchedEffect(dockVisible, benState.open, heyBenStatus) { standbyViewModel.wake.update("app", dockVisible, benState.open) }
                LaunchedEffect(Unit) { standbyViewModel.wake.heard.collect { if (standbyViewModel.dockVisible.value) standbyViewModel.ben.open(listen = true) } }

                LaunchedEffect(Unit) {
                    dockData.callPermissionRequests.collect {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) answerCallsLauncher.launch(Manifest.permission.ANSWER_PHONE_CALLS)
                    }
                }

                LaunchedEffect(Unit) {
                    standbyViewModel.permissionActions.collect { action ->
                        when (action) {
                            PermissionAction.RequestCalendarPermission -> {
                                calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                            }

                            PermissionAction.OpenNotificationSettings -> {
                                openNotificationAccessSettings(this@MainActivity)
                            }

                            PermissionAction.OpenAppSettings -> {
                                openAppSettings(this@MainActivity)
                            }

                            PermissionAction.OpenBatterySettings -> com.auradock.permissions.openBatterySettings(this@MainActivity)
                            PermissionAction.OpenScreensaverSettings -> com.auradock.permissions.openScreensaverSettings(this@MainActivity)
                            PermissionAction.RequestLocationPermission -> {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }

                            PermissionAction.RequestNotificationPermission -> {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }

                            PermissionAction.OpenDndAccessSettings -> {
                                openDndAccessSettings(this@MainActivity)
                            }

                            PermissionAction.OpenExactAlarmSettings -> {
                                openExactAlarmSettings(this@MainActivity)
                            }

                            PermissionAction.RequestContactsRead -> contactsReadLauncher.launch(Manifest.permission.READ_CONTACTS)
                            PermissionAction.RequestContactsWrite -> contactsWriteLauncher.launch(Manifest.permission.WRITE_CONTACTS)
                            PermissionAction.PickContact -> contactPicker.launch(null)
                        }
                    }
                }

                // Photos (Build 3): the system photo picker, for the dock's empty Photos page and for the albums screen. The picked photos are
                // copied into the app by the library (off the main thread); [photoTarget] is the album they go to (null: the one the dock shows).
                var photoTarget by remember { mutableStateOf<String?>(null) }
                val photoPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickMultipleVisualMedia()
                ) { uris ->
                    dockData.photos.addPhotosInBackground(photoTarget, uris)
                }
                val choosePhotos: (String?) -> Unit = { album ->
                    photoTarget = album
                    photoPicker.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }

                val previewing by standbyViewModel.onboardingPreviewing.collectAsState()
                val permissionPrompt by standbyViewModel.permissionPrompt.collectAsState()
                DockOrientation(dockVisible || previewing)
                DockWindowMode(dockVisible || previewing)
                // "Dock when idle" (0.5.0): only while the app is open, held sideways and not charging; closes itself at 20 % on battery.
                val idleAfter by standbyViewModel.idleDock.collectAsState()
                val idleDocked by dockData.idleDocked.collectAsState()
                LaunchedEffect(dockVisible) { if (!dockVisible) dockData.setIdleDocked(false) }
                com.auradock.dock.idle.IdleDockWatcher(
                    after = idleAfter,
                    canDock = onboardingDone && !previewing && permissionPrompt == null,
                    dockShowing = dockVisible,
                    idleDocked = idleDocked && dockVisible,
                    lastTouchMillis = { lastTouchMillis },
                    onEnter = { dockData.setIdleDocked(true); standbyViewModel.enterDock("idle_dock") },
                    onLeave = { dockData.setIdleDocked(false); standbyViewModel.dismissDock() }
                )
                BackHandler(enabled = dockVisible) { standbyViewModel.dismissDock() }
                BackHandler(enabled = page != "dashboard" && !dockVisible) {
                    page = when (page) {
                        "dockSettings", "notificationSettings", "photos", "about", "setup" -> "settings"
                        "onboardingReplay" -> "about"
                        "focusSettings" -> focusSettingsFrom
                        "screensaver" -> screensaverFrom
                        "debug" -> "about"
                        else -> "dashboard"
                    }
                }

                val targetState = when {
                    dockVisible -> "dock"
                    !onboardingDone -> "onboarding"
                    page == "templates" -> "gallery"
                    page == "focus" -> "focus"
                    page == "focusSettings" -> "focusSettings"
                    page == "settings" -> "settings"
                    page == "dockSettings" -> "dockSettings"
                    page == "notificationSettings" -> "notificationSettings"
                    page == "about" -> "about"
                    page == "onboardingReplay" -> "onboardingReplay"
                    page == "setup" -> "setup"
                    page == "tasks" -> "tasks"
                    page == "screensaver" -> "screensaver"
                    page == "debug" -> "debug"
                    com.auradock.BuildConfig.DEBUG && intent?.getBooleanExtra("components", false) == true -> "components"
                    page == "photos" -> "photos"
                    else -> "dashboard"
                }

                // A trace for each screen opening (ends once it has drawn): codes only, sampled with the rest of the traces.
                LaunchedEffect(targetState) {
                    val span = com.auradock.monitoring.Monitoring.startScreenLoad(targetState)
                    androidx.compose.runtime.withFrameNanos { }
                    androidx.compose.runtime.withFrameNanos { }
                    com.auradock.monitoring.Monitoring.finish(span)
                }

                val system = SystemSettings(
                    screensaverSelected = screensaverSelected,
                    openScreensaverSettings = { openScreensaverSettings(this@MainActivity) },
                    openDisplaySettings = { openDisplaySettings(this@MainActivity) }
                )
                val navigation = Navigation(
                    openTemplates = { page = "templates" },
                    openFocus = { page = "focus" },
                    openSetup = { page = "setup" },
                    openTasks = { page = "tasks" },
                    openScreensaverTest = { screensaverFrom = "dashboard"; page = "screensaver" },
                    openDebug = { page = "debug" },
                    openPhotos = { page = "photos" },
                    backToDashboard = { page = "dashboard" }
                )

                val screenRisePx = with(androidx.compose.ui.platform.LocalDensity.current) { AuraDockMotion.ScreenRiseDp.dp.roundToPx() }
                // The aura over real waits (photo import, finishing setup): it blurs and dims what is behind it (0.4.2).
                val nightRedNow by dockData.nightRed.collectAsState()
                val auraWait = com.auradock.ui.aura.rememberAuraWaitRun(com.auradock.ui.aura.AuraWaits.app, nightRedNow)
                Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().auraBackdrop(auraWait?.second)) {
                com.auradock.ui.components.ScreenBackground(
                    statusScrim = targetState != "dock",
                    backdrop = when (targetState) {
                        "onboarding", "onboardingReplay" -> com.auradock.ui.components.Backdrop.SWEEP
                        "dashboard", "focus", "focusSettings" -> com.auradock.ui.components.Backdrop.DOTS
                        else -> com.auradock.ui.components.Backdrop.HERO
                    }
                ) {
                DockMorphHost {
                // The floating nav belongs to the five app pages (and the albums under Focus), never to onboarding, the dock or the tests.
                val navTab = when (targetState) {
                    "dashboard" -> NavTab.HOME
                    "gallery" -> NavTab.TEMPLATES
                    "focus" -> NavTab.FOCUS
                    "focusSettings" -> if (focusSettingsFrom == "focus") NavTab.FOCUS else NavTab.SETTINGS
                    "tasks" -> NavTab.TASKS
                    "settings", "dockSettings", "notificationSettings", "photos", "about", "setup" -> NavTab.SETTINGS
                    else -> null
                }
                Box(Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = targetState,
                    transitionSpec = {
                        val morph = AuraDockMotion.tween<Float>(AuraDockMotion.DockMorph, AuraDockMotion.EasingEmphasized)
                        when {
                            // Opening the dock: it grows from its thumbnail size to the full screen.
                            targetState == "dock" -> (fadeIn(morph) + scaleIn(initialScale = AuraDockMotion.DockMorphScale, animationSpec = morph))
                                .togetherWith(fadeOut(animationSpec = tween(AuraDockMotion.Fast)))
                            // Closing it: the reverse, shrinking back to the thumbnail.
                            initialState == "dock" -> fadeIn(animationSpec = AuraDockMotion.tween(AuraDockMotion.DockMorph, AuraDockMotion.EasingEmphasized))
                                .togetherWith(fadeOut(morph) + scaleOut(targetScale = AuraDockMotion.DockMorphScale, animationSpec = morph))
                            // An ordinary app screen: the one leaving dims and recedes a little, the one arriving rises in as it brightens.
                            else -> (fadeIn(AuraDockMotion.tween(AuraDockMotion.ScreenIn, AuraDockMotion.EasingStandBy)) +
                                slideInVertically(AuraDockMotion.tween(AuraDockMotion.ScreenIn, AuraDockMotion.EasingStandBy)) { screenRisePx })
                                .togetherWith(
                                    fadeOut(AuraDockMotion.tween(AuraDockMotion.ScreenOut, AuraDockMotion.EasingStandBy)) +
                                        scaleOut(AuraDockMotion.tween(AuraDockMotion.ScreenOut, AuraDockMotion.EasingStandBy), targetScale = AuraDockMotion.ScreenRecedeScale)
                                )
                        }
                    },
                    label = "rootModeTransition"
                ) { mode ->
                    // On a tablet (Android 16 ignores the portrait lock there) the app screens keep a phone-sized column in the middle; the dock fills the screen.
                    PageWidth(limit = mode != "dock") {
                    val underNav = mode in setOf("dashboard", "gallery", "focus", "focusSettings", "tasks", "settings", "dockSettings", "notificationSettings", "photos", "about", "setup")
                    androidx.compose.runtime.CompositionLocalProvider(
                        com.auradock.ui.components.LocalAppUi provides (mode != "dock"),
                        LocalNavSpace provides if (underNav) AuraDockUiDims.NavHeight + AuraDockUiDims.NavBottom else AuraDockSizes.none
                    ) {
                    when (mode) {
                        // A long press opens the dock menu (Exit dock, End focus, Edit widgets); a tap only works controls. The sheet is drawn
                        // here, above the dock and outside its burn-in drift.
                        "dock" -> Box(Modifier.fillMaxSize()) {
                            DockScreen(
                                dockData = dockData, window = this@MainActivity.window, interactive = true, menu = standbyViewModel.dockMenu,
                                appWidgetAdder = appWidgetFlow, onExitDock = standbyViewModel::dismissDock, onChoosePhotos = { choosePhotos(null) }
                            )
                            DockMenuLayer(standbyViewModel.dockMenu, dockData = dockData, ben = standbyViewModel.ben)
                        }

                        "onboarding" -> OnboardingRoute(standbyViewModel)
                        "onboardingReplay" -> OnboardingRoute(standbyViewModel, replay = true, onExit = { page = "about" })
                        "gallery" -> TemplateGalleryRoute(standbyViewModel, navigation)
                        "settings" -> SettingsRoute(standbyViewModel, onOpen = { entry ->
                            if (entry == SettingsEntry.FOCUS) focusSettingsFrom = "settings"
                            page = when (entry) {
                                SettingsEntry.DOCK -> "dockSettings"
                                SettingsEntry.FOCUS -> "focusSettings"
                                SettingsEntry.NOTIFICATIONS -> "notificationSettings"
                                SettingsEntry.PHOTOS -> "photos"
                                SettingsEntry.ABOUT -> "about"
                                SettingsEntry.SETUP -> "setup"
                            }
                        })
                        "dockSettings" -> FocusSettingsRoute(standbyViewModel, kind = FocusPageKind.DOCK, onOpenScreensaverTest = { screensaverFrom = "dockSettings"; page = "screensaver" })
                        "notificationSettings" -> FocusSettingsRoute(standbyViewModel, kind = FocusPageKind.NOTIFICATIONS)
                        "about" -> AboutRoute(standbyViewModel, onOpenDebug = navigation.openDebug, onOpenPrivacy = { openPrivacyPolicy(this@MainActivity) }, onReplayOnboarding = { page = "onboardingReplay" })
                        "setup" -> SetupRoute(standbyViewModel)
                        "debug" -> DebugRoute(standbyViewModel)
                        "components" -> com.auradock.ui.debug.ComponentsScreen()
                        "screensaver" -> ScreensaverTestRoute(standbyViewModel, system)
                        "focus" -> FocusSettingsRoute(standbyViewModel, kind = FocusPageKind.TAB, onOpenFocusSettings = { focusSettingsFrom = "focus"; page = "focusSettings" })
                        "focusSettings" -> FocusSettingsRoute(standbyViewModel)
                        "photos" -> PhotoAlbumsRoute(dockData.photos, onChoosePhotos = { choosePhotos(it) })
                        "tasks" -> TasksRoute(standbyViewModel)
                        else -> Box(Modifier.fillMaxSize()) {
                            DashboardRoute(standbyViewModel, navigation)
                            com.auradock.ui.ben.BenLayer(standbyViewModel.ben, maxWidth = AuraDockSizes.pageMaxWidth)
                        }
                    }
                    }
                    }
                }
                if (navTab != null && NavCover.count == 0) {
                    GlassNav(
                        selected = navTab,
                        onSelect = { tab ->
                            page = when (tab) {
                                NavTab.HOME -> "dashboard"
                                NavTab.TEMPLATES -> "templates"
                                NavTab.FOCUS -> "focus"
                                NavTab.TASKS -> "tasks"
                                NavTab.SETTINGS -> "settings"
                            }
                        },
                        modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = AuraDockSizes.pageMaxWidth)
                    )
                }
                }
                }
                }
                }
                com.auradock.ui.aura.AuraWaitOverlay(com.auradock.ui.aura.AuraWaits.app, auraWait)
                // A PostHog survey ("What's missing?") appears on the dashboard only, never on the dock.
                if (!dockVisible && !previewing && onboardingDone && page == "dashboard" && permissionPrompt == null) {
                    androidx.compose.runtime.CompositionLocalProvider(com.auradock.ui.components.LocalAppUi provides true) { com.auradock.ui.components.SurveyHost() }
                }
                // A permission is asked when its feature is first used: its card shows as a sheet over the screen (never over the dock).
                permissionPrompt?.let { permission ->
                    if (!dockVisible && !previewing) {
                        androidx.compose.runtime.CompositionLocalProvider(com.auradock.ui.components.LocalAppUi provides true) {
                            PermissionSheet(
                                permission = permission,
                                onAllow = { standbyViewModel.answerPrompt(allow = true) },
                                onSkip = { standbyViewModel.answerPrompt(allow = false) }
                            )
                        }
                    }
                }
                }
            }
        }
    }

    /**
     * Every screen except the dock is portrait (also set in the manifest, so the very first frame is
     * portrait). While the dock shows, the window follows the sensor between the two landscapes, so
     * "Dock now" fills the screen even when the phone is held upright; closing it goes back to portrait.
     * The auto-dock does not depend on the window turning (it reads the accelerometer), so going back to
     * portrait here cannot make it re-open.
     */
    @androidx.compose.runtime.Composable
    private fun DockOrientation(dockVisible: Boolean) {
        LaunchedEffect(dockVisible) {
            requestedOrientation = if (dockVisible) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
        }
    }

    /** While the dock shows: keep the screen on and hide the system bars, as the screensaver does. */
    @androidx.compose.runtime.Composable
    private fun DockWindowMode(dockVisible: Boolean) {
        DisposableEffect(dockVisible) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (dockVisible) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                // Draw into the camera cutout on the short edge, so the landscape dock is truly full screen.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) window.attributes = window.attributes.also { it.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES }
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
            onDispose {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) window.attributes = window.attributes.also { it.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT }
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    override fun onStart() {
        super.onStart()
        screensaverTest.onAppOpened() // the screensaver appeared since the app was last open? the dashboard says so
        standbyViewModel.refreshCalendarPermission()
        standbyViewModel.updateNotificationAccess(isNotificationAccessEnabled(this))
        standbyViewModel.refreshLocationPermission()
        standbyViewModel.refreshWeather() // the app is visible: refreshes only if the weather is 30+ minutes old
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    /** When the user last touched the app, for "Dock when idle" (0.5.0). Only a time on this clock; nothing about the touch. */
    @Volatile private var lastTouchMillis = android.os.SystemClock.elapsedRealtime()

    override fun onUserInteraction() {
        super.onUserInteraction()
        lastTouchMillis = android.os.SystemClock.elapsedRealtime()
    }

    override fun onResume() {
        super.onResume()
        lastTouchMillis = android.os.SystemClock.elapsedRealtime()
        screensaverSelected = isAuraDockScreensaver(this) // the user may have just picked it
        screensaverTest.refresh()
        standbyViewModel.refreshMic() // the user may have just allowed the microphone in settings
        standbyViewModel.refreshExactAlarmAccess() // the user may have just allowed it in settings
        standbyViewModel.refreshContactsAccess()
        standbyViewModel.refreshDndAccess()
        // ...or just allowed Do Not Disturb access
        standbyViewModel.refreshPostNotifications()
        standbyViewModel.refreshLocationPermission()
        standbyViewModel.refreshCalendarPermission()
        standbyViewModel.updateNotificationAccess(isNotificationAccessEnabled(this))
        standbyViewModel.noteGrantedPermissions() // for the local event log: permissions seen allowed
        standbyViewModel.onReturned() // back from a permission sheet's "Continue"
    }
}

/** Limits an app screen to a phone-sized column, centred, on wide windows (tablets, unfolded foldables); [limit] false leaves it full width. */
@androidx.compose.runtime.Composable
private fun PageWidth(limit: Boolean, content: @androidx.compose.runtime.Composable () -> Unit) {
    if (!limit) {
        content()
        return
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.fillMaxHeight().widthIn(max = AuraDockSizes.pageMaxWidth)) { content() }
    }
}
