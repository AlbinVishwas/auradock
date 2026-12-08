package com.auradock.ui.focus

import android.content.res.Resources
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.auradock.R
import com.auradock.ui.components.textScrim
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.People
import com.auradock.ui.components.EmptyState
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.auradock.Features
import com.auradock.dock.live.TimerPresetsMinutes
import com.auradock.focus.FocusSessionMinutes
import com.auradock.focus.MAX_FOCUS_HOURS
import com.auradock.focus.vip.Vip
import com.auradock.focus.vip.canAddVip
import com.auradock.ui.components.Chip
import com.auradock.ui.components.GlassCard
import com.auradock.ui.components.GlassSheet
import com.auradock.ui.components.HideNav
import com.auradock.ui.components.ListRow
import com.auradock.ui.components.PrimaryButton
import com.auradock.ui.components.glass
import com.auradock.ui.screens.dashboard.WeeklyFocusLine
import com.auradock.ui.onboarding.PermissionRows
import com.auradock.ui.onboarding.SetupPermission
import com.auradock.ui.tasks.DurationWheel
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.theme.AuraDockUiType
import com.auradock.ui.theme.LocalNavSpace
import com.auradock.ui.theme.fromScreenBottom
import com.auradock.ui.theme.fromScreenTop
import kotlinx.coroutines.delay

/** The longest timer the wheel offers (the timer itself allows a day). */
private const val MAX_TIMER_WHEEL_HOURS = 23
private const val DEFAULT_TIMER_MINUTES = 25

/** A time as the rings write it: whole minutes and seconds, "50:00", "90:00". Rounded up, so a fresh session shows its full length. */
fun ringTime(ms: Long): String {
    val seconds = (ms.coerceAtLeast(0L) + 999L) / 1000L
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

/**
 * The Focus tab (0.4.4): Focus or Timer, and while a session runs the session view. Only visual state is held here (the segment, the
 * length being chosen, whether the session view was left with its back arrow).
 */
@Composable
fun FocusScreen(
    state: FocusSettingsUiState,
    actions: FocusSettingsActions,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
    clock: () -> Long = System::currentTimeMillis
) {
    val endsAt = state.focusSessionEndsAt
    // Ticks once a second while a session runs, and only then.
    val now by produceState(clock(), endsAt) {
        value = clock()
        while (endsAt != null && value < endsAt) {
            delay(1_000L - value % 1_000L)
            value = clock()
        }
    }
    val left = if (endsAt == null) 0L else endsAt - now
    val running = left > 0L
    var away by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(running) { if (!running) away = false }
    var picking by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = picking) { picking = false }

    Box(modifier.fillMaxSize()) {
        when {
            picking -> {
                HideNav()
                CompositionLocalProvider(LocalNavSpace provides AuraDockSizes.none) { AppPicker(state, actions, onDone = { picking = false }, modifier = Modifier) }
            }
            running && !away -> {
                BackHandler { away = true }
                HideNav()
                CompositionLocalProvider(LocalNavSpace provides AuraDockSizes.none) {
                    SessionView(state, left, onBack = { away = true }, onMore = onOpenSettings, onEnd = actions.onEndFocus)
                }
            }
            else -> FocusPage(state, actions, left, onOpenSettings, onChooseApps = { picking = true }, onOpenSession = { away = false })
        }
    }
}

