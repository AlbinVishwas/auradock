package com.auradock.dock.live

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.auradock.monitoring.Monitoring
import com.auradock.permissions.canScheduleExactAlarms
import com.auradock.tasks.reminders.AlarmPlan
import com.auradock.tasks.reminders.alarmPlanAt
import com.auradock.tasks.reminders.setPlanned

/**
 * Sets and cancels the one alarm that rings when the timer ends, on the same path as the task reminders: exact when Android allows it
 * ([canScheduleExactAlarms]), the inexact `setAndAllowWhileIdle` otherwise, no new permission. AlarmManager keeps it (not AuraDock), and
 * wakes [TimerReceiver] even if the app was killed.
 */
class TimerAlarmScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    /** Sets (or replaces) the end alarm for [endAt] (epoch ms). Returns how it was set, or [AlarmPlan.None] if it was not (the time has passed, or Android refused). */
    fun schedule(endAt: Long, now: Long = System.currentTimeMillis()): AlarmPlan {
        val plan = alarmPlanAt(endAt, now, canScheduleExactAlarms(context))
        if (plan == AlarmPlan.None) {
            cancel()
            return plan
        }
        return try {
            alarmManager.setPlanned(plan) { exact -> pendingIntent(endAt, exact) }
        } catch (e: Exception) {
            // The system's alarm limit or a missing service: the timer then has no alarm (the notification and the dock still count down).
            Monitoring.nonFatal("timer.alarm_failed", "reason" to e.javaClass.simpleName)
            Log.w(TAG, "the timer's alarm could not be set", e)
            AlarmPlan.None
        }
    }

    fun cancel() {
        // FLAG_NO_CREATE: only find the alarm we already set; do not make a new one just to cancel it.
        val existing = PendingIntent.getBroadcast(context, REQUEST_END, endIntent(0L), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    /** The end time and how the alarm was set ride along: the receiver ignores an alarm that is not for the timer now saved. */
    private fun pendingIntent(endAt: Long, exact: Boolean): PendingIntent = PendingIntent.getBroadcast(
        context, REQUEST_END, endIntent(endAt).putExtra(TimerReceiver.EXTRA_EXACT, exact), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun endIntent(endAt: Long) = Intent(context, TimerReceiver::class.java)
        .setAction(TimerReceiver.ACTION_END)
        .putExtra(TimerReceiver.EXTRA_END_AT, endAt)

    private companion object {
        const val TAG = "TimerAlarm"
        const val REQUEST_END = 0x71AE
    }
}
