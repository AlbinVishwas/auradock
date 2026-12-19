package com.auradock.ui.focus

import androidx.compose.ui.res.stringResource
import com.auradock.R
import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.auradock.dock.night.NightMode
import com.auradock.focus.AppEntry
import com.auradock.focus.WhenIDock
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
import com.auradock.ui.settings.SettingsPage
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
    val hasDndAccess: Boolean,
    val hasNotificationAccess: Boolean,
    /** Null while the app list is still loading. */
    val apps: List<AppEntry>?,
    val pickedApps: List<String>,
    val showMessageText: Boolean,
    val vip: VipUiState = VipUiState(),
    /** "Red night mode" (Build 7): Auto, Always or Off. */
    val nightMode: NightMode = NightMode.default,
    /** Open Now playing full screen when music starts while docked (off by default). */
    val nowPlayingAutoOpen: Boolean = false,
    val nowMillis: Long = 0L,
    /** Focus time over the last seven days; null while it loads. */
    val weeklyFocus: WeeklyFocus? = null,
    val whenIDock: WhenIDock = WhenIDock.ASK,
    val idleDock: com.auradock.dock.idle.IdleDockAfter = com.auradock.dock.idle.IdleDockAfter.default,
    /** "Listen for 'Hey Ben'" and what its row says. */
    val heyBen: Boolean = false,
    val heyBenStatus: com.auradock.ben.wake.HeyBenStatus = com.auradock.ben.wake.HeyBenStatus.OFF,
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
    val onHeyBen: (Boolean) -> Unit = {},
    val onOpenDndSettings: () -> Unit = {},
    val onOpenNotificationAccess: () -> Unit = {},
    val onToggleApp: (String) -> Unit = {},
    val onToggleMessageText: (Boolean) -> Unit = {},
    val onToggleNowPlayingAutoOpen: (Boolean) -> Unit = {},
    val onNightMode: (NightMode) -> Unit = {},
    val onWhenIDock: (WhenIDock) -> Unit = {},
    val onIdleDock: (com.auradock.dock.idle.IdleDockAfter) -> Unit = {},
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
            SettingsCard(stringResource(R.string.focus_when_docked)) {
                WhenIDock.entries.forEachIndexed { i, option -> ChoiceRow(stringResource(option.labelRes), option == state.whenIDock, divider = i > 0) { actions.onWhenIDock(option) } }
            }
            SettingsCard(stringResource(R.string.idle_dock_title)) {
                com.auradock.dock.idle.IdleDockAfter.entries.forEachIndexed { i, option ->
                    ChoiceRow(stringResource(option.labelRes), option == state.idleDock, divider = i > 0) { actions.onIdleDock(option) }
                }
            }
            Text(stringResource(R.string.idle_dock_note), style = AuraDockUiType.Caption, color = AuraDockUi.TextSecondary)
            if (!state.hasDndAccess) SettingsCard { PermissionRow(SetupPermission.DND_ACCESS, actions.onOpenDndSettings) }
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
                state.apps.orEmpty().filter { it.packageName in state.pickedApps }.forEach { app ->
                    ListRow(label = app.label, leading = { AppTile(app, actions.loadIcon) }, divider = true)
                }
                ListRow(label = stringResource(R.string.focus_apps_row), icon = Icons.Outlined.Apps, value = "${state.pickedApps.size} selected", onClick = { picking = true }, divider = true)
                if (!state.hasNotificationAccess) PermissionRow(SetupPermission.NOTIFICATION_ACCESS, actions.onOpenNotificationAccess)
            }
            SettingsCard {
                ListRow(label = stringResource(R.string.focus_show_previews), checked = state.showMessageText, onCheckedChange = actions.onToggleMessageText)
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
 * Choose apps (no limit): a search field, a row per app with a tick, and Done.
 */
@Composable
internal fun AppPicker(state: FocusSettingsUiState, actions: FocusSettingsActions, onDone: () -> Unit, modifier: Modifier) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = state.apps?.filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) }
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
                text = "${state.pickedApps.size} selected",
                style = AuraDockUiType.Body,
                color = AuraDockUi.TextSecondary
            )
        }
        GlassTextField(value = query, onValueChange = { query = it }, hint = "Search apps")
        GlassCard(Modifier.fillMaxWidth().weight(1f)) {
            when {
                shown == null -> EmptyState(Icons.Outlined.Apps, stringResource(R.string.focus_apps_loading))
                shown.isEmpty() -> EmptyState(Icons.Outlined.Search, stringResource(R.string.focus_apps_no_results))
                else -> LazyColumn {
                    items(shown, key = { it.packageName }) { app ->
                        AppRow(app, app.packageName in state.pickedApps, actions.loadIcon) { actions.onToggleApp(app.packageName) }
                    }
                }
            }
        }
        PrimaryButton(text = "Done", onClick = onDone)
    }
}

@Composable
private fun AppRow(app: AppEntry, picked: Boolean, loadIcon: suspend (String) -> ImageBitmap?, onClick: () -> Unit) {
    ListRow(
        label = app.label,
        modifier = Modifier.semantics { selected = picked },
        leading = { AppTile(app, loadIcon) },
        onClick = onClick,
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
        NightMode.entries.forEachIndexed { i, option -> ChoiceRow(option.label, option == mode, divider = i > 0) { onMode(option) } }
    }
}
