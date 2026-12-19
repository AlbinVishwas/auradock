package com.auradock.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.auradock.R
import com.auradock.dock.DockContent
import com.auradock.dock.DockTemplate
import com.auradock.dock.DockUiState
import com.auradock.dock.FaceAccents
import com.auradock.dock.LocalStillDock
import com.auradock.dock.alarmTimeLabel
import com.auradock.dock.world.WorldCity
import com.auradock.ui.components.AccentDots
import com.auradock.ui.components.BackArrow
import com.auradock.ui.components.Badge
import com.auradock.ui.components.Chip
import com.auradock.ui.components.EmptyState
import com.auradock.ui.components.GlassCard
import com.auradock.ui.components.GlassSheet
import com.auradock.ui.components.GlassTextField
import com.auradock.ui.components.HideNav
import com.auradock.ui.components.ListRow
import com.auradock.ui.components.PrimaryButton
import com.auradock.ui.components.ScaledPreview
import com.auradock.ui.components.glass
import com.auradock.ui.theme.AuraDockBold
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockGallery
import com.auradock.ui.theme.AuraDockRadii
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.theme.AuraDockUiType
import com.auradock.ui.theme.AuraDockWorld
import com.auradock.ui.theme.BoldPalette
import com.auradock.ui.theme.LocalNavSpace
import com.auradock.ui.theme.fromScreenBottom
import com.auradock.ui.theme.fromScreenTop

/**
 * The Templates tab: search, chips and a two-column grid of the docks; a card opens that template's page, where it is chosen and its accent
 * (or World's cities) set. Stateless apart from the search, the chip, the grid's scroll and which page is open.
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
fun TemplatesScreen(
    state: TemplateGalleryUiState,
    onApply: (DockTemplate) -> Unit,
    modifier: Modifier = Modifier,
    onPickPalette: (DockTemplate, BoldPalette) -> Unit = { _, _ -> },
    onPickCities: (List<WorldCity>) -> Unit = {},
    /** A tap on a Coming soon card. */
    onInterest: (ComingSoonTemplate) -> Unit = {},
    /** Where to start (previews). */
    startFilter: TemplateFilter = TemplateFilter.ALL,
    startQuery: String = "",
    startDetail: DockTemplate? = null
) {
    var query by rememberSaveable { mutableStateOf(startQuery) }
    var filter by rememberSaveable { mutableStateOf(startFilter) }
    var detail by rememberSaveable { mutableStateOf(startDetail) }
    val gridState = rememberLazyGridState()

    val open = detail?.takeIf { it in state.templates }
    if (open != null) {
        TemplateDetail(open, state, onApply, onPickPalette, onPickCities, onBack = { detail = null }, modifier = modifier)
        return
    }

    // The grid's previews are still pictures to the minute, so a ticking clock does not redraw every card.
    val minute = state.dockState.timeMillis - state.dockState.timeMillis % MINUTE_MILLIS
    val still = remember(state.dockState.copy(timeMillis = minute)) { state.dockState.copy(timeMillis = minute) }
    val resources = LocalContext.current.resources
    val pages = gridPages(state.templates, state.comingSoon, filter, query) { resources.getString(it) }
    val focus = LocalFocusManager.current

    Column(modifier = modifier.fillMaxSize().padding(top = fromScreenTop(AuraDockUiDims.SectionGap))) {
        Column(modifier = Modifier.padding(horizontal = AuraDockUiDims.Margin), verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd)) {
            Text("Templates", style = AuraDockUiType.Title, color = AuraDockUi.TextPrimary)
            GlassTextField(value = query, onValueChange = { query = it }, hint = "Search templates", onDone = { focus.clearFocus() })
        }
        // One row that scrolls sideways (0.4.5), never wrapping.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = AuraDockUiDims.Margin, vertical = AuraDockSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm)
        ) {
            TemplateFilter.entries.forEach { option -> Chip(option.label, selected = option == filter, onClick = { filter = option }) }
        }
        if (pages.isEmpty()) {
            GlassCard(Modifier.fillMaxWidth().padding(horizontal = AuraDockUiDims.Margin, vertical = AuraDockSpacing.sm)) {
                if (query.isBlank() && filter == TemplateFilter.PHOTOS) {
                    EmptyState(Icons.Outlined.Image, stringResource(R.string.tmpl_empty_photos))
                } else {
                    EmptyState(Icons.Outlined.SearchOff, stringResource(R.string.tmpl_empty_search))
                }
            }
        } else {
            CompositionLocalProvider(LocalStillDock provides true) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    state = gridState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = AuraDockUiDims.Margin, end = AuraDockUiDims.Margin,
                        top = AuraDockSpacing.sm, bottom = fromScreenBottom(AuraDockSpacing.md)
                    ),
                    horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd),
                    verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd)
                ) {
                    items(pages, key = { it.key }) { page ->
                        when (page) {
                            is GalleryPage.Real -> TemplateGridCard(
                                page.template, still, inUse = page.template == state.selected,
                                onClick = { focus.clearFocus(); detail = page.template }
                            )
                            is GalleryPage.Soon -> ComingSoonGridCard(page.card, thanked = page.showsThanks(state.interestMessage), onClick = { onInterest(page.card) })
                        }
                    }
                }
            }
        }
    }
}

