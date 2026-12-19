package com.auradock.dock

import com.auradock.monitoring.Monitoring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.padding
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockSpacing
import kotlinx.coroutines.delay
import com.auradock.ui.theme.AuraDockColors
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.dreams.DreamService
import android.util.Log
import android.view.Display
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.auradock.ui.theme.AuraDockTheme
import com.auradock.focus.DockFocusController
import com.auradock.focus.DockSource
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import android.view.KeyEvent
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.setViewTreeOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import com.auradock.analytics.AnalyticsEvents
import com.auradock.analytics.EventLog
import com.auradock.dock.menu.DockHintStore
import com.auradock.dock.menu.DockMenuAction
import com.auradock.dock.menu.DockMenuController
import com.auradock.dock.menu.DockMenuLayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * AuraDock as an Android screensaver ("Daydream").
 *
 * The system starts this service when the phone is charging and the screen timeout passes, and stops it
 * when the user touches the screen. We show the same standby screen the app shows.
 *
 * ## Orientation gate
 * The screen stays black until the accelerometer gives a stable reading ([OrientationGate]). Landscape shows
 * the dock, turned to be upright whatever the window is doing ([RotatedContent]); portrait, flat, or no
 * stable reading within [FIRST_READING_TIMEOUT_MS] calls finish() so the phone sleeps normally.
 *
 * ## Why the lifecycle boilerplate
 * Compose draws inside a View, and before it will run it looks up the view tree for two helpers:
 *  - a **LifecycleOwner**, so it knows when it may animate and recompose (it pauses when the lifecycle
 *    is not at least STARTED, so it does not burn battery in the background);
 *  - a **SavedStateRegistryOwner**, where it keeps `rememberSaveable` state across recreation.
 * `ComponentActivity` provides both for free. A `DreamService` is a plain Service, so it provides neither,
 * and without them Compose throws "ViewTreeLifecycleOwner not found". So this class *is* the owner
 * of both and attaches itself to the Compose view, and it moves a small lifecycle through
 * CREATED -> STARTED/RESUMED -> CREATED -> DESTROYED in step with the dream's own callbacks.
 */
@AndroidEntryPoint
class DockDreamService : DreamService(), LifecycleOwner, SavedStateRegistryOwner, OnBackPressedDispatcherOwner {

    @Inject lateinit var dockData: DockData
    @Inject lateinit var benFactory: com.auradock.ben.BenFactory
    @Inject lateinit var wake: com.auradock.ben.wake.WakeWordController
    @Inject lateinit var dockFocus: DockFocusController
    @Inject lateinit var screensaverTest: com.auradock.screensaver.ScreensaverTest
    @Inject lateinit var dockHints: DockHintStore
    @Inject lateinit var events: EventLog
    @Inject lateinit var focusSession: com.auradock.focus.FocusSession
    @Inject lateinit var focusSettings: com.auradock.focus.FocusSettings

    /**
     * Back inside the screensaver. A Service has no back dispatcher, and Compose's BackHandler (the menu, Split's edit mode and its Add
     * sheet) throws without one, so the Split dock crashed here before 0.3.4. Back keys reach it through [dispatchKeyEvent].
     */
    override val onBackPressedDispatcher = OnBackPressedDispatcher()

    /** Lives from attach to detach; the menu's timers run in it. */
    private var dreamScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var menu: DockMenuController
    private lateinit var ben: com.auradock.ben.BenController

    private val handler = Handler(Looper.getMainLooper())
    private val stabilizer = OrientationStabilizer()
    private val gate = DockOrientationGate()

    /** Null while the screen should stay black. Read by Compose, so changing it redraws. */
    private var shownOrientation by mutableStateOf<PhysicalOrientation?>(null)
    private var displayRotationDegrees by mutableIntStateOf(0)

    private var trace = GateTrace(SystemClock.elapsedRealtime())
    private var lastStable: PhysicalOrientation? = null
    private var sensorSlowed = false
    private var finishing = false

