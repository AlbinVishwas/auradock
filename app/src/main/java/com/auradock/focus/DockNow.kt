package com.auradock.focus

import androidx.annotation.StringRes
import com.auradock.R

/** "Focus when docked" (0.4.4): what the Dock now button does when no focus session is running. The names are what is saved. */
enum class WhenIDock(@StringRes val labelRes: Int) {
    ASK(R.string.focus_when_docked_ask), ALWAYS_FOCUS(R.string.focus_when_docked_always), JUST_DOCK(R.string.focus_when_docked_never)
}

/**
 * The one setting since 0.4.5, from the two before it. A choice of "Always focus" or "Just dock" is kept. Otherwise it is "Always focus" only
 * if the old "Focus while docked" switch was actively turned on (the app never saved it by itself, so a saved "on" is the user's own);
 * everyone else asks (0.4.7).
 */
fun mergeWhenIDock(chosen: WhenIDock?, focusWhileDocked: Boolean?): WhenIDock = when {
    chosen == WhenIDock.ALWAYS_FOCUS || chosen == WhenIDock.JUST_DOCK -> chosen
    focusWhileDocked == true -> WhenIDock.ALWAYS_FOCUS
    else -> WhenIDock.ASK
}

/**
 * What Dock now and its sheet do. The one rule: a session that is already running is continued, never replaced and never joined by a
 * second one. [dock] with withoutFocus keeps Do Not Disturb off for that dock, which is what "Just dock" means.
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
