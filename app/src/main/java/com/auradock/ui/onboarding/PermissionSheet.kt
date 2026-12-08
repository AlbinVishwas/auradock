package com.auradock.ui.onboarding

import com.auradock.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import com.auradock.ui.components.GlassCard
import com.auradock.ui.components.GlassSheet
import com.auradock.ui.components.ListRow
import com.auradock.ui.components.PrimaryButton
import com.auradock.ui.components.SecondaryButton
import com.auradock.ui.components.glass
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.theme.AuraDockUiType

/**
 * Shown before Android's own prompt or settings page, at the moment a feature first needs [permission]. "Continue" goes on to Android,
 * "Not now" closes it. Put it last in a Box that fills the screen.
 */
@Composable
fun PermissionSheet(permission: SetupPermission, onAllow: () -> Unit, onSkip: () -> Unit) {
    GlassSheet(onDismiss = onSkip) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.md)) {
            GlassIcon(permission.icon)
            Text(stringResource(permission.sheetTitle), style = AuraDockUiType.Title, color = AuraDockUi.TextPrimary, textAlign = TextAlign.Center)
            Text(stringResource(permission.sheetLine), style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary, textAlign = TextAlign.Center)
            PrimaryButton(stringResource(R.string.onb_continue), onAllow)
            SecondaryButton(stringResource(R.string.onb_not_now), onSkip)
        }
    }
}

/** A line icon in a small glass circle. */
@Composable
internal fun GlassIcon(icon: ImageVector) {
    Box(Modifier.size(AuraDockUiDims.IconCircle).glass(CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = AuraDockUi.AccentLight, modifier = Modifier.size(AuraDockUiDims.Icon))
    }
}

/** A refused permission, where its feature lives: "Turn on" opens Android's screen for it. Never a dialog. */
@Composable
fun PermissionRow(permission: SetupPermission, onTurnOn: () -> Unit) {
    ListRow(
        label = stringResource(
            R.string.onb_needs_permission,
            stringResource(if (permission == SetupPermission.NOTIFICATION_ACCESS) R.string.onb_needs_name_notification_access else permission.title)
        ),
        icon = permission.icon,
        trailing = { SecondaryButton(stringResource(R.string.onb_turn_on), onTurnOn) }
    )
}

/** The refused permissions of one screen, in a glass card; nothing when there are none. */
@Composable
fun PermissionRows(permissions: List<SetupPermission>, onTurnOn: (SetupPermission) -> Unit) {
    if (permissions.isEmpty()) return
    GlassCard(Modifier.fillMaxWidth()) {
        Column { permissions.forEach { permission -> PermissionRow(permission) { onTurnOn(permission) } } }
    }
}