@Composable
private fun FocusPage(
    state: FocusSettingsUiState,
    actions: FocusSettingsActions,
    left: Long,
    onOpenSettings: () -> Unit,
    onChooseApps: () -> Unit,
    onOpenSession: () -> Unit
) {
    var timer by rememberSaveable { mutableStateOf(false) }
    // Null until the user picks: the last length used.
    var chosen by rememberSaveable { mutableStateOf<Int?>(null) }
    val minutes = chosen ?: state.lastFocusMinutes
    var customSheet by rememberSaveable { mutableStateOf(false) }
    var timerMinutes by rememberSaveable { mutableIntStateOf(DEFAULT_TIMER_MINUTES) }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = AuraDockUiDims.Margin, end = AuraDockUiDims.Margin, top = fromScreenTop(AuraDockSpacing.xxl), bottom = fromScreenBottom(AuraDockSpacing.lg)),
            verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.md)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Text("Focus", style = AuraDockUiType.Title, color = AuraDockUi.TextPrimary, modifier = Modifier.textScrim()) }
                RoundButton(Icons.Outlined.Tune, "Focus settings", onOpenSettings)
            }
            Segments(timer, onSelect = { timer = it })
            if (timer) {
                TimerPane(state, actions, timerMinutes, onMinutes = { timerMinutes = it })
            } else {
                val running = left > 0L
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.md)) {
                        val total = state.lastFocusMinutes * 60_000L
                        Ring(AuraDockUiDims.FocusRing, if (running) (left.toFloat() / total).coerceIn(0f, 1f) else 1f) {
                            Text(ringTime(if (running) left else minutes * 60_000L), style = AuraDockUiType.Ring, color = AuraDockUi.TextPrimary, maxLines = 1)
                            if (running) Text("left", style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary)
                        }
                        if (!running) LengthChips(minutes, onPick = { chosen = it }, onCustom = { customSheet = true })
                    }
                }
                PeopleCard(state, actions, onOpenSettings, onChooseApps)
                if (running) PrimaryButton(stringResource(R.string.focus_view_session), onOpenSession)
                else PrimaryButton(stringResource(R.string.focus_start), { actions.onStartFocus(minutes) })
                PermissionRows(
                    listOf(SetupPermission.DND_ACCESS, SetupPermission.CONTACTS, SetupPermission.NOTIFICATION_ACCESS).filter { it in state.refused },
                    actions.onTurnOn
                )
                if (Features.FEATURE_RITUALS) state.weeklyFocus?.let { WeeklyFocusLine(it, Modifier.textScrim()) }
            }
        }
        if (customSheet) CustomLengthSheet(minutes, onSet = { chosen = it; customSheet = false }, onDismiss = { customSheet = false })
    }
}