private const val MINUTE_MILLIS = 60_000L

private val GalleryPage.key: String
    get() = when (this) {
        is GalleryPage.Real -> template.name
        is GalleryPage.Soon -> card.code
    }

/** The real dock for [template], shrunk to this width. It takes no touches and is read out as one picture. */
@Composable
internal fun DockPicture(template: DockTemplate, state: DockUiState, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(AuraDockUiDims.DockPreviewRatio)
            .background(AuraDockColors.Background)
            .clearAndSetSemantics { contentDescription = "${template.label} preview" }
    ) {
        ScaledPreview(designWidth = AuraDockGallery.previewDesignWidth, modifier = Modifier.fillMaxSize()) {
            CompositionLocalProvider(com.auradock.dock.LocalDockPreview provides true) { DockContent(template = template, state = state) }
        }
    }
}

@Composable
private fun TemplateGridCard(template: DockTemplate, state: DockUiState, inUse: Boolean, onClick: () -> Unit) {
    Box {
        GlassCard(Modifier.fillMaxWidth(), padding = AuraDockSpacing.hairline) {
            Column {
                DockSnapshot(template, state, Modifier.clip(RoundedCornerShape(topStart = AuraDockUi.FrostedRadius, topEnd = AuraDockUi.FrostedRadius)))
                CardName(template.label)
            }
        }
        if (inUse) {
            Badge(
                "In use",
                checked = true,
                modifier = Modifier.align(Alignment.TopEnd).padding(AuraDockSpacing.sm)
                    .clip(RoundedCornerShape(AuraDockRadii.badge)).background(AuraDockUiDims.OverContent)
            )
        }
        // On top of the preview, so the dock under it never takes the tap.
        Box(Modifier.matchParentSize().clip(RoundedCornerShape(AuraDockUi.FrostedRadius)).clickable(role = Role.Button, onClickLabel = "Open", onClick = onClick)
            // It covers the card's name, so it says it.
            .semantics { contentDescription = template.label + if (inUse) ", in use" else "" })
    }
}

/** A template that does not exist yet: a tap counts as interest and swaps its line for the thank-you. */
@Composable
private fun ComingSoonGridCard(card: ComingSoonTemplate, thanked: Boolean, onClick: () -> Unit) {
    GlassCard(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(AuraDockUi.FrostedRadius)).clickable(role = Role.Button, onClick = onClick),
        padding = AuraDockSpacing.hairline
    ) {
        Column {
            Box(Modifier.fillMaxWidth().aspectRatio(AuraDockUiDims.DockPreviewRatio), contentAlignment = Alignment.Center) {
                Badge(if (thanked) stringResource(R.string.tmpl_interest_thanks) else "Coming soon")
            }
            CardName(card.title)
        }
    }
}

/** A grid card's only words. The description lives on the template's own page, so every card is one picture and one line tall. */
@Composable
private fun CardName(name: String) {
    Text(
        name,
        style = AuraDockUiType.CardTitle,
        color = AuraDockUi.TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth().padding(horizontal = AuraDockSpacing.smd, vertical = AuraDockSpacing.smd)
    )
}

