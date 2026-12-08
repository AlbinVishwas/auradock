package com.auradock.ui.focus

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.auradock.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.auradock.focus.vip.MAX_VIPS
import com.auradock.focus.vip.Vip
import com.auradock.focus.vip.canAddVip
import com.auradock.ui.components.EmptyState
import com.auradock.ui.components.GlassSheet
import com.auradock.ui.components.ListRow
import com.auradock.ui.components.PrimaryButton
import com.auradock.ui.components.SecondaryButton
import com.auradock.ui.components.glass
import com.auradock.ui.settings.Explain
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.theme.AuraDockUiType

/** What the "VIPs" card shows. */
data class VipUiState(
    val vips: List<Vip> = emptyList(),
    /** Calls from them ring through Do Not Disturb while docked (on only if the permission to do it is also granted). */
    val ringThrough: Boolean = false,
    /** How many people are marked right now only because AuraDock lent the mark (normally 0 outside a dock). */
    val onLoan: Int = 0,
    /** The one-time confirmation sheet is showing. */
    val confirming: Boolean = false
)

/** What the user can do on the card. */
data class VipActions(
    val onAdd: () -> Unit = {},
    val onRemove: (Vip) -> Unit = {},
    val onToggleRingThrough: (Boolean) -> Unit = {},
    val onPutBack: () -> Unit = {},
    val onConfirm: () -> Unit = {},
    val onCancelConfirm: () -> Unit = {}
)

/**
 * "VIPs": up to five contacts, a switch for letting their calls ring through, and, if AuraDock is
 * still holding a loaned mark (after a crash, say), a button to put it back. Self-contained: it takes only [state] and [actions].
 */
@Composable
fun VipCard(state: VipUiState, actions: VipActions) {
    SettingsCard(stringResource(R.string.focus_vip_title)) {
        Explain(stringResource(R.string.focus_vip_about))
        if (state.vips.isEmpty()) EmptyState(Icons.Outlined.People, stringResource(R.string.focus_vips_empty))
        state.vips.forEach { vip -> VipRow(vip, onRemove = { actions.onRemove(vip) }) }
        val canAdd = canAddVip(state.vips)
        ListRow(
            label = stringResource(if (canAdd) R.string.focus_add_person else R.string.focus_vip_full),
            icon = Icons.Outlined.Add,
            value = "${state.vips.size} of $MAX_VIPS",
            onClick = if (canAdd) actions.onAdd else null,
            divider = true
        )
        ListRow(label = stringResource(R.string.focus_vip_switch), checked = state.ringThrough, onCheckedChange = actions.onToggleRingThrough, divider = true)
        Explain(stringResource(R.string.focus_vip_switch_about))
        if (state.onLoan > 0) {
            val restore = stringResource(R.string.focus_vip_restore)
            ListRow(label = stringResource(R.string.focus_vip_leftover), trailing = { SecondaryButton(restore, actions.onPutBack) }, divider = true)
            Explain(pluralStringResource(R.plurals.focus_vip_leftover_count, state.onLoan, state.onLoan))
        }
    }
}

/** A person: their initial and name, and a cross to take them off the list. */
@Composable
private fun VipRow(vip: Vip, onRemove: () -> Unit) {
    val name = vip.name.ifBlank { "Contact" }
    ListRow(
        label = name,
        divider = true,
        leading = {
            Box(Modifier.size(AuraDockUiDims.PersonCircle).glass(CircleShape), contentAlignment = Alignment.Center) {
                Text(name.take(1).uppercase(), style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary)
            }
        },
        trailing = {
            Box(
                Modifier.size(AuraDockSizes.touchTarget).clickable(role = Role.Button, onClick = onRemove).semantics { contentDescription = "Remove ${vip.name}" },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Outlined.Close, contentDescription = null, tint = AuraDockUi.TextTertiary, modifier = Modifier.size(AuraDockUiDims.Icon)) }
        }
    )
}

/**
 * The one-time sheet shown the first time "Let calls ring through" is turned on: says what changes in Contacts, that
 * Favourites can sync, and that everything is put back. Put it last in a Box that fills the screen ([GlassSheet] covers what is under it).
 */
@Composable
fun VipConfirmSheet(onTurnOn: () -> Unit, onCancel: () -> Unit) {
    GlassSheet(onDismiss = onCancel) {
        Text(text = stringResource(R.string.focus_vip_confirm_title), style = AuraDockUiType.Title, color = AuraDockUi.TextPrimary)
        Text(
            text = stringResource(R.string.focus_vip_confirm_body),
            style = AuraDockUiType.Body,
            color = AuraDockUi.TextSecondary
        )
        Column(verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs)) {
            PrimaryButton(text = "Turn on", onClick = onTurnOn)
            SecondaryButton(text = "Cancel", onClick = onCancel, modifier = Modifier.fillMaxWidth())
        }
    }
}
