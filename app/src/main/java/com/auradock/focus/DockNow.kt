package com.auradock.focus

/** "When I dock" (0.4.4): what the Dock now button does when no focus session is running. */
enum class WhenIDock(val label: String) { ASK("Ask"), ALWAYS_FOCUS("Always focus"), JUST_DOCK("Just dock") }

/**
 * What Dock now and its sheet do. The one rule: a session that is already running is continued, never replaced and never joined by a
 * second one. [dock] with withoutFocus keeps "Focus while docked" off for that dock, which is what "Just dock" means.
 */
class DockNowFlow(
    private val focusRunning: () -> Boolean,
    private val remember: (WhenIDock) -> Unit,
    private val startFocusAndDock: (minutes: Int) -> Unit,
    private val dock: (withoutFocus: Boolean) -> Unit
) {
    /** Dock now was tapped and no question is to be shown. */
    fun tap(choice: WhenIDock, lastMinutes: Int) = when {
        focusRunning() -> dock(false)
        choice == WhenIDock.ALWAYS_FOCUS -> startFocusAndDock(lastMinutes)
        choice == WhenIDock.JUST_DOCK -> dock(true)
        else -> dock(false)
    }

    /** The sheet's "Start focus". */
    fun startFocus(minutes: Int, dontAskAgain: Boolean) {
        if (dontAskAgain) remember(WhenIDock.ALWAYS_FOCUS)
        if (focusRunning()) dock(false) else startFocusAndDock(minutes)
    }

    /** The sheet's "Just dock". */
    fun justDock(dontAskAgain: Boolean) {
        if (dontAskAgain) remember(WhenIDock.JUST_DOCK)
        dock(!focusRunning())
    }
}
