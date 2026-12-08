package com.auradock.ui.onboarding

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
    val title: String,
    val why: String,
    val icon: ImageVector,
    /** The sheet shown before Android's own prompt: its title and its one line. */
    val sheetTitle: String,
    val sheetLine: String,
    val trust: String = "Nothing leaves this phone.",
    /** False for the two that belong to one feature only and have no card on the Setup page. */
    val inSetup: Boolean = true
) {
    CALENDAR("Calendar", "Today's events", Icons.Outlined.CalendarToday, "See what's next", "Today's events on Home and your dock. They stay on this phone."),
    NOTIFICATION_ACCESS("Notification access", "Messages on the dock", Icons.Outlined.ChatBubbleOutline, "Show messages on the dock", "From the apps you pick. They stay on this phone."),
    DND_ACCESS("Do Not Disturb access", "Silence while docked", Icons.Outlined.DarkMode, "Let AuraDock silence your phone", "Only while you focus. Your VIPs still get through."),
    LOCATION("Location", "Local weather", Icons.Outlined.LocationOn, "Show the local weather", "Sends a rounded position to get the forecast.", trust = "Sends a rounded position."),
    POST_NOTIFICATIONS("Notifications", "Task reminders", Icons.Outlined.Notifications, "Get your reminders", "So your tasks and timer can notify you."),
    EXACT_ALARMS("Alarms and reminders", "On-time reminders", Icons.Outlined.Alarm, "Ring on time", "So your timer and reminders ring at the exact minute."),
    CONTACTS("Contacts", "Calls that ring through", Icons.Outlined.People, "Choose your VIPs", "So their calls ring through. Contacts stay on this phone."),
    SCREENSAVER("Screen saver", "Dock on its own", Icons.Outlined.BatteryChargingFull, "Dock on its own", "Choose AuraDock as your screen saver. It starts when the phone is charging, sideways, and the screen times out.", inSetup = false),
    BATTERY("unrestricted battery", "Keeps the dock open", Icons.Outlined.BatteryFull, "Keep the dock running", "Stops Android from closing AuraDock while it's docked.", inSetup = false)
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
                Text(text = permission.title, style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary)
                Text(text = permission.why, style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary)
                // The Setup page says "Nothing leaves this phone" once at the top, so its cards only add a line where that differs.
                if (!showStatus || permission == SetupPermission.LOCATION) Text(text = permission.trust, style = AuraDockUiType.Caption, color = AuraDockUi.TextTertiary)
                if (showStatus) {
                    Row(modifier = Modifier.padding(top = AuraDockSpacing.xs), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs)) {
                        if (granted) Icon(Icons.Rounded.Check, contentDescription = null, tint = AuraDockUi.TextPrimary, modifier = Modifier.size(AuraDockSizes.statusIcon))
                        Text(text = if (granted) "Allowed" else "Not allowed", style = AuraDockUiType.Caption, color = if (granted) AuraDockUi.TextPrimary else AuraDockUi.TextSecondary)
                    }
                }
            }
            when {
                showStatus && granted -> SecondaryButton("Manage", onAllow)
                granted -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs)) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = AuraDockUi.TextPrimary, modifier = Modifier.size(AuraDockSizes.statusIcon))
                    Text(text = "Allowed", style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary)
                }
                skipped -> Text(text = "Skipped", style = AuraDockUiType.Body, color = AuraDockUi.TextTertiary)
                else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SecondaryButton("Allow", onAllow)
                    if (onSkip != null) SecondaryButton("Skip", onSkip)
                }
            }
        }
    }
}
