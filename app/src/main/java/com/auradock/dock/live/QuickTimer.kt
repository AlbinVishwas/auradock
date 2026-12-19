package com.auradock.dock.live

import android.content.Context

/**
 * The quick timer (0.5.0): a sheet of chips where one tap starts the timer. The chips are [TimerPresetsMinutes] plus "Custom"; the length used
 * last shows first, so the usual timer is always the first chip.
 */
fun quickTimerChips(last: Int?): List<Int> =
    if (last == null || last !in 1..MAX_TIMER_MINUTES) TimerPresetsMinutes else listOf(last) + TimerPresetsMinutes.filter { it != last }

/** Where the length used last is kept (a preference in the app, a fake in tests). */
interface QuickTimerMemory {
    fun minutes(): Int?
    fun remember(minutes: Int)
}

class SharedPrefsTimerMemory(context: Context) : QuickTimerMemory {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    override fun minutes(): Int? = prefs.getInt(KEY, 0).takeIf { it in 1..MAX_TIMER_MINUTES }
    override fun remember(minutes: Int) { prefs.edit().putInt(KEY, minutes).apply() }

    private companion object {
        const val FILE = "auradock_quick_timer"
        const val KEY = "last_minutes"
    }
}
