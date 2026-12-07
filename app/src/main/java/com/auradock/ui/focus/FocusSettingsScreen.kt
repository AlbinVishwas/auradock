package com.auradock.ui.focus

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.auradock.dock.night.NightMode
import com.auradock.focus.AppEntry
import com.auradock.focus.MAX_PICKED_APPS
import com.auradock.focus.WhenIDock
import com.auradock.focus.canToggle
import com.auradock.sessions.WeeklyFocus
import com.auradock.ui.components.AuraCheckbox
import com.auradock.ui.components.BackArrow
import com.auradock.ui.components.EmptyState
import com.auradock.ui.components.GlassCard
import com.auradock.ui.components.GlassTextField
import com.auradock.ui.components.HideNav
import com.auradock.ui.components.ListRow
import com.auradock.ui.components.PrimaryButton
import com.auradock.ui.onboarding.PermissionRow
import com.auradock.ui.onboarding.SetupPermission
import com.auradock.ui.settings.Explain
import com.auradock.ui.settings.SettingsPage
import com.auradock.ui.theme.AuraDockGallery
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockRadii
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.theme.AuraDockUiType
import com.auradock.ui.theme.LocalNavSpace
import com.auradock.ui.theme.fromScreenBottom
import com.auradock.ui.theme.fromScreenTop

/** Everything the Focus tab and its Focus settings page show. */
data class FocusSettingsUiState(
    val focusWhileDocked: Boolean,
    val hasDndAccess: Boolean,
    val hasNotificationAccess: Boolean,
    /** Null while the app list is still loading. */
    val apps: List<AppEntry>?,
    val pickedApps: List<String>,
    val showMessageText: Boolean,
    val dockFromAnywhere: Boolean,
    val overlayGranted: Boolean,
    val vip: VipUiState = VipUiState(),
    /** "Red night mode" (Build 7): Auto, Always or Off. */
    val nightMode: NightMode = NightMode.default,
    /** Open Now playing full screen when music starts while docked (off by default). */
    val nowPlayingAutoOpen: Boolean = false,
    val nowMillis: Long = 0L,
    /** Focus time over the last seven days; null while it loads. */
    val weeklyFocus: WeeklyFocus? = null,
    val whenIDock: WhenIDock = WhenIDock.ASK,
    val focusSessionEndsAt: Long? = null,
    /** A timer is on (running, paused or finished): the Timer row opens it instead of offering presets. */
    val timerRunning: Boolean = false,
    val exactAlarmsAllowed: Boolean = true,
    /** The length of the last focus session started: offered first, and the running session's whole. */
    val lastFocusMinutes: Int = 50,
    /** Asked about and still not allowed. */
    val refused: Set<SetupPermission> = emptySet()
)

/** What the user can do in Focus settings. */
data class FocusSettingsActions(
    val onToggleFocus: (Boolean) -> Unit = {},
    val onOpenDndSettings: () -> Unit = {},
    val onOpenNotificationAccess: () -> Unit = {},
    val onToggleApp: (String) -> Unit = {},
    val onToggleMessageText: (Boolean) -> Unit = {},
    val onToggleNowPlayingAutoOpen: (Boolean) -> Unit = {},
    val onToggleDockFromAnywhere: (Boolean) -> Unit = {},
    val onAllowOverlay: () -> Unit = {},
    val onNightMode: (NightMode) -> Unit = {},
    val onWhenIDock: (WhenIDock) -> Unit = {},
    val onStartFocus: (minutes: Int) -> Unit = {},
    val onEndFocus: () -> Unit = {},
    val onStartTimer: (minutes: Int) -> Unit = {},
    val onShowTimer: () -> Unit = {},
    val vip: VipActions = VipActions(),
    val onTurnOn: (SetupPermission) -> Unit = {},
    /** Loads an app's icon; null (no icon) is fine, the row then shows a blank. */
    val loadIcon: suspend (String) -> ImageBitmap? = { null }
)

