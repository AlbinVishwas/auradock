package com.auradock.dock.night

/** The "Red night mode" setting. [code] is what is saved and what a breadcrumb carries. */
enum class NightMode(val code: String, val label: String) {
    AUTO("auto", "Auto"), ALWAYS("always", "Always"), OFF("off", "Off");

    companion object {
        val default = AUTO
        fun parse(stored: String?): NightMode = entries.firstOrNull { it.code == stored } ?: default
    }
}

/** Whether the dock is red: Always and Off ignore the room; Auto follows what the light sensor decided ([autoDark]). */
fun nightRedActive(mode: NightMode, autoDark: Boolean): Boolean = when (mode) {
    NightMode.ALWAYS -> true
    NightMode.OFF -> false
    NightMode.AUTO -> autoDark
}

/**
 * The room-light rule behind Auto, with hysteresis so a passing headlight or a lamp turned on for a moment does not flip the dock.
 * It turns ON once the reading has stayed under [ON_BELOW_LUX] for [HOLD_MS], and OFF once it has stayed above [OFF_ABOVE_LUX] for
 * [HOLD_MS]. A reading between the two keeps the current state and restarts the count.
 *
 * Pure: it is fed readings and the time. Light sensors report only when the light changes, so a steady dark room sends one reading;
 * [onTime] (called about once a second) lets the last reading count as still holding.
 */
class NightStateMachine {
    companion object {
        const val ON_BELOW_LUX = 3f
        const val OFF_ABOVE_LUX = 10f
        const val HOLD_MS = 10_000L
    }

    var on: Boolean = false
        private set

    private var lux: Float? = null
    private var since: Long? = null

    /** A new reading at [nowMs] (a monotonic clock). Returns whether the room now counts as dark. */
    fun onReading(lux: Float, nowMs: Long): Boolean {
        this.lux = lux
        return evaluate(nowMs)
    }

    /** Time has passed with no new reading: the last one still holds. */
    fun onTime(nowMs: Long): Boolean = evaluate(nowMs)

    /** Forgets everything (the dock left the screen, or there is no sensor). */
    fun reset() {
        on = false
        lux = null
        since = null
    }

    private fun evaluate(nowMs: Long): Boolean {
        val reading = lux ?: return on
        val wantsFlip = if (on) reading > OFF_ABOVE_LUX else reading < ON_BELOW_LUX
        if (!wantsFlip) {
            since = null
            return on
        }
        val start = since ?: nowMs.also { since = it }
        if (nowMs - start >= HOLD_MS) {
            on = !on
            since = null
        }
        return on
    }
}
