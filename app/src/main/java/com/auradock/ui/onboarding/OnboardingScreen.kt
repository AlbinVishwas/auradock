package com.auradock.ui.onboarding

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.auradock.R
import com.auradock.dock.DockTemplate
import com.auradock.dock.LocalStillDock
import com.auradock.ui.components.BackArrow
import com.auradock.ui.components.BlurIn
import com.auradock.ui.components.GlassCard
import com.auradock.ui.components.GlassTextField
import com.auradock.ui.components.ListRow
import com.auradock.ui.components.PrimaryButton
import com.auradock.ui.components.ProgressDots
import com.auradock.ui.components.SecondaryButton
import com.auradock.ui.components.glass
import com.auradock.ui.screens.DockPicture
import com.auradock.ui.screens.TemplateGalleryUiState
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.theme.AuraDockUiType
import com.auradock.ui.theme.fromScreenBottom
import com.auradock.ui.theme.fromScreenTop

/** The first run's four pages. The names are the analytics step codes. Only notifications are asked here. */
private enum class Step { WELCOME, HOW, TEMPLATE, NOTIFICATIONS }

/** The docks offered on the first run, Bold chosen. */
private val FirstDocks = listOf(DockTemplate.BOLD, DockTemplate.SPLIT, DockTemplate.WORLD, DockTemplate.FOCUS)

private const val MAX_NAME_LENGTH = 30

/** What the first-launch walkthrough shows. */
data class OnboardingUiState(
    /** For the live dock previews. */
    val gallery: TemplateGalleryUiState,
    val firstName: String = "",
    /** The dock chosen now, so a replay starts on it instead of overwriting it. Null on the first run (Bold is preselected). */
    val currentTemplate: DockTemplate? = null,
    /** Notifications are already allowed: the last page then just says Done. */
    val notificationsGranted: Boolean = false,
    /** Shown again from Settings: Back leaves from the first page too, and nothing is logged. */
    val replay: Boolean = false,
    /** "Listen for 'Hey Ben'" is on. Offered once, here, and off until the user turns it on. */
    val heyBen: Boolean = false
)

/** What the user can do in the walkthrough. */
data class OnboardingActions(
    /** The first name, possibly empty. It stays on the phone. */
    val onName: (String) -> Unit = {},
    val onPickTemplate: (DockTemplate) -> Unit = {},
    val onAllowNotifications: () -> Unit = {},
    val onHeyBen: (Boolean) -> Unit = {},
    /** A page came on screen: for the local event log. */
    val onStep: (String) -> Unit = {},
    /** Runs after the last page; the caller saves that the walkthrough is done and shows Home. */
    val onFinish: () -> Unit = {},
    /** Replay only: leave the walkthrough (Back from the first page). */
    val onExit: () -> Unit = {}
)

/** The first-launch walkthrough. Stateless apart from the page and what is being typed or chosen on it. */
@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    actions: OnboardingActions,
    modifier: Modifier = Modifier,
    initialStep: Int = 0
) {
    var stepIndex by rememberSaveable { mutableIntStateOf(initialStep) }
    var name by rememberSaveable { mutableStateOf(state.firstName) }
    var dock by rememberSaveable { mutableStateOf(state.currentTemplate ?: DockTemplate.BOLD) }
    val step = Step.entries[stepIndex]
    LaunchedEffect(step) { if (!state.replay) actions.onStep(step.name.lowercase()) }
    BackHandler(enabled = stepIndex > 0 || state.replay) { if (stepIndex > 0) stepIndex-- else actions.onExit() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(start = AuraDockUiDims.Margin, end = AuraDockUiDims.Margin, top = fromScreenTop(AuraDockSpacing.xl), bottom = fromScreenBottom(AuraDockSpacing.md)),
        verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.md)
    ) {
        // The row keeps its height on the first page, so the pages line up.
        Box(Modifier.fillMaxWidth().heightIn(min = AuraDockSizes.touchTarget)) {
            if (stepIndex > 0 || state.replay) BackArrow(Modifier.offset(x = -AuraDockSpacing.sm), onBack = { if (stepIndex > 0) stepIndex-- else actions.onExit() })
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val height = maxHeight
            key(step) {
                BlurIn {
                    // Centred when it fits, scrolled when it does not (large text, the keyboard).
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = height),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(AuraDockUiDims.SectionGap, Alignment.CenterVertically)
                    ) {
                        when (step) {
                            Step.WELCOME -> Welcome()
                            Step.HOW -> How()
                            Step.TEMPLATE -> NameAndDock(state, name, onName = { name = it.take(MAX_NAME_LENGTH) }, dock = dock, onDock = { dock = it })
                            Step.NOTIFICATIONS -> Notifications(state.heyBen, actions.onHeyBen)
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { ProgressDots(count = Step.entries.size, current = stepIndex) }
        when (step) {
            Step.WELCOME -> PrimaryButton("Get started", { stepIndex++ })
            Step.HOW -> PrimaryButton("Continue", { stepIndex++ })
            Step.TEMPLATE -> PrimaryButton("Continue", {
                actions.onName(name)
                actions.onPickTemplate(dock)
                stepIndex++
            })
            Step.NOTIFICATIONS -> if (state.notificationsGranted) {
                PrimaryButton("Done", actions.onFinish)
            } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PrimaryButton("Allow notifications", { actions.onAllowNotifications(); actions.onFinish() })
                SecondaryButton("Not now", actions.onFinish)
            }
        }
    }
}

@Composable
private fun Heading(text: String) = Text(text, style = AuraDockUiType.Title, color = AuraDockUi.TextPrimary, textAlign = TextAlign.Center)

@Composable
private fun Welcome() {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = AuraDockSpacing.huge),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.md)
        ) {
            Icon(painterResource(R.drawable.ic_stat_auradock), contentDescription = null, tint = AuraDockUi.AccentLight, modifier = Modifier.size(AuraDockUiDims.Logo))
            Heading("AuraDock")
            Text("Your phone, docked for deep work.", style = AuraDockUiType.CardTitle, color = AuraDockUi.TextSecondary, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun How() {
    Heading("Dock it. Focus.")
    GlassCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(AuraDockUiDims.SectionGap)) {
            HowRow(Icons.Outlined.BatteryChargingFull, "Charge it sideways", "Your phone becomes a clock and widget display.")
            HowRow(Icons.Outlined.DarkMode, "Focus while docked", "Silence everything except the people who matter.")
            HowRow(Icons.Outlined.Visibility, "Glance, don't scroll", "Your next event and top task, always in view.")
        }
    }
}

