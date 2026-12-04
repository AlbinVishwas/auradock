package com.auradock.ui.screens

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.util.lerp
import com.auradock.dock.DockContent
import com.auradock.dock.DockTemplate
import com.auradock.dock.DockUiState
import com.auradock.dock.world.WorldCity
import com.auradock.ui.components.AuraSheet
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.auradock.ui.components.Badge
import com.auradock.ui.components.BlurIn
import com.auradock.ui.components.QuietPill
import com.auradock.ui.components.PagerDots
import com.auradock.ui.components.PrimaryPill
import com.auradock.ui.components.ScaledPreview
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.auradock.ui.theme.AuraDockBold
import com.auradock.ui.theme.BoldPalette
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockGallery
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockRadii
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockTypography
import com.auradock.ui.theme.fromScreenBottom
import com.auradock.ui.theme.fromScreenTop
import kotlin.math.abs

/**
 * What the gallery shows: which template is in use, the data every thumbnail is drawn with, and the templates to pick from. [comingSoon] are
 * the cards that follow the last template (none by default, so the walkthrough never has them); [interestMessage] swaps the description
 * of that Coming soon page for the thank-you line (null: none).
 */
data class TemplateGalleryUiState(
    val selected: DockTemplate,
    val dockState: DockUiState,
    val templates: List<DockTemplate> = DockTemplate.available,
    val comingSoon: List<ComingSoonTemplate> = emptyList(),
    val interestMessage: ComingSoonTemplate? = null
)

