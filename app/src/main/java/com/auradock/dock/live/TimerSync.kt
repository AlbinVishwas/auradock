package com.auradock.dock.live

/** What a timer is, as saved on the phone. The times are wall-clock milliseconds (the monotonic clock starts again after a restart). */
data class StoredTimerState(
    /** RUNNING, PAUSED or FINISHED (an idle timer is not stored at all). */
    val phase: TimerPhase,
    val totalMs: Long,
    /** When it ends (RUNNING) or ended (FINISHED): epoch milliseconds. 0 while PAUSED. */
    val endAt: Long = 0L,
    /** What a PAUSED timer has left. */
    val pausedLeft: Long = 0L,
    /** How the end alarm was set: exact, or inexact (it can be a few minutes late). */
    val exact: Boolean = false,
    /** Who rings at the end: see [Ringer]. */
    val ringer: Ringer = Ringer.NONE
)

/**
 * Who makes the noise when a timer ends. Decided once, by whoever notices the end first, and kept with the timer so the other stays quiet:
 *  - [APP]: the dock is on screen (or notifications are off) in a live process, so the in-app ringtone rings and the notification is silent;
 *  - [NOTIFICATION]: anything else (the process was killed, or the dock is not showing): the "Timer done" notification rings, and the in-app ringtone stays off;
 *  - [NONE]: not decided yet, or it ended while nobody was there to ring.
 */
enum class Ringer { NONE, APP, NOTIFICATION }

/** A saved timer in the hub's terms: how much is left (negative once it is over: minus how long ago). */
data class StoredTimer(val phase: TimerPhase, val totalMs: Long, val leftMs: Long)

/**
 * What the hub needs from the saved side of the timer (the persisted state, the end alarm and the notifications), in durations only so the hub
 * keeps its monotonic clock. The hub tells it what the user did; [load] reads back what the notification actions or the alarm did without it.
 */
interface TimerSync {
    /** True if only an inexact alarm can be set (Android 12+ without the exact alarms permission): the end can be a few minutes late. */
    val inexactOnly: Boolean

    fun started(totalMs: Long)
    fun paused(leftMs: Long)
    fun resumed(leftMs: Long)
    fun cancelled()

    /** The end was reached in this process. Returns who rings (see [Ringer]); [onScreen] is whether the dock is showing now. */
    fun finished(onScreen: Boolean): Ringer

    /** The saved timer now, or null if there is none (it was cancelled, dismissed or has long been over). */
    fun load(): StoredTimer?
}
