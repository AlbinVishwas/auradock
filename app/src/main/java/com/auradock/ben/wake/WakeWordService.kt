package com.auradock.ben.wake

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.auradock.R
import com.auradock.monitoring.Monitoring
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * The foreground service that holds the microphone while "Hey Ben" listens (0.5.0). Android only lets an app record in the background from a foreground
 * service of type `microphone`, and the screensaver is not an activity, so this is how the dock can listen in both places. It is started only while a dock
 * is on screen and every rule in [WakeWordRules] holds, and stopped the moment one stops holding. Its notification says plainly that it is listening.
 */
@AndroidEntryPoint
class WakeWordService : Service() {
    @Inject lateinit var model: WakeWordModel
    @Inject lateinit var controller: WakeWordController
    private var listener: WakeWordListener? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!goForeground()) { Monitoring.breadcrumb("ben", "wake_fgs_refused"); controller.serviceRefused(); stopSelf(); return START_NOT_STICKY }
        if (listener == null) listener = WakeWordListener(model.dir) { controller.onHeard() }.also { it.start() }
        return START_NOT_STICKY
    }

    private fun goForeground(): Boolean {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(NotificationChannel(CHANNEL, getString(R.string.ben_wake_channel), NotificationManager.IMPORTANCE_LOW))
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_auradock)
            .setContentTitle(getString(R.string.ben_wake_notification))
            .setOngoing(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
        return try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE) else startForeground(NOTIFICATION_ID, notification)
            true
        } catch (_: Exception) {
            false // not allowed to start from where we are (Android 12+ background limits) or the microphone permission is missing
        }
    }

    override fun onDestroy() {
        listener?.stop()
        listener = null
        super.onDestroy()
    }

    private companion object {
        const val CHANNEL = "hey_ben"
        const val NOTIFICATION_ID = 41
    }
}