/**
 * Pick one of the available dock templates (handoff Templates and Pick-your-dock frames). Stateless apart from which page the
 * pager is on. With [footer] set it is the last step of the walkthrough: a title and a line instead of a back arrow, the progress
 * dots, "Default" instead of "In use", and a button that always applies.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
fun TemplateGalleryScreen(
    state: TemplateGalleryUiState,
    onApply: (DockTemplate) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Templates",
    /** Shown above the button (the walkthrough's progress dots). When set, the button always applies, even to the template in use. */
    footer: (@Composable () -> Unit)? = null,
    /** Tapping a colour dot under the Bold card (the gallery only; null hides the row). The card previews it at once. */
    onPickPalette: ((BoldPalette) -> Unit)? = null,
    /** The World dock's extra cities (the gallery only; null hides the row). */
    onPickCities: ((List<WorldCity>) -> Unit)? = null,
    /** A tap on a Coming soon card, or on its pill. */
    onInterest: (ComingSoonTemplate) -> Unit = {},
    /** Open on this Coming soon page instead of the template in use (previews). */
    startOn: ComingSoonTemplate? = null
) {
    val selected = state.selected
    val templates = state.templates
    val walkthrough = footer != null
    val pages = galleryPages(templates, if (walkthrough) emptyList() else state.comingSoon)
    val firstPage: GalleryPage = startOn?.let { GalleryPage.Soon(it) } ?: GalleryPage.Real(selected)
    val pagerState = rememberPagerState(initialPage = pages.indexOf(firstPage).coerceAtLeast(0), pageCount = { pages.size })
    val shown = pages[pagerState.currentPage]
    val shownTemplate = (shown as? GalleryPage.Real)?.template
    val haptic = LocalHapticFeedback.current
    val back = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    var citiesOpen by remember { mutableStateOf(false) }
    Box(modifier = modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AuraDockColors.Background)
            .padding(top = if (walkthrough) fromScreenTop(AuraDockSpacing.huge) else fromScreenTop(AuraDockSpacing.sm), bottom = fromScreenBottom(AuraDockSpacing.xxl - AuraDockSpacing.sm))
    ) {
        if (!walkthrough) {
            Box(
                modifier = Modifier
                    .padding(start = AuraDockSpacing.smd)
                    .size(AuraDockSizes.touchTarget)
                    .clickable(role = Role.Button) { back?.onBackPressed() },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = AuraDockColors.OnBackground, modifier = Modifier.size(AuraDockSizes.icon)) }
        }
        Column(modifier = Modifier.padding(horizontal = AuraDockSpacing.xl - AuraDockSpacing.xs).padding(top = if (walkthrough) AuraDockSizes.none else AuraDockSpacing.sm)) {
            Text(text = title, color = AuraDockColors.OnBackground, style = AuraDockTypography.StepTitle)
            if (walkthrough) {
                Text(
                    text = "Swipe to preview. Change it any time.",
                    color = AuraDockColors.OnSurfaceVariant,
                    style = AuraDockTypography.Secondary,
                    modifier = Modifier.padding(top = AuraDockSpacing.smd)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.xl - AuraDockSpacing.xs, Alignment.CenterVertically)
        ) {
            TemplateCarousel(pagerState, pages, selected, state.dockState, onInterest)
            if (onPickCities != null && shownTemplate == DockTemplate.WORLD) {
                WorldCitiesRow(
                    cities = state.dockState.world.extras,
                    onClick = { citiesOpen = true },
                    modifier = Modifier.padding(horizontal = AuraDockGallery.textInset)
                )
            }
            if (onPickPalette != null && DockTemplate.BOLD in templates) {
                PaletteDots(
                    current = state.dockState.boldPalette,
                    visible = shownTemplate == DockTemplate.BOLD,
                    onPick = onPickPalette,
                    modifier = Modifier.padding(horizontal = AuraDockGallery.textInset - AuraDockBold.PaletteDotRoom)
                )
            }
            Column(
                modifier = Modifier.padding(horizontal = AuraDockGallery.textInset),
                verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs + AuraDockSpacing.xxs)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd - AuraDockSpacing.xxs)) {
                    when (shown) {
                        is GalleryPage.Real -> {
                            Text(text = shown.template.label, color = AuraDockColors.OnBackground, style = AuraDockTypography.TemplateName)
                            if (walkthrough) {
                                if (shown.template == DockTemplate.default) Badge("Default")
                            } else if (shown.template == selected) Badge("In use", checked = true)
                        }
                        is GalleryPage.Soon -> {
                            Text(text = shown.card.title, color = AuraDockColors.OnBackground, style = AuraDockTypography.TemplateName)
                            Badge("Coming soon")
                        }
                    }
                }
                // In the gallery the description is a fixed two-line slot, so swapping in the thank-you line moves nothing.
                when {
                    shown is GalleryPage.Real -> DescriptionText(shown.template.description, fixedSlot = !walkthrough)
                    shown.showsThanks(state.interestMessage) -> BlurIn { DescriptionText(INTEREST_THANKS, fixedSlot = true) }
                    shown is GalleryPage.Soon -> DescriptionText(shown.card.description, fixedSlot = true)
                }
                if (walkthrough) {
                    Text(
                        text = "${pagerState.currentPage + 1} of ${templates.size} · ${templates.joinToString { it.label }}",
                        color = AuraDockColors.Tertiary,
                        style = AuraDockTypography.RowCaption,
                        modifier = Modifier.padding(top = AuraDockSpacing.smd - AuraDockSpacing.xxs)
                    )
                }
            }
            if (!walkthrough) {
                PagerDots(count = pages.size, current = pagerState.currentPage, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = AuraDockSpacing.xl - AuraDockSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(if (walkthrough) AuraDockSpacing.xl - AuraDockSpacing.xs else AuraDockSpacing.md)
        ) {
            if (walkthrough) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { footer?.invoke() }
            } else when (shown) {
                is GalleryPage.Real -> FactsCard(shown.template)
                // Its space stays reserved on a Coming soon page so nothing moves; nothing in it is drawn, read out or tappable.
                is GalleryPage.Soon -> FactsCard(selected, Modifier.alpha(0f).clearAndSetSemantics {})
            }
            when (shown) {
                is GalleryPage.Real -> PrimaryPill(
                    text = "Use this dock",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onApply(shown.template)
                    },
                    enabled = true
                )
                // Stays where "Use this dock" is, so nothing jumps; it does what a tap on the card does.
                is GalleryPage.Soon -> QuietPill(
                    text = "Coming soon",
                    onClick = { onInterest(shown.card) },
                    modifier = Modifier.fillMaxWidth().height(AuraDockSizes.pill)
                )
            }
        }
    }
    if (citiesOpen && onPickCities != null) {
        AuraSheet(onDismiss = { citiesOpen = false }) {
            WorldCitiesSheetContent(selected = state.dockState.world.extras, onChange = onPickCities)
        }
    }
    }
}

/** The description under a template's name. [fixedSlot] keeps it two lines high whatever the text, so the page does not move when it changes. */
@Composable
private fun DescriptionText(text: String, fixedSlot: Boolean) {
    Text(
        text = text,
        color = AuraDockColors.OnSurfaceVariant,
        style = AuraDockTypography.Secondary,
        minLines = if (fixedSlot) 2 else 1,
        maxLines = if (fixedSlot) 2 else Int.MAX_VALUE
    )
}

/** The card with what a template shows and who it is best for. */
@Composable
private fun FactsCard(template: DockTemplate, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AuraDockRadii.row))
            .background(AuraDockColors.Surface)
            .padding(horizontal = AuraDockSpacing.mdl - AuraDockSpacing.xxs, vertical = AuraDockSpacing.xs)
    ) {
        FactRow("Shows", template.shows, divider = false)
        FactRow("Best for", template.bestFor, divider = true)
    }
}

/** One line of the facts card: a grey label on the left, the value on the right. */
@Composable
private fun FactRow(label: String, value: String, divider: Boolean) {
    Column {
        if (divider) Box(Modifier.fillMaxWidth().size(AuraDockSizes.line).background(AuraDockColors.RowDivider))
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = AuraDockSpacing.smd + AuraDockSpacing.xxs),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, color = AuraDockColors.OnSurfaceVariant, style = AuraDockTypography.Secondary)
            Text(text = value, color = AuraDockColors.OnBackground, style = AuraDockTypography.Secondary)
        }
    }
}

