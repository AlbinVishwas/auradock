package com.auradock.ui.onboarding

import com.auradock.R
import androidx.compose.ui.res.stringResource
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryFull
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.auradock.ui.components.GlassCard
import com.auradock.ui.components.SecondaryButton
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiType

/** Everything AuraDock can ask the user for, each with the one-line reason shown on its card (handoff v1 wording). */
enum class SetupPermission(
    @StringRes val title: Int,
    @StringRes val why: Int,
    val icon: ImageVector,
    /** The sheet shown before Android's own prompt: its title and its one line. */
    @StringRes val sheetTitle: Int,
    @StringRes val sheetLine: Int,
    /** False for the two that belong to one feature only and have no card on the Setup page. */
    val inSetup: Boolean = true
) {
    CALENDAR(R.string.onb_perm_calendar_title, R.string.onb_perm_calendar_why, Icons.Outlined.CalendarToday, R.string.onb_perm_calendar_sheet_title, R.string.onb_perm_calendar_sheet_line),
    NOTIFICATION_ACCESS(R.string.onb_perm_messages_title, R.string.onb_perm_messages_why, Icons.Outlined.ChatBubbleOutline, R.string.onb_perm_messages_sheet_title, R.string.onb_perm_messages_sheet_line),
    DND_ACCESS(R.string.onb_perm_dnd_title, R.string.onb_perm_dnd_why, Icons.Outlined.DarkMode, R.string.onb_perm_dnd_sheet_title, R.string.onb_perm_dnd_sheet_line),
    LOCATION(R.string.onb_perm_location_title, R.string.onb_perm_location_why, Icons.Outlined.LocationOn, R.string.onb_perm_location_sheet_title, R.string.onb_perm_location_sheet_line),
    POST_NOTIFICATIONS(R.string.onb_perm_notifications_title, R.string.onb_perm_notifications_why, Icons.Outlined.Notifications, R.string.onb_reminder_title, R.string.onb_reminder_line),
    EXACT_ALARMS(R.string.onb_perm_alarms_title, R.string.onb_perm_alarms_why, Icons.Outlined.Alarm, R.string.onb_perm_alarms_sheet_title, R.string.onb_perm_alarms_sheet_line),
    CONTACTS(R.string.onb_perm_contacts_title, R.string.onb_perm_contacts_why, Icons.Outlined.People, R.string.onb_perm_contacts_sheet_title, R.string.onb_perm_contacts_sheet_line),
    SCREENSAVER(R.string.onb_perm_screensaver_title, R.string.onb_perm_screensaver_why, Icons.Outlined.BatteryChargingFull, R.string.onb_perm_screensaver_sheet_title, R.string.onb_perm_screensaver_sheet_line, inSetup = false),
    BATTERY(R.string.onb_perm_battery_title, R.string.onb_perm_battery_why, Icons.Outlined.BatteryFull, R.string.onb_perm_battery_sheet_title, R.string.onb_perm_battery_sheet_line, inSetup = false)
}

/**
 * The permission row from the handoff: an icon tile, the title and a one-line reason, then either "Skip" and an Allow pill,
 * or, once allowed, a round check and the word "Allowed". [onSkip] is null where there is nothing to skip (the Setup page).
 */
@Composable
fun PermissionCard(
    permission: SetupPermission,
    granted: Boolean,
    onAllow: () -> Unit,
    modifier: Modifier = Modifier,
    onSkip: (() -> Unit)? = null,
    skipped: Boolean = false,
    /** The Setup page's version: a status line under the reason, and "Manage" instead of the round check once allowed. */
    showStatus: Boolean = false
) {
    GlassCard(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd)) {
            GlassIcon(permission.icon)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(permission.title), style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary)
                // The Setup page's cards carry the title and status only; the walkthrough keeps the one-line reason.
                if (!showStatus) Text(text = stringResource(permission.why), style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary)
                if (showStatus) {
                    Row(modifier = Modifier.padding(top = AuraDockSpacing.xs), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs)) {
                        if (granted) Icon(Icons.Rounded.Check, contentDescription = null, tint = AuraDockUi.Accent, modifier = Modifier.size(AuraDockSizes.statusIcon))
                        Text(text = stringResource(if (granted) R.string.onb_allowed else R.string.onb_not_allowed), style = AuraDockUiType.Caption, color = if (granted) AuraDockUi.TextPrimary else AuraDockUi.TextSecondary)
                    }
                }
            }
            when {
                showStatus && granted -> SecondaryButton(stringResource(R.string.onb_manage), onAllow)
                granted -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs)) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = AuraDockUi.Accent, modifier = Modifier.size(AuraDockSizes.statusIcon))
                    Text(text = stringResource(R.string.onb_allowed), style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary)
                }
                skipped -> Text(text = stringResource(R.string.onb_skipped), style = AuraDockUiType.Body, color = AuraDockUi.TextTertiary)
                else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SecondaryButton(stringResource(R.string.onb_allow), onAllow)
                    if (onSkip != null) SecondaryButton(stringResource(R.string.onb_skip), onSkip)
                }
            }
        }
    }
}
