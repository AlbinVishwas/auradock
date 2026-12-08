package com.auradock.focus

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.auradock.monitoring.Monitoring
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** The lengths a focus session can be started with, from the dashboard (0.4.2). */
val FocusSessionMinutes: List<Int> = listOf(25, 50, 90)

/** The longest custom session (0.4.4): the Custom wheel stops here. */
const val MAX_FOCUS_HOURS = 8

/** The result line after a session started: "Focus on · 50 min". */
fun focusOnLine(minutes: Int): String = "Focus on · $minutes min"

/** Whole minutes left (rounded down, at least 1 while it runs), for the dashboard row: "Focus on · 32 min left". The dashboard clock ticks once a minute, so rounding up would show a fresh 50 min session as 51. */
fun focusMinutesLeft(endsAtMs: Long, nowMs: Long): Int = (((endsAtMs - nowMs).coerceAtLeast(0)) / 60_000).toInt().coerceAtLeast(1)

/**
 * Where a started focus session ends, kept on disk so it survives the app being closed and the phone restarting. Read by
 * [DockFocusController] (Do Not Disturb stays on while it runs) and written by [FocusSession].
 */
@Singleton
class FocusSessionStore @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("auradock_focus_session", Context.MODE_PRIVATE)
    private val _endsAt = MutableStateFlow(prefs.getLong(KEY_END, 0L).takeIf { it > 0L })
    val endsAt: StateFlow<Long?> = _endsAt.asStateFlow()

    /** True while a session's end is in the future. */
    fun running(nowMs: Long = System.currentTimeMillis()): Boolean = (_endsAt.value ?: 0L) > nowMs

    fun set(endsAtMs: Long?) {
        if (endsAtMs == null) prefs.edit().remove(KEY_END).apply() else prefs.edit().putLong(KEY_END, endsAtMs).apply()
        _endsAt.value = endsAtMs
    }

    private companion object { const val KEY_END = "ends_at" }
}

/**
 * A focus session started by hand from the dashboard (0.4.2): Do Not Disturb on for a set length, docked or not. The end is an alarm on
 * the same terms as task reminders (exact when allowed, otherwise the inexact fallback; no new permission), so it ends even if AuraDock
 * was closed. [start] returns whether Do Not Disturb is now on.
 */
@Singleton
class FocusSession @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: FocusSessionStore,
    private val focus: DockFocusController,
    private val dnd: DndController
) {
    val endsAt: StateFlow<Long?> = store.endsAt

    /** Whether Do Not Disturb can be changed at all (without access the existing permission card is shown instead). */
    fun hasAccess(): Boolean = dnd.hasAccess()

    fun start(minutes: Int, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (minutes !in 1..MAX_FOCUS_HOURS * 60) return false
        val end = nowMs + minutes * 60_000L
        store.set(end)
        focus.refresh()
        val on = focus.focusOn.value
        if (on) {
            schedule(end)
            FocusNotification.show(context, end, nowMs)
        } else {
            store.set(null)
        }
        Monitoring.breadcrumb("focus_session", if (on) "started" else "start_failed", "minutes" to minutes)
        return on
    }

    /** Ends focus now ("End focus" in the app or the notification, or the end alarm): see [DockFocusController.endFocus]. */
    fun end() {
        focus.endFocus()
        Monitoring.breadcrumb("focus_session", "ended")
    }

    /** After a restart or an update: set the end alarm again, or end a session whose time has passed. */
    fun restore(nowMs: Long = System.currentTimeMillis()) {
        val end = store.endsAt.value ?: return
        if (end > nowMs) {
            schedule(end)
            FocusNotification.show(context, end, nowMs)
        } else {
            end()
        }
    }

    /** The notification's minute changed: redraw it. */
    fun tick(nowMs: Long = System.currentTimeMillis()) {
        val end = store.endsAt.value ?: return FocusNotification.cancel(context)
        if (end > nowMs) FocusNotification.show(context, end, nowMs) else end()
    }

    private fun schedule(endMs: Long) {
        val am = alarms()
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        try {
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endMs, endIntent(context))
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endMs, endIntent(context))
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endMs, endIntent(context))
        }
    }

    private fun alarms() = context.getSystemService(AlarmManager::class.java)

    companion object {
        const val ACTION_END = "com.auradock.focus.SESSION_END"
        const val ACTION_STOP = "com.auradock.focus.SESSION_STOP"
        const val ACTION_TICK = "com.auradock.focus.SESSION_TICK"
        private const val REQUEST_END = 4201

        /** The session's end alarm, as it is set and cancelled. */
        fun endIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context, REQUEST_END, Intent(context, FocusSessionReceiver::class.java).setAction(ACTION_END),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
