package com.auradock.ui.screens

import androidx.compose.runtime.Composable
import com.auradock.dock.DockTemplate
import com.auradock.ui.preview.PreviewData
import com.auradock.ui.preview.PreviewPortrait
import com.auradock.ui.theme.AuraDockTheme

@PreviewPortrait
@Composable
private fun TemplatesFull() = AuraDockTheme {
    TemplatesScreen(TemplateGalleryUiState(DockTemplate.CLASSIC, PreviewData.dockFull, comingSoon = ComingSoonTemplate.entries), onApply = {})
}

/** With nothing to show, every thumbnail is just a clock. */
@PreviewPortrait
@Composable
private fun TemplatesEmptyData() = AuraDockTheme {
    TemplatesScreen(TemplateGalleryUiState(DockTemplate.FOCUS, PreviewData.dockEmpty), onApply = {})
}

@PreviewPortrait
@Composable
private fun TemplatesNoResult() = AuraDockTheme {
    TemplatesScreen(TemplateGalleryUiState(DockTemplate.BOLD, PreviewData.dockFull), onApply = {}, startQuery = "zebra")
}

@PreviewPortrait
@Composable
private fun TemplatesNoPhotos() = AuraDockTheme {
    TemplatesScreen(TemplateGalleryUiState(DockTemplate.BOLD, PreviewData.dockFull), onApply = {}, startFilter = TemplateFilter.PHOTOS)
}

@PreviewPortrait
@Composable
private fun TemplateDetailWorld() = AuraDockTheme {
    TemplatesScreen(TemplateGalleryUiState(DockTemplate.BOLD, PreviewData.dockFull), onApply = {}, startDetail = DockTemplate.WORLD)
}

/** The walkthrough's picker. */
@PreviewPortrait
@Composable
private fun GalleryWalkthrough() = AuraDockTheme {
    TemplateGalleryScreen(TemplateGalleryUiState(DockTemplate.BOLD, PreviewData.dockFull), onApply = {}, footer = {})
}
