package com.auradock.ui.screens.dashboard

import androidx.compose.ui.res.stringResource
import com.auradock.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.auradock.focus.FocusSessionMinutes
import com.auradock.ui.components.AuraCheckbox
import com.auradock.ui.components.Chip
import com.auradock.ui.components.GlassSheet
import com.auradock.ui.components.PrimaryButton
import com.auradock.ui.components.SecondaryButton
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.theme.AuraDockUiType

/** "Focus while docked?": what Dock now asks first (0.4.4). The length last used is picked already. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DockNowSheet(
    lastMinutes: Int,
    onStartFocus: (minutes: Int, dontAskAgain: Boolean) -> Unit,
    onJustDock: (dontAskAgain: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var minutes by rememberSaveable { mutableIntStateOf(lastMinutes.takeIf { it in FocusSessionMinutes } ?: FocusSessionMinutes[1]) }
    var dontAsk by rememberSaveable { mutableStateOf(false) }
    GlassSheet(onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm)) {
            Text(text = stringResource(R.string.home_focus_question), style = AuraDockUiType.Title, color = AuraDockUi.TextPrimary)
            Text(text = stringResource(R.string.home_focus_question_detail), style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm)) {
            FocusSessionMinutes.forEach { Chip(label = "$it min", selected = it == minutes, onClick = { minutes = it }) }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PrimaryButton(text = stringResource(R.string.home_focus_for, minutes), onClick = { onStartFocus(minutes, dontAsk) })
            SecondaryButton(text = "Just dock", onClick = { onJustDock(dontAsk) }, modifier = Modifier.fillMaxWidth())
        }
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = AuraDockUiDims.ButtonHeight).toggleable(value = dontAsk, role = Role.Checkbox, onValueChange = { dontAsk = it }),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd)
        ) {
            AuraCheckbox(checked = dontAsk)
            Text(text = "Don't ask again", style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary)
        }
    }
}