/** Settings, Focus (also opened from the Focus tab): what Dock now does, Do Not Disturb while docked, and the people who ring through. */
@Composable
fun FocusSettingsScreen(state: FocusSettingsUiState, actions: FocusSettingsActions, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize()) {
        SettingsPage("Focus") {
            SettingsCard("When I dock") {
                Explain("What Dock now does when no focus session is running.")
                WhenIDock.entries.forEachIndexed { i, option -> ChoiceRow(option.label, option == state.whenIDock, divider = i > 0) { actions.onWhenIDock(option) } }
            }
            SettingsCard {
                ListRow(label = "Focus while docked", checked = state.focusWhileDocked, onCheckedChange = actions.onToggleFocus)
                Explain("Do Not Disturb turns on when you dock. Your Favourites and the people below can still call.")
                if (!state.hasDndAccess) PermissionRow(SetupPermission.DND_ACCESS, actions.onOpenDndSettings)
            }
            VipCard(state.vip, actions.vip)
        }
        if (state.vip.confirming) VipConfirmSheet(onTurnOn = actions.vip.onConfirm, onCancel = actions.vip.onCancelConfirm)
    }
}

/** Settings, Notifications: the apps shown on the dock and whether their message text is. Stateless apart from whether the app picker shows. */
@Composable
fun NotificationSettingsScreen(state: FocusSettingsUiState, actions: FocusSettingsActions, modifier: Modifier = Modifier) {
    var picking by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = picking) { picking = false }
    Box(modifier.fillMaxSize()) {
        if (picking) {
            HideNav()
            CompositionLocalProvider(LocalNavSpace provides AuraDockSizes.none) { AppPicker(state, actions, onDone = { picking = false }, modifier = Modifier) }
        } else SettingsPage("Notifications") {
            SettingsCard("Show on dock") {
                Explain("Their notifications appear on your dock. Android keeps them silent during Focus; calls from your Favourites still ring.")
                state.apps.orEmpty().filter { it.packageName in state.pickedApps }.forEach { app ->
                    ListRow(label = app.label, leading = { AppTile(app, actions.loadIcon) }, divider = true)
                }
                ListRow(label = "Choose apps", icon = Icons.Outlined.Apps, value = "${state.pickedApps.size} of $MAX_PICKED_APPS", onClick = { picking = true }, divider = true)
                if (!state.hasNotificationAccess) PermissionRow(SetupPermission.NOTIFICATION_ACCESS, actions.onOpenNotificationAccess)
            }
            SettingsCard {
                ListRow(label = "Show message text on dock", checked = state.showMessageText, onCheckedChange = actions.onToggleMessageText)
                Explain("Off by default. The dock shows only the app and sender, for privacy.")
            }
        }
    }
}

/** One of a few choices: a tick on the chosen one. */
@Composable
internal fun ChoiceRow(label: String, chosen: Boolean, divider: Boolean, onClick: () -> Unit) {
    ListRow(
        label = label,
        modifier = Modifier.semantics { selected = chosen },
        onClick = onClick,
        divider = divider,
        trailing = {
            if (chosen) Icon(Icons.Outlined.Check, contentDescription = null, tint = AuraDockUi.AccentLight, modifier = Modifier.size(AuraDockUiDims.Icon))
        }
    )
}

/** The app's icon, or while it loads (or without one) its first letter on a quiet tile. */
@Composable
private fun AppTile(app: AppEntry, loadIcon: suspend (String) -> ImageBitmap?) {
    val icon by produceState<ImageBitmap?>(initialValue = null, app.packageName) { value = loadIcon(app.packageName) }
    val image = icon
    val shape = RoundedCornerShape(AuraDockRadii.iconTile)
    if (image != null) {
        Image(bitmap = image, contentDescription = null, modifier = Modifier.size(AuraDockSizes.iconDisc).clip(shape))
    } else {
        Box(Modifier.size(AuraDockSizes.iconDisc).clip(shape).background(AuraDockUi.Hairline), contentAlignment = Alignment.Center) {
            Text(text = app.label.take(1).uppercase(), style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary)
        }
    }
}

/**
 * Choose up to three apps: a search field, a row per app with a tick, and Done. At the limit the rows that are not picked dim and cannot be
 * tapped; untick one to swap.
 */
