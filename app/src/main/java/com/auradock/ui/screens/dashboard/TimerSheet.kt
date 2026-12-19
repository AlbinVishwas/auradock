package com.auradock.ui.screens.dashboard

import com.auradock.R
import androidx.compose.ui.res.stringResource
import com.auradock.ui.theme.AuraDockUi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.auradock.dock.live.TimerEntry
import com.auradock.dock.live.TimerPresetsMinutes
import com.auradock.ui.components.GlassSheet
import com.auradock.ui.components.QuietPill
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockTypography

/** The label on a preset: "25 min". */
fun timerPresetLabel(minutes: Int): String = "$minutes min"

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
