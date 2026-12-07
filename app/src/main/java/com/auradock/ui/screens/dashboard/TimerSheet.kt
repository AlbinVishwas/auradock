package com.auradock.ui.screens.dashboard

import com.auradock.ui.theme.AuraDockUi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.auradock.dock.live.TimerEntry
import com.auradock.dock.menu.TIMER_INEXACT_NOTE
import com.auradock.dock.live.TimerPresetsMinutes
import com.auradock.ui.components.GlassSheet
import com.auradock.ui.components.QuietPill
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockTypography

/** The label on a preset: "25 min". */
fun timerPresetLabel(minutes: Int): String = "$minutes min"

/**
 * The dashboard's Timer sheet (Build 4): a title and the four presets ([TimerPresetsMinutes]). A pick reports its minutes through
 * [onStart] and the sheet leaves; the caller starts the timer and opens the dock. With [inexact] (the phone only allows an inexact alarm) a quiet
 * caption says the timer may ring a little late.
 */
@Composable
fun TimerSheet(onStart: (minutes: Int) -> Unit, onDismiss: () -> Unit, inexact: Boolean = false) {
    GlassSheet(onDismiss = onDismiss) {
        Text(
            text = "Timer",
            style = AuraDockTypography.SheetTitle,
            color = AuraDockUi.TextPrimary,
            modifier = Modifier.padding(top = AuraDockSpacing.xs)
        )
        Text(text = "Starts on the dock, full screen.", style = AuraDockTypography.Secondary, color = AuraDockUi.TextSecondary)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TimerPresetsMinutes.forEach { minutes -> QuietPill(text = timerPresetLabel(minutes), onClick = { onStart(minutes) }) }
        }
        if (inexact) Text(text = TIMER_INEXACT_NOTE, style = AuraDockTypography.Caption, color = AuraDockUi.TextSecondary)
    }
}

/**
 * What a preset does from the app: start the timer, and if it started, open the dock so it shows full screen ([dockNow] is "Dock now": it
 * may ask for a permission first, the timer runs meanwhile). False, and no dock, for a length the timer refuses.
 */
fun startTimerAndDock(timers: TimerEntry, minutes: Int, dockNow: () -> Unit): Boolean {
    if (!timers.start(minutes)) return false
    dockNow()
    return true
}

/** The Timer row while one is already on: bring it full screen on the dock instead of starting another. */
fun showTimerAndDock(timers: TimerEntry, dockNow: () -> Unit) {
    timers.show()
    dockNow()
}
