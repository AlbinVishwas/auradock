package com.auradock.dock.night

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The phone's ambient light sensor (TYPE_LIGHT), in lux. Open so a test can stand in for it.
 * Listening only happens while [readings] is collected: [NightRepository] collects it while a dock is showing and no longer.
 */
@Singleton
open class LightSensorSource @Inject constructor(@ApplicationContext private val context: Context) {
    private val manager: SensorManager? by lazy { context.getSystemService(SensorManager::class.java) }
    private val sensor: Sensor? by lazy { manager?.getDefaultSensor(Sensor.TYPE_LIGHT) }

    /** False on a phone with no light sensor: Auto then stays off. */
    open val available: Boolean get() = sensor != null

    open fun readings(): Flow<Float> = callbackFlow {
        val manager = manager
        val sensor = sensor
        if (manager == null || sensor == null) {
            close()
            return@callbackFlow
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.values.isNotEmpty()) trySend(event.values[0])
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        awaitClose { manager.unregisterListener(listener) }
    }
}
