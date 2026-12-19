package com.auradock.dock.idle

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import com.auradock.dock.OrientationStabilizer
import com.auradock.dock.PhysicalOrientation
import com.auradock.dock.classifyOrientation
import kotlinx.coroutines.delay

/** The battery level and whether a charger is in, kept current while this is in composition. Read from the system's sticky battery broadcast. */
@Composable
fun rememberBatteryState(): State<BatteryState> {
    val context = LocalContext.current
    val state = remember { mutableStateOf(readBattery(context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)))) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) { state.value = readBattery(intent) }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    return state
}

internal fun readBattery(intent: Intent?): BatteryState {
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val plugged = (intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
    val percent = if (level >= 0 && scale > 0) level * 100 / scale else 100
    return BatteryState(percent, plugged || status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL)
}

/**
 * Whether the phone is held in landscape, from gravity alone: the app's own screen is locked to portrait, so the window cannot say. Listens
 * only while [enabled] (a setting is on, no charger in, the app on screen), and only for a stable reading.
 */
@Composable
fun rememberHeldLandscape(enabled: Boolean): State<Boolean> {
    val context = LocalContext.current
    val held = remember { mutableStateOf(false) }
    DisposableEffect(context, enabled) {
        if (!enabled) { held.value = false; return@DisposableEffect onDispose { } }
        val sensors = context.getSystemService(SensorManager::class.java)
        val accelerometer = sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val stabilizer = OrientationStabilizer()
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val (x, y, z) = event.values
                stabilizer.onSample(classifyOrientation(x, y, z))?.let { held.value = it.isLandscape }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (accelerometer != null) sensors.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
        onDispose { sensors?.unregisterListener(listener); held.value = false }
    }
    return held
}

/**
 * Opens the dock by itself after the chosen idle time (0.5.0), and closes it again when an idle dock on battery runs down to 20 %.
 * Nothing is read except the time of the last touch ([lastTouchMillis], on the elapsed-real-time clock), the battery and the way the phone is held;
 * nothing is stored or sent.
 */
@Composable
fun IdleDockWatcher(
    after: IdleDockAfter,
    /** The app can take the dock now: onboarding done, no prompt or preview in the way. */
    canDock: Boolean,
    dockShowing: Boolean,
    idleDocked: Boolean,
    lastTouchMillis: () -> Long,
    onEnter: () -> Unit,
    onLeave: () -> Unit
) {
    val battery by rememberBatteryState()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val landscape by rememberHeldLandscape(enabled = (after != IdleDockAfter.OFF && !battery.charging) || idleDocked)
    val enter by rememberUpdatedState(onEnter)
    val leave by rememberUpdatedState(onLeave)
    val touched by rememberUpdatedState(lastTouchMillis)
    LaunchedEffect(after, canDock, dockShowing, idleDocked, landscape, battery) {
        if (IdleDockRules.shouldLeave(idleDocked, battery)) { leave(); return@LaunchedEffect }
        if (after == IdleDockAfter.OFF || !canDock) return@LaunchedEffect
        while (true) {
            val open = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            if (IdleDockRules.shouldEnter(after, open, dockShowing, landscape, battery, SystemClock.elapsedRealtime() - touched())) { enter(); return@LaunchedEffect }
            delay(IdleDockRules.CHECK_EVERY_MS)
        }
    }
}
