package com.auradock.focus

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.auradock.MainActivity
import com.auradock.R

/**
 * The ongoing, silent notification of a running focus session: "Focus on · 32 min left", the system's own countdown, and "End Focus".
 * The minutes in the title are redrawn by an alarm that does not wake the phone, so they are brought up to date whenever it is awake.
 * It says nothing but the time left.
 */
object FocusNotification {
    const val CHANNEL = "focus_session"
    const val ID = 0xF0C5
    private const val REQUEST_OPEN = 0xF0C6
    private const val REQUEST_STOP = 0xF0C7
    private const val REQUEST_TICK = 0xF0C8
    private const val MINUTE_MS = 60_000L

    /** Whole minutes left, rounded up: a session just started reads its full length. */
    fun minutesLeft(endsAtMs: Long, nowMs: Long): Int = ((endsAtMs - nowMs + MINUTE_MS - 1) / MINUTE_MS).toInt().coerceAtLeast(1)

    /** Posts or redraws it for a session ending at [endsAtMs], and sets the next redraw. */
    @SuppressLint("MissingPermission") // areNotificationsEnabled() is checked first
    fun show(context: Context, endsAtMs: Long, nowMs: Long = System.currentTimeMillis()) {
        if (endsAtMs <= nowMs) return cancel(context)
        val minutes = minutesLeft(endsAtMs, nowMs)
        scheduleTick(context, endsAtMs - (minutes - 1) * MINUTE_MS, minutes)
        val compat = NotificationManagerCompat.from(context)
        if (!compat.areNotificationsEnabled()) return
        val channel = NotificationChannel(CHANNEL, context.getString(R.string.focus_channel_name), NotificationManager.IMPORTANCE_LOW).apply {
            description = context.getString(R.string.focus_channel_description)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val open = PendingIntent.getActivity(
            context, REQUEST_OPEN,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_auradock)
            .setContentTitle(context.getString(R.string.focus_notification_title, minutes))
            .setContentIntent(open)
            .setGroup(CHANNEL) // its own group, or Android bundles it with the other silent ones and "End Focus" is a tap further away
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setWhen(endsAtMs).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true)
            .setTimeoutAfter(endsAtMs - nowMs)
            .addAction(0, context.getString(R.string.focus_end), broadcast(context, REQUEST_STOP, FocusSession.ACTION_STOP))
            .build()
        compat.notify(ID, notification)
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(broadcast(context, REQUEST_TICK, FocusSession.ACTION_TICK))
        NotificationManagerCompat.from(context).cancel(ID)
    }

    private fun scheduleTick(context: Context, atMs: Long, minutes: Int) {
        if (minutes <= 1) return // the next change is the end itself
        val alarms = context.getSystemService(AlarmManager::class.java)
        val tick = broadcast(context, REQUEST_TICK, FocusSession.ACTION_TICK)
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
        try {
            if (exact) alarms.setExact(AlarmManager.RTC, atMs, tick) else alarms.set(AlarmManager.RTC, atMs, tick)
        } catch (_: SecurityException) {
            alarms.set(AlarmManager.RTC, atMs, tick)
        }
    }

    private fun broadcast(context: Context, request: Int, action: String): PendingIntent = PendingIntent.getBroadcast(
        context, request, Intent(context, FocusSessionReceiver::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}