/** Focus or Timer: two halves of one glass pill, the chosen one filled like a selected chip. */
@Composable
private fun Segments(timer: Boolean, onSelect: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().glass(CircleShape).padding(AuraDockSpacing.xs)) {
        listOf(false to "Focus", true to "Timer").forEach { (value, label) ->
            val on = value == timer
            Box(
                modifier = Modifier.weight(1f).heightIn(min = AuraDockSizes.touchTarget).clip(CircleShape)
                    .then(if (on) Modifier.background(AuraDockUi.Accent) else Modifier)
                    .selectable(selected = on, role = Role.Tab, onClick = { onSelect(value) })
                    .semantics { contentDescription = "$label tab" },
                contentAlignment = Alignment.Center
            ) { Text(label, style = AuraDockUiType.Button, color = if (on) AuraDockUi.OnAccent else AuraDockUi.TextPrimary, maxLines = 1) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LengthChips(minutes: Int, onPick: (Int) -> Unit, onCustom: () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm, Alignment.CenterHorizontally)) {
        FocusSessionMinutes.forEach { Chip(label = "$it", selected = it == minutes, onClick = { onPick(it) }) }
        Chip(label = "Custom", selected = minutes !in FocusSessionMinutes, onClick = onCustom)
    }
}

@Composable
private fun CustomLengthSheet(minutes: Int, onSet: (Int) -> Unit, onDismiss: () -> Unit) {
    var picked by rememberSaveable { mutableIntStateOf(minutes) }
    GlassSheet(onDismiss = onDismiss) {
        Text("Custom length", style = AuraDockUiType.Title, color = AuraDockUi.TextPrimary)
        DurationWheel(minutes, MAX_FOCUS_HOURS, onChange = { picked = it })
        PrimaryButton(stringResource(R.string.focus_custom_done), { onSet(picked.coerceAtMost(MAX_FOCUS_HOURS * 60)) }, enabled = picked > 0)
    }
}

/** "Who can reach you" (their initials and Add) and "Allowed apps · N". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeopleCard(state: FocusSettingsUiState, actions: FocusSettingsActions, onOpenSettings: () -> Unit, onChooseApps: () -> Unit) {
    val vips = state.vip.vips
    GlassCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm)) {
            Text("Who can reach you", style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary)
            if (vips.isEmpty()) EmptyState(Icons.Outlined.People, stringResource(R.string.focus_vips_empty))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm), verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm)) {
                vips.forEach { vip ->
                    val name = vip.name.ifBlank { "Contact" }
                    PersonCircle(name, onOpenSettings) { Text(name.take(1).uppercase(), style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary) }
                }
                if (canAddVip(vips)) PersonCircle(stringResource(R.string.focus_add_person), actions.vip.onAdd) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = AuraDockUi.AccentLight, modifier = Modifier.size(AuraDockUiDims.Icon))
                }
            }
            // Calls only ring through once that switch is on: say so rather than promise it.
            if (vips.isNotEmpty() && !state.vip.ringThrough) {
                Text(stringResource(R.string.focus_ring_off, stringResource(R.string.focus_vip_switch)), style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary)
            }
            ListRow(
                label = "Allowed apps",
                value = if (state.pickedApps.isEmpty()) null else "${state.pickedApps.size}",
                icon = Icons.Outlined.Apps,
                onClick = onChooseApps,
                divider = true
            )
        }
    }
}

@Composable
private fun PersonCircle(label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.size(AuraDockUiDims.PersonCircle).glass(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun TimerPane(state: FocusSettingsUiState, actions: FocusSettingsActions, minutes: Int, onMinutes: (Int) -> Unit) {
    if (state.timerRunning) {
        GlassCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.focus_timer_running), style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
        PrimaryButton("Show timer", actions.onShowTimer)
    } else {
        // A new seed puts the wheels on the tapped preset.
        var seed by rememberSaveable { mutableIntStateOf(0) }
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.md)) {
                androidx.compose.runtime.key(seed) { DurationWheel(minutes, MAX_TIMER_WHEEL_HOURS, onChange = onMinutes) }
                TimerChips(minutes, onPick = { onMinutes(it); seed++ })
            }
        }
        PrimaryButton("Start timer", { actions.onStartTimer(minutes) }, enabled = minutes > 0)
    }
    if (!state.exactAlarmsAllowed) Quiet(stringResource(R.string.dock_timer_inexact_note))
    // Notifications can be refused while exact alarms are allowed, so the rows do not depend on the note above.
    PermissionRows(listOf(SetupPermission.EXACT_ALARMS, SetupPermission.POST_NOTIFICATIONS).filter { it in state.refused }, actions.onTurnOn)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimerChips(minutes: Int, onPick: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm, Alignment.CenterHorizontally)) {
        TimerPresetsMinutes.forEach { Chip(label = "$it", selected = it == minutes, onClick = { onPick(it) }) }
    }
}

@Composable
private fun Quiet(text: String) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(text, style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.textScrim())
    }
}

/** The running session (mockup "Focus session"): what is left, who and what is allowed, and End session. */
@Composable
private fun SessionView(state: FocusSettingsUiState, left: Long, onBack: () -> Unit, onMore: () -> Unit, onEnd: () -> Unit) {
    val total = state.lastFocusMinutes
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = AuraDockUiDims.Margin, end = AuraDockUiDims.Margin, top = fromScreenTop(AuraDockSpacing.xxl), bottom = fromScreenBottom(AuraDockSpacing.lg)),
        verticalArrangement = Arrangement.spacedBy(AuraDockUiDims.SectionGap)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            RoundButton(Icons.AutoMirrored.Outlined.ArrowBack, "Back", onBack)
            RoundButton(Icons.Outlined.MoreHoriz, "Focus settings", onMore)
        }
        Column(Modifier.align(Alignment.Start).textScrim()) {
            Text(stringResource(R.string.focus_session_title), style = AuraDockUiType.Title, color = AuraDockUi.TextPrimary)
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Ring(AuraDockUiDims.SessionRing, (left.toFloat() / (total * 60_000L)).coerceIn(0f, 1f)) {
                Text(ringTime(left), style = AuraDockUiType.SessionTime, color = AuraDockUi.TextPrimary, maxLines = 1)
                Text("of $total min", style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary)
            }
        }
        GlassCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.md)) {
                if (state.vip.vips.isNotEmpty() || state.pickedApps.isNotEmpty()) AllowedRow(state.vip.vips, state.pickedApps.size)
                Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = AuraDockUiDims.ButtonHeight).glass(CircleShape).clickable(role = Role.Button, onClick = onEnd),
                    contentAlignment = Alignment.Center
                ) { Text(stringResource(R.string.focus_end), style = AuraDockUiType.CardTitle, color = AuraDockUi.Error) }
            }
        }
    }
}

