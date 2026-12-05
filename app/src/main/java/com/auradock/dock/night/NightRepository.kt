package com.auradock.dock.night

import android.content.Context
import android.os.SystemClock
import com.auradock.monitoring.Monitoring
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Red night mode (Build 7): the saved setting, and whether the dock is red right now.
 *
 * [mode] is saved in the app's preferences (`night_mode`, Auto by default). [nightRed] is Always, Off, or in Auto what the light sensor
 * decided ([NightStateMachine]). The sensor is listened to only between [dockShown] and the call it returns, so nothing runs while no
 * dock is on screen; with no sensor, Auto stays off. The Photos page (Build 3) reads [nightRed] to hide itself and show Clocks instead.
 *
 * Mode changes and red turning on or off leave a breadcrumb with states only.
 */
@Singleton
class NightRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val sensor: LightSensorSource
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _mode = MutableStateFlow(NightMode.parse(prefs.getString(KEY_MODE, null)))

    /** The setting: Auto, Always or Off. */
    val mode: StateFlow<NightMode> = _mode.asStateFlow()

    private val _nightRed = MutableStateFlow(nightRedActive(_mode.value, autoDark = false))

    /** True while the dock is drawn in red: the dock fades through the filter, drops the brightness, and (later) swaps Photos for Clocks. */
    val nightRed: StateFlow<Boolean> = _nightRed.asStateFlow()

    private var autoDark = false
    private var watchers = 0
    private var watching: Job? = null
    private val machine = NightStateMachine()

    private val _lux = MutableStateFlow<Float?>(null)

    /** The latest light reading while a dock shows (null until the first one, or on a phone with no light sensor). Read by the aura's gate. */
    val lux: StateFlow<Float?> = _lux.asStateFlow()

    /** Dark right now by the on-threshold, with no 10 s hold: the aura stays away from a dark room even before red night mode has switched on. */
    fun darkNow(): Boolean = _mode.value == NightMode.ALWAYS || (_lux.value?.let { it < NightStateMachine.ON_BELOW_LUX } ?: false)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** The monotonic clock the room-light rule runs on; a test can replace it. */
    internal var clock: () -> Long = { SystemClock.elapsedRealtime() }

    fun setMode(mode: NightMode) {
        if (mode == _mode.value) return
        _mode.value = mode
        prefs.edit().putString(KEY_MODE, mode.code).apply()
        Monitoring.breadcrumb("night", "mode_set", "mode" to mode.code)
        refresh()
    }

    /**
     * A dock is on screen: start listening to the light (with a sensor). Call the returned function when the dock leaves.
     * Several docks can overlap (the screensaver handing over to the app); the sensor stops when the last one is gone.
     */
    fun dockShown(): () -> Unit {
        watchers++
        if (watchers == 1) startWatching()
        var released = false
        return {
            if (!released) {
                released = true
                watchers--
                if (watchers == 0) stopWatching()
            }
        }
    }

    private fun startWatching() {
        if (!sensor.available) return
        watching = scope.launch {
            launch { sensor.readings().collect { lux -> _lux.value = lux; update(machine.onReading(lux, clock())) } }
            launch {
                while (true) {
                    delay(TICK_MS)
                    update(machine.onTime(clock()))
                }
            }
        }
    }

    private fun stopWatching() {
        watching?.cancel()
        watching = null
        machine.reset()
        update(false)
    }

    private fun update(dark: Boolean) {
        autoDark = dark
        refresh()
    }

    private fun refresh() {
        val red = nightRedActive(_mode.value, autoDark)
        if (red == _nightRed.value) return
        _nightRed.value = red
        Monitoring.breadcrumb("night", if (red) "red_on" else "red_off", "mode" to _mode.value.code)
    }

    private companion object {
        const val PREFS_NAME = "auradock_prefs"
        const val KEY_MODE = "night_mode"

        /** How often the last reading is re-checked against the 10 s hold. */
        const val TICK_MS = 1_000L
    }
}