/**
 * The row of template cards. The card in the middle sits at full size; its neighbours are smaller and dimmer, pinned to the side
 * nearest the middle, as the handoff draws them.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun TemplateCarousel(pagerState: PagerState, pages: List<GalleryPage>, selected: DockTemplate, dockState: DockUiState, onInterest: (ComingSoonTemplate) -> Unit) {
    HorizontalPager(
        state = pagerState,
        pageSize = PageSize.Fixed(AuraDockGallery.cardWidth),
        contentPadding = PaddingValues(start = AuraDockGallery.textInset, end = AuraDockGallery.textInset),
        pageSpacing = AuraDockGallery.cardGap,
        // The card follows the finger 1:1, then settles on the shared page spring carrying the speed of the flick.
        flingBehavior = PagerDefaults.flingBehavior(state = pagerState, snapAnimationSpec = AuraDockMotion.pageSpring()),
        modifier = Modifier.fillMaxWidth()
    ) { page ->
        // Scale and brightness follow the card's position, read while drawing (not in composition) so a drag does not recompose.
        val cardModifier = Modifier.graphicsLayer {
            val offset = pagerState.getOffsetDistanceInPages(page)
            val distance = abs(offset).coerceIn(0f, 1f)
            val scale = lerp(1f, AuraDockGallery.NeighbourScale, distance)
            scaleX = scale
            scaleY = scale
            alpha = lerp(1f, AuraDockGallery.NeighbourAlpha, distance)
            transformOrigin = TransformOrigin(if (offset > 0f) 0f else 1f, 0.5f)
        }
        val current = pagerState.currentPage == page
        when (val item = pages[page]) {
            is GalleryPage.Real -> TemplateCard(
                template = item.template,
                state = dockState,
                inUse = item.template == selected,
                modifier = cardModifier,
                current = current
            )
            is GalleryPage.Soon -> ComingSoonCard(item.card, cardModifier, current = current, onClick = { onInterest(item.card) })
        }
    }
}

@Composable
private fun TemplateCard(template: DockTemplate, state: DockUiState, inUse: Boolean, modifier: Modifier = Modifier, current: Boolean) {
    val shape = RoundedCornerShape(AuraDockRadii.templateCard)
    Box(
        modifier = modifier
            .size(AuraDockGallery.cardWidth, AuraDockGallery.cardHeight)
            .clip(shape)
            .background(AuraDockColors.Background)
            .border(if (current) AuraDockSizes.lineThick else AuraDockSizes.line, if (current) AuraDockColors.Accent else AuraDockColors.Field, shape)
    ) {
        // The real dock for this template, shrunk to the card.
        ScaledPreview(designWidth = AuraDockGallery.previewDesignWidth, modifier = Modifier.fillMaxSize()) {
            DockContent(template = template, state = state)
        }
    }
}

/** A card for a template that does not exist yet: the same box as a real card, with just the title. A tap counts as interest (only on the card in the middle). */
@Composable
private fun ComingSoonCard(card: ComingSoonTemplate, modifier: Modifier = Modifier, current: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(AuraDockRadii.templateCard)
    Box(
        modifier = modifier
            .size(AuraDockGallery.cardWidth, AuraDockGallery.cardHeight)
            .clip(shape)
            .background(AuraDockColors.Background)
            .border(if (current) AuraDockSizes.lineThick else AuraDockSizes.line, if (current) AuraDockColors.Accent else AuraDockColors.Field, shape)
            .clickable(enabled = current, role = Role.Button) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text = card.title, color = AuraDockColors.OnSurfaceVariant, style = AuraDockTypography.Section)
    }
}

/** The Bold card's colourways as a row of dots; the one in use has a ring. Kept in place (just hidden) on the other cards so nothing jumps. */
@Composable
internal fun PaletteDots(current: BoldPalette, visible: Boolean, onPick: (BoldPalette) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier.alpha(if (visible) 1f else 0f), verticalAlignment = Alignment.CenterVertically) {
        BoldPalette.entries.forEach { palette ->
            val chosen = palette == current
            Box(
                modifier = Modifier
                    .size(AuraDockBold.PaletteHit)
                    .clickable(enabled = visible, role = Role.RadioButton, onClickLabel = palette.label) { onPick(palette) }
                    .semantics { contentDescription = "${palette.label} colour"; selected = chosen },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(AuraDockBold.PaletteDot)
                        .clip(CircleShape)
                        .background(palette.tone(0))
                        .border(if (chosen) AuraDockSizes.lineThick else AuraDockSizes.none, AuraDockColors.OnBackground, CircleShape)
                )
            }
        }
    }
}
