package com.auradock.tasks.reminders

import com.auradock.monitoring.Monitoring
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.auradock.permissions.canScheduleExactAlarms
import com.auradock.tasks.TaskDao
import com.auradock.tasks.TaskEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sets and cancels the alarm that fires when a task is due. Android's AlarmManager keeps the alarms (not
 * AuraDock), and wakes our [TaskAlarmReceiver] at the right time, even if the app is not running.
 */
@Singleton
class TaskAlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: TaskDao
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    /** Sets (or replaces) the alarm for [task], or cancels it if the task no longer needs one. */
    fun schedule(task: TaskEntity, nowMillis: Long = System.currentTimeMillis()) {
        try {
            scheduleNow(task, nowMillis)
        } catch (e: Exception) {
            // Whatever the reason (a revoked permission, the system's alarm limit, a missing service), the task has no alarm: report it.
            Monitoring.nonFatal("alarm.schedule_failed", "reason" to e.javaClass.simpleName)
            Log.w(TAG, "alarm for task ${task.id} could not be set", e)
        }
    }

    private fun scheduleNow(task: TaskEntity, nowMillis: Long) {
        val plan = alarmPlan(task, nowMillis, canScheduleExactAlarms(context))
        if (plan == AlarmPlan.None) cancel(task.id) else alarmManager.setPlanned(plan) { exact -> pendingIntent(task.id, exact) }
        Log.d(TAG, "task ${task.id}: $plan")
    }

    fun cancel(taskId: Long) {
        // FLAG_NO_CREATE: only find an alarm we already set; do not make a new one just to cancel it.
        val existing = PendingIntent.getBroadcast(
            context, taskId.toInt(), alarmIntent(taskId), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
            Log.d(TAG, "task $taskId: alarm cancelled")
        }
    }

    /** Alarms are lost when the phone restarts: set them all again from the database. */
    suspend fun rescheduleAll() {
        val now = System.currentTimeMillis()
        val pending = dao.pendingWithDue(now)
        pending.forEach { schedule(it, now) }
        Log.d(TAG, "rescheduled ${pending.size} alarm(s)")
    }

    /** [exact] rides along so the receiver can report how the alarm was set (extras do not change which alarm the intent matches). */
    private fun pendingIntent(taskId: Long, exact: Boolean): PendingIntent = PendingIntent.getBroadcast(
        context, taskId.toInt(), alarmIntent(taskId).putExtra(EXTRA_EXACT, exact), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun alarmIntent(taskId: Long) = Intent(context, TaskAlarmReceiver::class.java)
        .setAction(ACTION_TASK_DUE)
        .putExtra(EXTRA_TASK_ID, taskId)

    companion object {
        const val ACTION_TASK_DUE = "com.auradock.action.TASK_DUE"
        const val EXTRA_TASK_ID = "task_id"
        /** Whether the alarm was set as an exact one; missing (an alarm set by 0.3.4 or older) counts as inexact. */
        const val EXTRA_EXACT = "exact"
        private const val TAG = "TaskAlarms"
    }
}

/**
 * Sets the alarm for [plan] (not [AlarmPlan.None]): exact when planned, and an inexact one if Android refuses (the permission was withdrawn
 * between the check and the call). [intent] builds the PendingIntent for how it is set. Returns the plan that was actually set. Shared by the
 * task reminders and the timer's end, so both choose and fall back the same way.
 */
internal fun AlarmManager.setPlanned(plan: AlarmPlan, intent: (exact: Boolean) -> PendingIntent): AlarmPlan {
    return when (plan) {
        AlarmPlan.None -> plan
        is AlarmPlan.Exact -> try {
            setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, plan.at, intent(true))
            Monitoring.breadcrumb("alarm", "scheduled", "kind" to "exact")
            plan
        } catch (e: SecurityException) {
            Monitoring.nonFatal("alarm.exact_refused", "fallback" to "inexact")
            Monitoring.breadcrumb("alarm", "scheduled", "kind" to "inexact")
            Log.w("TaskAlarms", "exact alarm refused, using an inexact one", e)
            setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, plan.at, intent(false))
            AlarmPlan.Inexact(plan.at)
        }
        is AlarmPlan.Inexact -> {
            setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, plan.at, intent(false))
            Monitoring.breadcrumb("alarm", "scheduled", "kind" to "inexact")
            plan
        }
    }
}