    private val firstReadingTimeout = Runnable {
        Log.i(TAG, trace.describe(SystemClock.elapsedRealtime(), "timeout", lastStable))
        if (trace.sampleCount == 0) Monitoring.nonFatal("dream.no_sensor_reading")
        apply(gate.onTimeout())
    }

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (finishing) return // finish() is asynchronous; readings keep arriving until the service stops
            val (x, y, z) = event.values
            val raw = classifyOrientation(x, y, z)
            trace.onSample(SystemClock.elapsedRealtime(), x, y, z, raw)
            stabilizer.onSample(raw)?.let {
                lastStable = it
                apply(gate.onStableOrientation(it))
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    override fun onCreate() {
        super.onCreate() // Hilt injects dockData here
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        com.auradock.monitoring.Monitoring.markDockStart("screensaver")
        isInteractive = true  // touches reach the dock: a long press opens the menu, swipes work on the Split dock, controls take taps
        dreamScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        // The mic starts the assistant in its own task and then ends the dream, so the assistant is not left behind a dream window.
        // Ben's own sheet in the screensaver. It cannot show a permission prompt here, so it says to open AuraDock when the mic or Contacts is not allowed yet.
        ben = benFactory.create(dreamScope)
        // "Hey Ben" in the screensaver: the phone listens only while this dock shows and Ben's sheet is closed (foreground service of type microphone).
        dreamScope.launch { ben.state.collect { wake.update("dream", true, it.open) } }
        dreamScope.launch { wake.heard.collect { ben.open(listen = true) } }
        menu = DockMenuController(dreamScope, dockFocus.focusOn, dockHints, com.auradock.dock.menu.VoiceAssist(this, afterLaunch = { finish() }), com.auradock.dock.live.LiveActivities.timerEntry, canStartFocus = { dockFocus.canOfferStart() }, benEntry = { ben.open() }) { action ->
            when (action) {
                DockMenuAction.EXIT -> finish()
                DockMenuAction.START_FOCUS -> {
                    val minutes = focusSettings.lastFocusMinutes.value
                    dreamScope.launch(Dispatchers.Default) { focusSession.start(minutes) } // the same session the app starts: a timer, a notification
                }
                DockMenuAction.UNDO_FOCUS -> { events.log(AnalyticsEvents.FOCUS_UNDONE); dockFocus.endFocus() }
                DockMenuAction.EDIT_WIDGETS -> Unit // the controller opens Split's edit mode itself
            }
        }
        isFullscreen = true   // hide the status bar
        // Android 13+ with predictive back (the manifest opts in): Back no longer arrives as a key, it goes to the window's back callbacks.
        // Hand the window's dispatcher to ours, as ComponentActivity does, so it registers a callback exactly while something on the dock
        // (the menu, Split's edit mode) wants Back; registered after the dream's own, it is asked first. dispatchKeyEvent covers older Android.
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            onBackPressedDispatcher.setOnBackInvokedDispatcher(window.onBackInvokedDispatcher)
        }
        window.setBackgroundDrawable(ColorDrawable(AndroidColor.BLACK))
        // Fill the camera cutout's short edge too: a landscape dock on a punch-hole phone reaches the screen's own edge (0.5.0), as the in-app dock does.
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            window.attributes = window.attributes.also { it.layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES }
        }
        displayRotationDegrees = currentDisplayRotationDegrees()

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@DockDreamService)
            setViewTreeSavedStateRegistryOwner(this@DockDreamService)
            setViewTreeOnBackPressedDispatcherOwner(this@DockDreamService)
            setContent {
                CompositionLocalProvider(LocalOnBackPressedDispatcherOwner provides this@DockDreamService) {
                AuraDockTheme {
                    val shown = shownOrientation
                    if (shown == null) {
                        Box(Modifier.fillMaxSize().background(AuraDockColors.Background)) // waiting for the sensor
                    } else {
                        RotatedContent(contentRotationDegrees(shown, displayRotationDegrees)) {
                            // A long press opens the dock menu; its sheet turns with the dock and sits outside the dock's burn-in drift.
                            Box(Modifier.fillMaxSize()) {
                                DockScreen(dockData = dockData, window = window, menu = menu, onExitDock = { finish() })
                                DockMenuLayer(menu, dockData = dockData, ben = ben)
                            }
                        }
                    }
                }
                }
            }
        }
        setContentView(composeView)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        lifecycleRegistry.currentState = Lifecycle.State.STARTED
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        startOrientationGate()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        displayRotationDegrees = currentDisplayRotationDegrees() // the system rotated the window
    }

    private fun startOrientationGate() {
        val sensorManager = getSystemService(SensorManager::class.java)
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accelerometer == null) {
            Log.i(TAG, "no accelerometer, finishing")
            finish()
            return
        }
        trace = GateTrace(SystemClock.elapsedRealtime())
        finishing = false
        val registered = sensorManager.registerListener(sensorListener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        Log.i(TAG, "gate started: accelerometer registered=$registered")
        handler.postDelayed(firstReadingTimeout, FIRST_READING_TIMEOUT_MS)
    }

    private fun apply(decision: GateDecision) {
        when (decision) {
            GateDecision.Wait -> Unit
            GateDecision.Finish -> {
                if (finishing) return
                finishing = true
                Monitoring.breadcrumb("gate", "finish", "samples" to trace.sampleCount, "orientation" to (lastStable?.name ?: "none"))
                Log.i(TAG, trace.describe(SystemClock.elapsedRealtime(), "finish (not landscape)", lastStable))
                finish()
            }
            is GateDecision.Show -> {
                handler.removeCallbacks(firstReadingTimeout)
                slowDownSensor()
                displayRotationDegrees = currentDisplayRotationDegrees()
                if (shownOrientation != decision.orientation) {
                    Log.d(
                        TAG,
                        trace.describe(SystemClock.elapsedRealtime(), "show ${decision.orientation}", lastStable) +
                            "; window rotation $displayRotationDegrees, " +
                            "content turned ${contentRotationDegrees(decision.orientation, displayRotationDegrees)}"
                    )
                }
                if (shownOrientation != decision.orientation) Monitoring.breadcrumb("gate", "show", "samples" to trace.sampleCount, "orientation" to decision.orientation.name)
                shownOrientation = decision.orientation
                dockFocus.setActive(DockSource.DREAM, true) // the dock is really showing: Do Not Disturb on
                screensaverTest.onDreamShown() // the guided test: "AuraDock appeared on its own"
            }
        }
    }

    /** The decision is made; only the occasional left/right switch matters from here, so read the sensor less often. */
    private fun slowDownSensor() {
        if (sensorSlowed) return
        sensorSlowed = true
        val sensorManager = getSystemService(SensorManager::class.java) ?: return
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        sensorManager.unregisterListener(sensorListener)
        sensorManager.registerListener(sensorListener, accelerometer, SensorManager.SENSOR_DELAY_UI)
    }

    /** How far the system has rotated the window: 0, 90, 180 or 270 (Surface.ROTATION_x times 90). */
    private fun currentDisplayRotationDegrees(): Int =
        (getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: 0) * 90

    /**
     * Back as a key (Android 12 and older; 13+ uses the back callbacks set up in onAttachedToWindow): while something on the dock wants it
     * (the menu, Split's edit mode or Add sheet), it goes there and the screensaver stays; with nothing open it ends the screensaver, as before.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK && onBackPressedDispatcher.hasEnabledCallbacks()) {
            if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDreamingStopped() {
        if (::menu.isInitialized) menu.onDockHidden()
        dockFocus.setActive(DockSource.DREAM, false) // the screensaver ended: put the user's settings back
        getSystemService(SensorManager::class.java)?.unregisterListener(sensorListener)
        handler.removeCallbacks(firstReadingTimeout)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        dockFocus.setActive(DockSource.DREAM, false)
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        if (::ben.isInitialized) ben.close() // stops the mic if Ben was listening
        wake.update("dream", false, false) // lets go of the microphone
        dreamScope.cancel()
        super.onDetachedFromWindow()
    }

    private companion object {
        const val TAG = "DockDream"
        const val FIRST_READING_TIMEOUT_MS = 2000L
    }
}
