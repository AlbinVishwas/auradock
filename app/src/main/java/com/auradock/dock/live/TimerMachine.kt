package com.auradock.dock.live

import com.auradock.ui.theme.AuraDockLive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.cos

/** The timer's presets, in minutes: the chips on the quick timer sheet and on the Focus tab. */
val TimerPresetsMinutes = listOf(5, 10, 15, 25, 45)

/** The longest a timer may be: a day. */
const val MAX_TIMER_MINUTES = 24 * 60

enum class TimerPhase { IDLE, RUNNING, PAUSED, FINISHED }

/**
 * Everything about one timer, as plain numbers. Times are readings of an injected monotonic clock (milliseconds), so nothing here knows
 * about Android and nothing depends on a recomposition: ask the snapshot what it looks like [at] a given reading.
 *
 * [endAt] is when a RUNNING timer ends (and when a FINISHED one ended); [pausedLeft] is what a PAUSED one has left.
 */
data class TimerSnapshot(
    val phase: TimerPhase = TimerPhase.IDLE,
    val totalMs: Long = 0L,
    val endAt: Long = 0L,
    val pausedLeft: Long = 0L
) {
    /** The phase as it is [at] that reading: a RUNNING timer past its end is FINISHED, even before [TimerMachine.settle] has recorded it. */
    fun phaseAt(at: Long): TimerPhase = if (phase == TimerPhase.RUNNING && at >= endAt) TimerPhase.FINISHED else phase

    /** What is left [at] that reading, 0 to [totalMs]. */
    fun remaining(at: Long): Long = when (phaseAt(at)) {
        TimerPhase.IDLE, TimerPhase.FINISHED -> 0L
        TimerPhase.RUNNING -> (endAt - at).coerceIn(0L, totalMs)
        TimerPhase.PAUSED -> pausedLeft
    }

    /** What is left as a share of the whole, 1 (just started) to 0. */
    fun fraction(at: Long): Float = if (totalMs <= 0L) 0f else (remaining(at).toFloat() / totalMs).coerceIn(0f, 1f)

    /** True in the last [AuraDockLive.PulseWindowMs] of a running timer: the bar pulses. */
    fun inLastSeconds(at: Long): Boolean = phaseAt(at) == TimerPhase.RUNNING && remaining(at) in 1..AuraDockLive.PulseWindowMs

    /** How long ago it finished, or -1 if it has not. */
    fun sinceFinished(at: Long): Long = if (phaseAt(at) == TimerPhase.FINISHED) (at - endAt).coerceAtLeast(0L) else -1L
}

/**
 * The timer's state machine: IDLE → RUNNING ⇄ PAUSED → FINISHED → (dismissed) IDLE. It is a plain class holding a [StateFlow] of
 * [TimerSnapshot]; the clock is injected, so tests drive time by hand and the app passes `SystemClock::elapsedRealtime`.
 *
 * A running timer notices it is over lazily (the snapshot says so [TimerSnapshot.phaseAt]); [settle] records it, and tells the caller
 * whether this call was the one that did.
 */
class TimerMachine(private val clock: () -> Long) {
    private val _state = MutableStateFlow(TimerSnapshot())
    val state: StateFlow<TimerSnapshot> = _state.asStateFlow()

    val snapshot: TimerSnapshot get() = _state.value

    /** Starts (or restarts) a timer of [minutes]. Returns false for a length that is not 1 minute to a day. */
    fun start(minutes: Int): Boolean {
        if (minutes !in 1..MAX_TIMER_MINUTES) return false
        val total = minutes * 60_000L
        _state.value = TimerSnapshot(TimerPhase.RUNNING, totalMs = total, endAt = clock() + total)
        return true
    }

    /** Pauses a running timer (does nothing otherwise). If it was already over, it finishes instead. */
    fun pause() {
        if (settle()) return
        val s = _state.value
        if (s.phase != TimerPhase.RUNNING) return
        _state.value = s.copy(phase = TimerPhase.PAUSED, pausedLeft = s.remaining(clock()), endAt = 0L)
    }

    /** Resumes a paused timer from where it stopped. */
    fun resume() {
        val s = _state.value
        if (s.phase != TimerPhase.PAUSED) return
        _state.value = s.copy(phase = TimerPhase.RUNNING, endAt = clock() + s.pausedLeft, pausedLeft = 0L)
    }

    /** Puts the timer back as it was saved (after the process restarted, or the notification changed it): the times are on this machine's clock. */
    fun restore(snapshot: TimerSnapshot) {
        _state.value = snapshot
    }

    /** Cancels whatever is going on (a running, paused or finished timer) and goes back to idle. */
    fun cancel() {
        _state.value = TimerSnapshot()
    }

    /** Records that a running timer is over. Returns true only the one time it changes. */
    fun settle(): Boolean {
        val s = _state.value
        if (s.phase != TimerPhase.RUNNING || clock() < s.endAt) return false
        _state.value = s.copy(phase = TimerPhase.FINISHED)
        return true
    }
}

/** The bar's opacity in the last seconds: 1 at each whole second, [AuraDockLive.PulseMin] half way between (a smooth 1 s pulse). Outside the window: 1. */
fun pulseAlpha(remainingMs: Long): Float {
    if (remainingMs <= 0L || remainingMs > AuraDockLive.PulseWindowMs) return 1f
    val phase = (remainingMs % AuraDockLive.PulsePeriodMs).toFloat() / AuraDockLive.PulsePeriodMs // 0..1 within the second
    val wave = 0.5f - 0.5f * cos(2f * PI.toFloat() * phase) // 0 at the whole second, 1 half way
    return 1f - (1f - AuraDockLive.PulseMin) * wave
}

/** The bar's opacity [sinceFinishedMs] after the end: [AuraDockLive.FlashCount] flashes (bright, dark, bright), then it stays lit. */
fun flashAlpha(sinceFinishedMs: Long): Float {
    if (sinceFinishedMs < 0L || sinceFinishedMs >= AuraDockLive.FlashTotalMs) return 1f
    val phase = (sinceFinishedMs % AuraDockLive.FlashPeriodMs).toFloat() / AuraDockLive.FlashPeriodMs
    return 0.5f + 0.5f * cos(2f * PI.toFloat() * phase)
}

/** The time as the dock writes it: `4:05`, `25:00`, `1:05:00`. Whole seconds, rounded up (so the last second shows 0:01, and 0:00 means done). */
fun formatClock(ms: Long): String {
    val total = ((ms.coerceAtLeast(0L) + 999L) / 1000L)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

/** The focus session's bar: full at the start of each hour of the session, empty at its end, then starting over. */
fun focusFraction(elapsedMs: Long): Float {
    val into = elapsedMs.coerceAtLeast(0L) % AuraDockLive.FocusCycleMs
    return 1f - into.toFloat() / AuraDockLive.FocusCycleMs
}

/** How long until the displayed second changes, for a time that has [remainingMs] left (the text rounds up, so it changes when the remainder passes a whole second). */
fun untilNextSecond(remainingMs: Long): Long {
    val r = remainingMs % 1000L
    return if (r <= 0L) 1000L else r
}
