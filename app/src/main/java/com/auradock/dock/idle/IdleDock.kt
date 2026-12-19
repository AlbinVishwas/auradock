package com.auradock.dock.idle

import androidx.annotation.StringRes
import com.auradock.R

/** "Dock when idle" (0.5.0): how long AuraDock waits, with nobody touching it, before opening the dock by itself. Off by default. */
enum class IdleDockAfter(val minutes: Int, @StringRes val labelRes: Int) {
    OFF(0, R.string.idle_dock_off),
    MIN_1(1, R.string.idle_dock_1),
    MIN_2(2, R.string.idle_dock_2),
    MIN_5(5, R.string.idle_dock_5);

    val millis: Long get() = minutes * 60_000L

    companion object {
        val default = OFF
        fun fromName(name: String?): IdleDockAfter = entries.firstOrNull { it.name == name } ?: default
    }
}

/** What the phone says about its battery. [percent] is 0 to 100. */
data class BatteryState(val percent: Int, val charging: Boolean)

/**
 * When the app opens the dock by itself, and when it gives it up. Android does not let an app start the dock from another app or the lock screen
 * without a charger (only the system's screensaver can, and only while charging), so this works only while AuraDock is open.
 */
object IdleDockRules {
    /** Below this on battery the idle dock closes and the screen is left to sleep, and it is not opened. */
    const val LOW_BATTERY_PERCENT = 20

    /** How often the watcher looks at the clock, in ms. */
    const val CHECK_EVERY_MS = 5_000L

    fun shouldEnter(
        after: IdleDockAfter,
        appOpen: Boolean,
        dockShowing: Boolean,
        heldLandscape: Boolean,
        battery: BatteryState,
        idleMillis: Long
    ): Boolean =
        after != IdleDockAfter.OFF && appOpen && !dockShowing && heldLandscape && !battery.charging &&
            battery.percent >= LOW_BATTERY_PERCENT && idleMillis >= after.millis

    /** An idle dock on battery that has run down to the limit. */
    fun shouldLeave(idleDocked: Boolean, battery: BatteryState): Boolean =
        idleDocked && !battery.charging && battery.percent < LOW_BATTERY_PERCENT
}
