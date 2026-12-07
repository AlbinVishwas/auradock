package com.auradock.ui.screens

import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.theme.AuraDockUiType
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.util.lerp
import com.auradock.dock.DockContent
import com.auradock.dock.DockTemplate
import com.auradock.dock.DockUiState
import com.auradock.ui.components.Badge
import com.auradock.ui.components.PrimaryButton
import com.auradock.ui.components.ScaledPreview
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockGallery
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockRadii
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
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
    val interestMessage: ComingSoonTemplate? = null,
    val nightMode: com.auradock.dock.night.NightMode = com.auradock.dock.night.NightMode.default
)

/**
 * The walkthrough's "Pick your dock" step: a carousel of the real templates, the progress dots and a button that applies the one in the
 * middle. The Templates tab is [TemplatesScreen].
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
fun TemplateGalleryScreen(
    state: TemplateGalleryUiState,
    onApply: (DockTemplate) -> Unit,
    footer: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Pick your dock"
) {
    val templates = state.templates
    val pagerState = rememberPagerState(initialPage = templates.indexOf(state.selected).coerceAtLeast(0), pageCount = { templates.size })
    val shown = templates[pagerState.currentPage]
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = fromScreenTop(AuraDockSpacing.huge), bottom = fromScreenBottom(AuraDockSpacing.xxl - AuraDockSpacing.sm))
    ) {
        Column(modifier = Modifier.padding(horizontal = AuraDockUiDims.Margin)) {
            Text(text = title, color = AuraDockUi.TextPrimary, style = AuraDockUiType.Title)
            Text(
                text = "Swipe to preview. Change it any time.",
                color = AuraDockUi.TextSecondary,
                style = AuraDockUiType.Body,
                modifier = Modifier.padding(top = AuraDockSpacing.smd)
            )
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AuraDockUiDims.SectionGap, Alignment.CenterVertically)
        ) {
            TemplateCarousel(pagerState, templates, state.dockState)
            Column(
                modifier = Modifier.padding(horizontal = AuraDockGallery.textInset),
                verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd)) {
                    Text(text = shown.label, color = AuraDockUi.TextPrimary, style = AuraDockUiType.CardTitle)
                    if (shown == DockTemplate.default) Badge("Default")
                }
                Text(text = shown.description, color = AuraDockUi.TextSecondary, style = AuraDockUiType.Body)
                Text(
                    text = "${pagerState.currentPage + 1} of ${templates.size} · ${templates.joinToString { it.label }}",
                    color = AuraDockUi.TextTertiary,
                    style = AuraDockUiType.Caption
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = AuraDockUiDims.Margin),
            verticalArrangement = Arrangement.spacedBy(AuraDockUiDims.SectionGap)
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { footer() }
            PrimaryButton(
                text = "Use this dock",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onApply(shown)
                }
            )
        }
    }
}

/**
 * The row of template cards. The card in the middle sits at full size; its neighbours are smaller and dimmer, pinned to the side
 * nearest the middle, as the handoff draws them.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun TemplateCarousel(pagerState: PagerState, templates: List<DockTemplate>, dockState: DockUiState) {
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
        TemplateCard(templates[page], dockState, cardModifier, current = pagerState.currentPage == page)
    }
}

@Composable
private fun TemplateCard(template: DockTemplate, state: DockUiState, modifier: Modifier = Modifier, current: Boolean) {
    val shape = RoundedCornerShape(AuraDockRadii.templateCard)
    Box(
        modifier = modifier
            .size(AuraDockGallery.cardWidth, AuraDockGallery.cardHeight)
            .clip(shape)
            .background(AuraDockColors.Background)
            .border(if (current) AuraDockSizes.lineThick else AuraDockSizes.line, if (current) AuraDockUi.Accent else AuraDockUi.Hairline, shape)
    ) {
        // The real dock for this template, shrunk to the card.
        ScaledPreview(designWidth = AuraDockGallery.previewDesignWidth, modifier = Modifier.fillMaxSize()) {
            DockContent(template = template, state = state)
        }
    }
}