/** One template: a landscape preview, its name and description, accent (or cities), facts and the button that chooses it. */
@Composable
private fun TemplateDetail(
    template: DockTemplate,
    state: TemplateGalleryUiState,
    onApply: (DockTemplate) -> Unit,
    onPickPalette: (DockTemplate, BoldPalette) -> Unit,
    onPickCities: (List<WorldCity>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    HideNav()
    BackHandler(onBack = onBack)
    var citiesOpen by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    Box(modifier = modifier.fillMaxSize()) {
        // The nav is hidden here, so its room is not kept.
        CompositionLocalProvider(LocalNavSpace provides AuraDockSizes.none) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AuraDockUiDims.Margin)
                    .padding(top = fromScreenTop(AuraDockSpacing.sm), bottom = fromScreenBottom(AuraDockSpacing.lg)),
                verticalArrangement = Arrangement.spacedBy(AuraDockUiDims.SectionGap)
            ) {
                BackArrow(onBack = onBack)
                Column(verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd), horizontalAlignment = Alignment.CenterHorizontally) {
                    GlassCard(Modifier.fillMaxWidth(), padding = AuraDockSpacing.sm) {
                        DockPicture(template, state.dockState, Modifier.clip(RoundedCornerShape(AuraDockRadii.templateCard)))
                    }
                    Text(stringResource(R.string.tmpl_preview_caption), style = AuraDockUiType.Caption, color = AuraDockUi.TextSecondary)
                }
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(AuraDockUiDims.CardPadding)) {
                        Column(verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd)) {
                                Text(template.label, style = AuraDockUiType.Title, color = AuraDockUi.TextPrimary)
                                if (template == state.selected) Badge("In use", checked = true)
                            }
                            Text(stringResource(template.description), style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary)
                        }
                        if (FaceAccents.takesAccent(template)) {
                            Column {
                                Text(stringResource(R.string.tmpl_colour), style = AuraDockUiType.Body, color = AuraDockUi.TextPrimary)
                                // The same eleven accents as edit mode; a narrow phone scrolls the row.
                                AccentDots(
                                    current = state.dockState.accents.of(template),
                                    onPick = { onPickPalette(template, it) },
                                    dot = AuraDockBold.PaletteDot,
                                    gap = AuraDockBold.PaletteDotGap,
                                    hitHeight = AuraDockBold.PaletteHit,
                                    ringColor = AuraDockUi.TextPrimary,
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                )
                            }
                        }
                        Column {
                            if (template == DockTemplate.WORLD) {
                                val cities = state.dockState.world.extras
                                ListRow(
                                    "More cities",
                                    detail = if (cities.isEmpty()) "Add up to ${AuraDockWorld.MaxExtraCities}" else cities.joinToString(", ") { it.short },
                                    onClick = { citiesOpen = true }
                                )
                            }
                            ListRow("Shows", detail = template.shows, divider = template == DockTemplate.WORLD)
                            ListRow("Best for", detail = template.bestFor, divider = true)
                        }
                        DockFacts(state, showsAlarm = template != DockTemplate.BOLD)
                        PrimaryButton(
                            text = stringResource(R.string.tmpl_use_template),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onApply(template)
                            }
                        )
                    }
                }
            }
        }
        if (citiesOpen) {
            GlassSheet(onDismiss = { citiesOpen = false }) {
                WorldCitiesSheetContent(selected = state.dockState.world.extras, onChange = onPickCities)
            }
        }
    }
}

/** How the dock behaves right now: read-only tiles. Bold shows no alarm (0.5.0), so it has no alarm tile. */
@Composable
private fun DockFacts(state: TemplateGalleryUiState, showsAlarm: Boolean) {
    val use24Hour = android.text.format.DateFormat.is24HourFormat(LocalContext.current)
    val alarm = state.dockState.nextAlarmMillis?.let { alarmTimeLabel(it, use24Hour) } ?: "None"
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm)) {
        FactTile(Icons.Outlined.Bedtime, "Night mode", state.nightMode.label, Modifier.weight(1f))
        if (showsAlarm) FactTile(Icons.Outlined.Alarm, "Next alarm", alarm, Modifier.weight(1f))
        FactTile(Icons.Outlined.OpenWith, "Burn-in shift", "On", Modifier.weight(1f))
    }
}

@Composable
private fun FactTile(icon: ImageVector, label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .glass(RoundedCornerShape(AuraDockRadii.card))
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = AuraDockSpacing.xs, vertical = AuraDockSpacing.smd),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs)
    ) {
        Icon(icon, contentDescription = null, tint = AuraDockUi.AccentLight, modifier = Modifier.size(AuraDockUiDims.Icon))
        Text(label, style = AuraDockUiType.NavLabel, color = AuraDockUi.TextSecondary, textAlign = TextAlign.Center)
        Text(value, style = AuraDockUiType.Button, color = AuraDockUi.TextPrimary, textAlign = TextAlign.Center)
    }
}
