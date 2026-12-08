package com.auradock.ui.screens.dashboard

import androidx.compose.ui.res.stringResource
import com.auradock.R
import com.auradock.ui.theme.AuraDockUi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.auradock.focus.FocusSessionMinutes
import com.auradock.focus.focusMinutesLeft
import com.auradock.ui.components.GlassSheet
import com.auradock.ui.components.QuietPill
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockTypography

/** The minutes left for the Focus row, or null when no session is running. */
fun focusRowMinutes(endsAtMs: Long?, nowMs: Long): Int? =
    if (endsAtMs != null && endsAtMs > nowMs) focusMinutesLeft(endsAtMs, nowMs) else null

/** The Focus row's words: "Start Focus", or "Focus · 32 min left" while a session runs. */
@Composable
fun focusRowText(endsAtMs: Long?, nowMs: Long): String =
    focusRowMinutes(endsAtMs, nowMs)?.let { stringResource(R.string.home_focus_left, it) } ?: stringResource(R.string.home_start_focus)

/**
 * The dashboard's Focus sheet (0.4.2): Do Not Disturb for a set time. With no session, the lengths ([FocusSessionMinutes]); a pick reports its
 * minutes through [onStart] and the sheet leaves (the aura plays while Do Not Disturb comes on). With one running, how long is left and End.
 */
@Composable
fun FocusSheet(endsAtMs: Long?, nowMs: Long, onStart: (minutes: Int) -> Unit, onEnd: () -> Unit, onDismiss: () -> Unit) {
    val running = endsAtMs != null && endsAtMs > nowMs
    GlassSheet(onDismiss = onDismiss) {
        Text(
            text = "Focus",
            style = AuraDockTypography.SheetTitle,
            color = AuraDockUi.TextPrimary,
            modifier = Modifier.padding(top = AuraDockSpacing.xs)
        )
        if (running) {
            Text(text = focusRowText(endsAtMs, nowMs), style = AuraDockTypography.Secondary, color = AuraDockUi.TextSecondary)
            QuietPill(text = stringResource(R.string.home_end_focus), onClick = onEnd)
        } else {
            Text(text = "VIPs still ring.", style = AuraDockTypography.Secondary, color = AuraDockUi.TextSecondary)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd)) {
                FocusSessionMinutes.forEach { minutes -> QuietPill(text = timerPresetLabel(minutes), onClick = { onStart(minutes) }) }
            }
        }
    }
}
