package com.auradock.ui.screens.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.auradock.R
import com.auradock.dock.live.quickTimerChips
import com.auradock.ui.components.Chip
import com.auradock.ui.components.GlassSheet
import com.auradock.ui.components.PrimaryButton
import com.auradock.ui.tasks.DurationWheel
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiType

/** The longest custom length the wheels offer, in hours (the timer itself allows a day). */
private const val CUSTOM_MAX_HOURS = 23

/**
 * The quick timer (0.5.0), the same on Home and on the dock: a glass sheet of chips, 5, 10, 15, 25 and 45 min and Custom, the length used
 * last first. **A chip starts the timer at once** ([onStart]), so any preset is two taps from where the user is. Custom opens the wheels with a
 * Start button (the only way that needs a third tap). With [inexact] (only an inexact end alarm is possible) a quiet line says it may ring late.
 * [onTouched] reports any touch, so the dock can keep the sheet up while it is used.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickTimerSheet(
    last: Int?,
    inexact: Boolean,
    onStart: (minutes: Int) -> Unit,
    onDismiss: () -> Unit,
    maxWidth: Dp = Dp.Unspecified,
    onTouched: () -> Unit = {}
) {
    var custom by remember { mutableStateOf(false) }
    var customMinutes by remember { mutableIntStateOf(last ?: 25) }
    val chips = remember(last) { quickTimerChips(last) }
    GlassSheet(onDismiss = onDismiss, maxWidth = maxWidth) {
        Column(
            Modifier.fillMaxWidth().pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.any { it.changedToDown() }) onTouched()
                    }
                }
            },
            verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.mdl)
        ) {
            Text(text = stringResource(R.string.quick_timer_title), style = AuraDockUiType.Title, color = AuraDockUi.TextPrimary, modifier = Modifier.padding(top = AuraDockSpacing.xs))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                // The first is the one used last: it reads as picked, and a tap on any chip starts that length.
                chips.forEachIndexed { i, minutes ->
                    Chip(label = stringResource(R.string.quick_timer_chip, minutes), selected = last != null && i == 0 && !custom, onClick = { onStart(minutes) })
                }
                Chip(label = stringResource(R.string.quick_timer_custom), selected = custom, onClick = { custom = !custom })
            }
            if (custom) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.md)) {
                    DurationWheel(customMinutes, CUSTOM_MAX_HOURS, onChange = { customMinutes = it })
                    PrimaryButton(stringResource(R.string.quick_timer_start), { onStart(customMinutes) }, enabled = customMinutes > 0)
                }
            }
            if (inexact) Text(text = stringResource(R.string.dock_timer_inexact_note), style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary)
        }
    }
}