/** How many initials the running session shows before "+N". */
private const val MAX_SHOWN_PEOPLE = 3

/** Who and what is allowed while the session runs: the VIPs' initial circles, as on the Focus tab, with the apps on their own line. Read out as one line. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AllowedRow(vips: List<Vip>, apps: Int) {
    // Only called with someone or something allowed, so there is always a line.
    val spoken = allowedLine(LocalContext.current.resources, vips.size, apps).orEmpty()
    Column(
        modifier = Modifier.fillMaxWidth().heightIn(min = AuraDockUiDims.ButtonHeight).glass(RoundedCornerShape(AuraDockUi.FrostedRadius))
            .padding(horizontal = AuraDockSpacing.md, vertical = AuraDockSpacing.sm)
            // With circles on show the card is read as one line; with none the line is the text itself.
            .then(if (vips.isEmpty()) Modifier else Modifier.clearAndSetSemantics { contentDescription = spoken }),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs, Alignment.CenterVertically)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm, Alignment.CenterVertically),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Shield, contentDescription = null, tint = AuraDockUi.AccentLight, modifier = Modifier.size(AuraDockUiDims.Icon))
            if (vips.isEmpty()) {
                Text(spoken, style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary)
            } else {
                vips.take(MAX_SHOWN_PEOPLE).forEach { AllowedCircle(it.name.ifBlank { "Contact" }.take(1).uppercase()) }
                if (vips.size > MAX_SHOWN_PEOPLE) AllowedCircle("+${vips.size - MAX_SHOWN_PEOPLE}")
            }
        }
        if (vips.isNotEmpty()) Text(spoken, style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary, textAlign = TextAlign.Center)
    }
}

@Composable
private fun AllowedCircle(text: String) {
    Box(Modifier.size(AuraDockUiDims.PersonCircle).glass(CircleShape), contentAlignment = Alignment.Center) {
        Text(text, style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary, maxLines = 1)
    }
}

/** "2 people and 3 apps allowed". A part with nothing in it is left out; null when nothing is allowed. */
fun allowedLine(resources: Resources, people: Int, apps: Int): String? {
    val parts = listOfNotNull(
        if (people > 0) resources.getQuantityString(R.plurals.focus_allowed_people, people, people) else null,
        if (apps > 0) resources.getQuantityString(R.plurals.focus_allowed_apps, apps, apps) else null
    )
    return when (parts.size) {
        0 -> null
        1 -> resources.getString(R.string.focus_allowed_single, parts[0])
        else -> resources.getString(R.string.focus_allowed_both, parts[0], parts[1])
    }
}

@Composable
private fun RoundButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(AuraDockSizes.touchTarget).glass(CircleShape).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = label, tint = AuraDockUi.TextPrimary, modifier = Modifier.size(AuraDockUiDims.Icon)) }
}

/** A track and the share of it that is left, clockwise from the top, with [content] in the middle. */
@Composable
private fun Ring(diameter: Dp, share: Float, content: @Composable () -> Unit) {
    Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val width = AuraDockUiDims.RingStroke.toPx()
            val arc = Size(size.width - width, size.height - width)
            val topLeft = Offset(width / 2, width / 2)
            drawArc(AuraDockUi.Hairline, 0f, 360f, useCenter = false, topLeft = topLeft, size = arc, style = Stroke(width))
            drawArc(AuraDockUi.Accent, -90f, 360f * share, useCenter = false, topLeft = topLeft, size = arc, style = Stroke(width, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) { content() }
    }
}
