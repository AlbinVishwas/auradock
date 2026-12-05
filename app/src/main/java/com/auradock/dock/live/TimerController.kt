package com.auradock.dock.live

import android.content.Context
import android.util.Log
import com.auradock.monitoring.Monitoring
import com.auradock.permissions.canScheduleExactAlarms
import com.auradock.tasks.reminders.AlarmPlan
import com.auradock.ui.theme.AuraDockLive

/**
 * The saved side of the timer: it keeps [TimerStore], the end alarm ([TimerAlarmScheduler]) and the notifications ([TimerNotifier]) in step.
 * Nothing here needs the UI or a running hub, so [TimerReceiver] builds one from the context alone, even in a fresh process, and the hub
 * uses the same one through [TimerSync].
 *
 * Decisions (docs/DECISIONS.md style, one line each):
 *  - The alarm is an end time in wall-clock milliseconds, set with the task reminders' rules (exact when allowed, else inexact).
 *  - Pause and cancel remove the alarm; resume sets it again for the time left.
 *  - One ringer: whoever notices the end first decides ([Ringer]); see [finish].
 *  - A timer that is over by more than [AuraDockLive.AlarmMaxMs] is cleared without a sound: nobody wants a timer that rings a minute late.
 */
class TimerController(
    context: Context,
    private val wall: () -> Long = System::currentTimeMillis,
    private val store: TimerStore = TimerStore(context),
    private val scheduler: TimerAlarmScheduler = TimerAlarmScheduler(context),
    private val notifier: TimerNotifier = TimerNotifier(context),
    private val exactAllowed: () -> Boolean = { canScheduleExactAlarms(context) }
) : TimerSync {

    override val inexactOnly: Boolean get() = !exactAllowed()

    override fun started(totalMs: Long) {
        val now = wall()
        val end = now + totalMs
        val kind = scheduler.schedule(end, now)
        val state = StoredTimerState(TimerPhase.RUNNING, totalMs, endAt = end, exact = kind is AlarmPlan.Exact)
        store.update { state }
        notifier.cancelDone()
        notifier.showOngoing(state)
        Monitoring.breadcrumb("timer", "started", "exact" to state.exact)
    }

    /** Pauses a RUNNING timer with [leftMs] left (or what the saved end says, if not given). The alarm is removed. */
    override fun paused(leftMs: Long) {
        val next = store.update { s ->
            if (s?.phase != TimerPhase.RUNNING) s else s.copy(phase = TimerPhase.PAUSED, pausedLeft = leftMs.coerceAtLeast(0L), endAt = 0L)
        }
        scheduler.cancel()
        if (next?.phase == TimerPhase.PAUSED) notifier.showOngoing(next)
        Monitoring.breadcrumb("timer", "paused")
    }

    /** The notification's Pause: the time left is read from the saved end. Ignored if the end has already come (the alarm is about to ring). */
    fun pause() {
        val s = store.read() ?: return
        if (s.phase != TimerPhase.RUNNING) return
        val left = s.endAt - wall()
        if (left <= 0L) return
        paused(left)
    }

    override fun resumed(leftMs: Long) {
        val now = wall()
        val end = now + leftMs
        val kind = scheduler.schedule(end, now)
        val next = store.update { s ->
            if (s?.phase != TimerPhase.PAUSED) s else s.copy(phase = TimerPhase.RUNNING, endAt = end, pausedLeft = 0L, exact = kind is AlarmPlan.Exact)
        }
        if (next?.phase == TimerPhase.RUNNING) notifier.showOngoing(next) else scheduler.cancel()
        Monitoring.breadcrumb("timer", "resumed")
    }

    /** The notification's Resume: continues from what the paused timer has left. */
    fun resume() {
        val s = store.read() ?: return
        if (s.phase == TimerPhase.PAUSED) resumed(s.pausedLeft)
    }

    /** Cancel and Dismiss: the timer, its alarm and both notifications go. */
    override fun cancelled() {
        store.clear()
        scheduler.cancel()
        notifier.cancelAll()
    }

    /**
     * The alarm for a timer that ended at [endAt] went off. Does nothing if that is not the timer now saved (it was paused, cancelled or
     * replaced since). [appAlive] is whether the dock's hub exists in this process, [onScreen] whether the dock is showing. Returns who rings.
     */
    fun alarmFired(endAt: Long, appAlive: Boolean, onScreen: Boolean): Ringer {
        val s = store.read()
        if (s == null || s.phase != TimerPhase.RUNNING || s.endAt != endAt) {
            Log.d(TAG, "an alarm for a timer that is no longer running: ignored")
            return Ringer.NONE
        }
        return finish(appAlive, onScreen)
    }

    override fun finished(onScreen: Boolean): Ringer = finish(appAlive = true, onScreen = onScreen)

    /**
     * Records that the timer is over and says so. Who rings is decided here, once, and kept in the store:
     *  - the dock wins when it is on screen (or notifications cannot ring) in a live process: it flashes and rings the ringtone, and the
     *    notification is a silent note, so the two never play together;
     *  - otherwise the notification wins: it rings (the alarm sound, repeating) and the dock, if it is opened meanwhile, stays quiet.
     * Calling it again for a timer that is already over changes nothing and returns the decision already made.
     */
    private fun finish(appAlive: Boolean, onScreen: Boolean): Ringer {
        var decided: StoredTimerState? = null
        var first = false
        store.update { s ->
            when {
                s == null -> null
                s.phase == TimerPhase.FINISHED -> s.also { decided = it }
                s.phase == TimerPhase.RUNNING -> {
                    val ringer = if (appAlive && (onScreen || !notifier.canRing())) Ringer.APP else Ringer.NOTIFICATION
                    first = true
                    s.copy(phase = TimerPhase.FINISHED, ringer = ringer).also { decided = it }
                }
                else -> s
            }
        }
        val state = decided ?: return Ringer.NONE
        if (first) {
            scheduler.cancel()
            notifier.cancelOngoing()
            notifier.showDone(state, loud = state.ringer == Ringer.NOTIFICATION)
            Monitoring.breadcrumb("timer", "finished", "ringer" to state.ringer.name.lowercase(), "exact" to state.exact)
        }
        return state.ringer
    }

    override fun load(): StoredTimer? {
        val s = store.read() ?: return null
        val now = wall()
        return when (s.phase) {
            TimerPhase.RUNNING -> StoredTimer(TimerPhase.RUNNING, s.totalMs, s.endAt - now)
            TimerPhase.PAUSED -> StoredTimer(TimerPhase.PAUSED, s.totalMs, s.pausedLeft)
            TimerPhase.FINISHED -> if (now - s.endAt > AuraDockLive.AlarmMaxMs) {
                cancelled()
                null
            } else {
                StoredTimer(TimerPhase.FINISHED, s.totalMs, s.endAt - now)
            }
            TimerPhase.IDLE -> null
        }
    }

    /**
     * Puts everything right with what is saved, after something may have lost it. [boot]: the phone restarted, so the alarm and the notification
     * are gone; otherwise the app process is starting (an alarm that went off with no one there is already done by the receiver).
     *  - RUNNING with time left: the alarm is set again and the countdown notification posted again.
     *  - RUNNING but over: on a restart it is cleared without a sound (a "done" that rings after the phone has been off is noise); otherwise
     *    (the alarm was lost, for instance by a force stop) it ends now if it ended less than [AuraDockLive.AlarmMaxMs] ago, else it is cleared.
     *  - PAUSED: the notification is posted again.
     *  - FINISHED: cleared on a restart, or once it is older than [AuraDockLive.AlarmMaxMs].
     */
    fun reconcile(boot: Boolean) {
        val s = store.read() ?: return
        val now = wall()
        when (s.phase) {
            TimerPhase.RUNNING -> {
                val left = s.endAt - now
                when {
                    left > 0L -> {
                        val kind = scheduler.schedule(s.endAt, now)
                        val next = store.update { cur -> cur?.copy(exact = kind is AlarmPlan.Exact) } ?: return
                        notifier.showOngoing(next)
                    }
                    !boot && -left <= AuraDockLive.AlarmMaxMs -> finish(appAlive = false, onScreen = false)
                    else -> cancelled()
                }
                Monitoring.breadcrumb("timer", if (boot) "reconciled_boot" else "reconciled")
            }
            TimerPhase.PAUSED -> notifier.showOngoing(s)
            TimerPhase.FINISHED -> if (boot || now - s.endAt > AuraDockLive.AlarmMaxMs) cancelled()
            TimerPhase.IDLE -> Unit
        }
    }

    private companion object {
        const val TAG = "TimerController"
    }
}