@Composable
internal fun AppPicker(state: FocusSettingsUiState, actions: FocusSettingsActions, onDone: () -> Unit, modifier: Modifier) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = state.apps?.filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) }
    val atLimit = state.pickedApps.size >= MAX_PICKED_APPS
    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(start = AuraDockUiDims.Margin, end = AuraDockUiDims.Margin, top = fromScreenTop(AuraDockSpacing.xxl), bottom = fromScreenBottom(AuraDockSpacing.lg)),
        verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd)
    ) {
        BackArrow(onBack = onDone)
        Column {
            Text(text = "Choose apps", color = AuraDockUi.TextPrimary, style = AuraDockUiType.Title)
            Text(
                text = "${state.pickedApps.size} of $MAX_PICKED_APPS selected" + if (atLimit) " · Unselect one to swap" else " · Pick up to $MAX_PICKED_APPS",
                style = AuraDockUiType.Body,
                color = AuraDockUi.TextSecondary
            )
        }
        GlassTextField(value = query, onValueChange = { query = it }, hint = "Search apps")
        GlassCard(Modifier.fillMaxWidth().weight(1f)) {
            when {
                shown == null -> EmptyState(Icons.Outlined.Apps, "Loading apps…")
                shown.isEmpty() -> EmptyState(Icons.Outlined.Search, "No app matches.")
                else -> LazyColumn {
                    items(shown, key = { it.packageName }) { app ->
                        AppRow(app, app.packageName in state.pickedApps, canToggle(state.pickedApps, app.packageName), actions.loadIcon) { actions.onToggleApp(app.packageName) }
                    }
                }
            }
        }
        PrimaryButton(text = "Done", onClick = onDone)
    }
}

@Composable
private fun AppRow(app: AppEntry, picked: Boolean, enabled: Boolean, loadIcon: suspend (String) -> ImageBitmap?, onClick: () -> Unit) {
    val alpha by animateFloatAsState(if (enabled) 1f else AuraDockGallery.DimmedAlpha, AuraDockMotion.tween(AuraDockMotion.Fast), label = "rowDim")
    ListRow(
        label = app.label,
        modifier = Modifier.graphicsLayer { this.alpha = alpha }.semantics { selected = picked },
        leading = { AppTile(app, loadIcon) },
        onClick = if (enabled) onClick else null,
        trailing = { AuraCheckbox(checked = picked) }
    )
}

/** A section of a settings page: a glass card, with its title if it has one, holding rows. */
@Composable
internal fun SettingsCard(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column {
            if (title != null) Text(title, style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary, modifier = Modifier.padding(bottom = AuraDockSpacing.xs))
            content()
        }
    }
}

/** "Red night mode": the dock turns deep red and dims in a dark room. Auto follows the light sensor; Always and Off ignore it. */
@Composable
fun NightModeCard(mode: NightMode, onMode: (NightMode) -> Unit) {
    SettingsCard("Red night mode") {
        Explain("In a dark room the dock turns deep red and the screen drops to its lowest brightness. Auto uses the light sensor.")
        NightMode.entries.forEachIndexed { i, option -> ChoiceRow(option.label, option == mode, divider = i > 0) { onMode(option) } }
    }
}

/** The "Dock from anywhere" switch with its honest explanation. Used in Settings, Dock and in onboarding. */
@Composable
fun DockFromAnywhereCard(
    enabled: Boolean,
    overlayGranted: Boolean,
    onToggle: (Boolean) -> Unit,
    onAllowOverlay: () -> Unit
) {
    SettingsCard {
        ListRow(label = "Dock from anywhere", checked = enabled, onCheckedChange = onToggle)
        Explain(
            "Optional. When you set the phone sideways and still, a small pill appears over any app so you can start the dock. " +
                "It stays out of the way while media plays or you are on a call. This needs \"Display over other apps\", and AuraDock " +
                "shows a small permanent notification while it is on."
        )
        if (enabled && !overlayGranted) PermissionRow(SetupPermission.OVERLAY, onTurnOn = onAllowOverlay)
    }
}
