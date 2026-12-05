package com.auradock.dock.live

import android.content.Context
import android.content.SharedPreferences

/**
 * The one timer, kept in SharedPreferences (`auradock_timer`, not in the backup lists) so it outlives the process: the dock's hub, the
 * notification's actions and the alarm's receiver all read and write this. Numbers and codes only; there is no text in it. Every change goes
 * through [update], which is atomic within the process (the app has just the one).
 */
class TimerStore(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun read(): StoredTimerState? = synchronized(LOCK) { readLocked() }

    /** Replaces the saved timer with what [change] returns for it (null in, or null out, means none). Returns the new state. */
    fun update(change: (StoredTimerState?) -> StoredTimerState?): StoredTimerState? = synchronized(LOCK) {
        val next = change(readLocked())
        if (next == null) prefs.edit().clear().apply() else write(next)
        next
    }

    fun clear() {
        update { null }
    }

    private fun readLocked(): StoredTimerState? {
        val phase = prefs.getString(PHASE, null)?.let { name -> TimerPhase.entries.firstOrNull { it.name == name } } ?: return null
        if (phase == TimerPhase.IDLE) return null
        val total = prefs.getLong(TOTAL, 0L)
        if (total <= 0L) return null // not something we wrote
        return StoredTimerState(
            phase = phase,
            totalMs = total,
            endAt = prefs.getLong(END_AT, 0L),
            pausedLeft = prefs.getLong(PAUSED_LEFT, 0L),
            exact = prefs.getBoolean(EXACT, false),
            ringer = prefs.getString(RINGER, null)?.let { name -> Ringer.entries.firstOrNull { it.name == name } } ?: Ringer.NONE
        )
    }

    private fun write(s: StoredTimerState) {
        prefs.edit()
            .putString(PHASE, s.phase.name)
            .putLong(TOTAL, s.totalMs)
            .putLong(END_AT, s.endAt)
            .putLong(PAUSED_LEFT, s.pausedLeft)
            .putBoolean(EXACT, s.exact)
            .putString(RINGER, s.ringer.name)
            .apply()
    }

    companion object {
        const val FILE = "auradock_timer"
        private val LOCK = Any()
        private const val PHASE = "phase"
        private const val TOTAL = "total_ms"
        private const val END_AT = "end_at"
        private const val PAUSED_LEFT = "paused_left"
        private const val EXACT = "exact"
        private const val RINGER = "ringer"
    }
}