@Composable
private fun HowRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, line: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.md)) {
        GlassIcon(icon)
        Column(Modifier.weight(1f)) {
            Text(title, style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary)
            Text(line, style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary)
        }
    }
}

@Composable
private fun NameAndDock(state: OnboardingUiState, name: String, onName: (String) -> Unit, dock: DockTemplate, onDock: (DockTemplate) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm)) {
        Heading("What should we call you?")
        GlassTextField(name, onName, hint = "First name")
        Text("Optional", style = AuraDockUiType.Caption, color = AuraDockUi.TextSecondary)
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(AuraDockUi.FrostedRadius)).background(AuraDockUi.SurfaceBase.copy(alpha = AuraDockUiDims.GridScrim)).padding(AuraDockSpacing.smd),
        verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm)
    ) {
        Text("Pick your first dock", style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary)
        CompositionLocalProvider(LocalStillDock provides true) {
            (FirstDocks + listOfNotNull(state.currentTemplate)).distinct().filter { it in DockTemplate.available }.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd)) {
                    pair.forEach { DockChoice(it, state, selected = it == dock, onClick = { onDock(it) }, modifier = Modifier.weight(1f)) }
                    if (pair.size == 1) Box(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DockChoice(template: DockTemplate, state: OnboardingUiState, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(AuraDockUi.FrostedRadius)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs)) {
        Box(Modifier.clip(shape)) {
            DockPicture(template, state.gallery.dockState)
            // Over the preview, so the dock under it never takes the tap.
            Box(
                Modifier.matchParentSize()
                    .border(if (selected) AuraDockUiDims.SelectedLine else AuraDockUi.HairlineWidth, if (selected) AuraDockUi.AccentLight else AuraDockUi.Hairline, shape)
                    .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            )
        }
        Text(template.label, style = AuraDockUiType.Body, color = if (selected) AuraDockUi.AccentLight else AuraDockUi.TextSecondary, maxLines = 1, modifier = Modifier.clickable(onClick = onClick))
    }
}

@Composable
private fun Notifications(heyBen: Boolean, onHeyBen: (Boolean) -> Unit) {
    Box(Modifier.size(AuraDockUiDims.HeroCircle).glass(CircleShape), contentAlignment = Alignment.Center) {
        Icon(Icons.Outlined.Notifications, contentDescription = null, tint = AuraDockUi.AccentLight, modifier = Modifier.size(AuraDockUiDims.HeroIcon))
    }
    Heading(stringResource(R.string.onb_reminder_title))
    GlassCard(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.onb_reminder_line),
            style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
        )
    }
    // Ben's wake word, offered once here and off unless the user turns it on. Turning it on asks for the microphone and fetches the speech files.
    GlassCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs)) {
            ListRow(stringResource(R.string.ben_wake_title), checked = heyBen, onCheckedChange = onHeyBen)
            Text(stringResource(R.string.onb_ben_line), style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary)
        }
    }
}
