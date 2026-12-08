package com.auradock.dock.live

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.auradock.MainActivity
import com.auradock.R
import com.auradock.ui.theme.AuraDockLive
import java.util.concurrent.TimeUnit

/**
 * The timer's notifications, on two channels:
 *  - [RUNNING_CHANNEL] ("Timer", low importance, silent): the ongoing countdown with Pause/Resume and Cancel, and the quiet "Timer done" note
 *    when the dock is the one ringing;
 *  - [DONE_CHANNEL] ("Timer done", high importance, the alarm sound on the alarm stream): rings when the end comes with the dock not showing,
 *    even if the app was killed. The notification is insistent (the sound repeats) and times out after [AuraDockLive.AlarmMaxMs], the same
 *    as the dock's own alarm.
 * Nothing here carries more than the length of the timer ("25-minute timer").
 */
class TimerNotifier(private val context: Context) {
    private val manager get() = context.getSystemService(NotificationManager::class.java)

    /** Creating a channel that exists does nothing, so this is safe to repeat. */
    fun ensureChannels() {
        val running = NotificationChannel(RUNNING_CHANNEL, "Timer", NotificationManager.IMPORTANCE_LOW).apply {
            description = context.getString(R.string.dock_timer_channel_description)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        val done = NotificationChannel(DONE_CHANNEL, "Timer done", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Rings when a timer ends"
            val sound = RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            setSound(
                sound,
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            )
            enableVibration(true)
            setShowBadge(false)
        }
        manager.createNotificationChannels(listOf(running, done))
    }

    /** True if a "Timer done" notification could be heard: notifications are on and the channel has not been turned off. */
    fun canRing(): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        ensureChannels()
        return manager.getNotificationChannel(DONE_CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    /** The ongoing countdown for a RUNNING timer; a PAUSED one shows what it has left, with Resume. */
    @SuppressLint("MissingPermission") // areNotificationsEnabled() is checked in post()
    fun showOngoing(state: StoredTimerState) {
        val paused = state.phase == TimerPhase.PAUSED
        val builder = base(RUNNING_CHANNEL)
            .setContentTitle(label(state))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
        if (paused) {
            builder.setContentText("Paused · ${formatClock(state.pausedLeft)} left").setShowWhen(false)
                .addAction(0, "Resume", action(TimerReceiver.ACTION_RESUME))
        } else {
            // The system draws the countdown itself, so nothing here wakes the app each second.
            builder.setWhen(state.endAt).setShowWhen(true)
                .setUsesChronometer(true).setChronometerCountDown(true)
                .addAction(0, "Pause", action(TimerReceiver.ACTION_PAUSE))
        }
        builder.addAction(0, "Cancel", action(TimerReceiver.ACTION_CANCEL))
        post(ONGOING_ID, builder.build())
    }

    /**
     * "Timer done". [loud] is the ringing one (alarm channel, insistent); otherwise the dock is ringing and this is a quiet note in the shade.
     * Either way it has Dismiss, and swiping it away dismisses the timer.
     */
    @SuppressLint("MissingPermission") // areNotificationsEnabled() is checked in post()
    fun showDone(state: StoredTimerState, loud: Boolean) {
        val builder = base(if (loud) DONE_CHANNEL else RUNNING_CHANNEL)
            .setContentTitle("Timer done")
            .setContentText(label(state))
            .setWhen(state.endAt)
            .setShowWhen(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(if (loud) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setTimeoutAfter(AuraDockLive.AlarmMaxMs)
            .setDeleteIntent(action(TimerReceiver.ACTION_DISMISS))
            .addAction(0, "Dismiss", action(TimerReceiver.ACTION_DISMISS))
        val notification = builder.build()
        if (loud) notification.flags = notification.flags or Notification.FLAG_INSISTENT
        post(DONE_ID, notification)
    }

    fun cancelOngoing() = NotificationManagerCompat.from(context).cancel(ONGOING_ID)

    fun cancelDone() = NotificationManagerCompat.from(context).cancel(DONE_ID)

    fun cancelAll() {
        cancelOngoing()
        cancelDone()
    }

    private fun base(channel: String): NotificationCompat.Builder {
        ensureChannels()
        val open = PendingIntent.getActivity(
            context,
            REQUEST_OPEN,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_auradock)
            .setContentIntent(open) // tapping it opens the app
    }

    /** A broadcast to [TimerReceiver] (not exported, so only our own notification can send it), which works with no UI and no running app. */
    private fun action(name: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        name.hashCode(),
        Intent(context, TimerReceiver::class.java).setAction(name),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    @SuppressLint("MissingPermission") // checked just below
    private fun post(id: Int, notification: Notification) {
        val compat = NotificationManagerCompat.from(context)
        if (!compat.areNotificationsEnabled()) return // the user said no (Android 13+ permission or settings)
        compat.notify(id, notification)
    }

    private fun label(state: StoredTimerState): String {
        val minutes = TimeUnit.MILLISECONDS.toMinutes(state.totalMs).toInt()
        return context.resources.getQuantityString(R.plurals.dock_timer_length, minutes, minutes)
    }

    companion object {
        const val RUNNING_CHANNEL = "timer_running"
        const val DONE_CHANNEL = "timer_done"
        const val ONGOING_ID = 0x71A0
        const val DONE_ID = 0x71A1
        private const val REQUEST_OPEN = 0x71A2
    }
}
