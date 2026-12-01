package com.auradock.ui.screens

import com.auradock.dock.DockTemplate

/** Templates that do not exist yet, shown at the end of the gallery to measure interest. Not DockTemplate values: nothing can select or store them. */
enum class ComingSoonTemplate(val code: String, val title: String, val description: String) {
    GITHUB("github", "GitHub", "Your contribution year"),
    CLAUDE_USAGE("claude_usage", "Claude usage", "Your token year")
}

/** The line that replaces a Coming soon page's description for a few seconds after a tap. */
const val INTEREST_THANKS = "Coming soon. Thanks, we've noted your interest."

/** One page of the gallery's pager. */
sealed interface GalleryPage {
    data class Real(val template: DockTemplate) : GalleryPage
    data class Soon(val card: ComingSoonTemplate) : GalleryPage
}

/** Whether this page shows the thank-you line: only the Coming soon card that was tapped ([interest]), never another one. */
fun GalleryPage.showsThanks(interest: ComingSoonTemplate?): Boolean = this is GalleryPage.Soon && interest == card

/** The gallery's pages: the real [templates] first, then the [comingSoon] cards. */
fun galleryPages(templates: List<DockTemplate>, comingSoon: List<ComingSoonTemplate>): List<GalleryPage> =
    templates.map { GalleryPage.Real(it) } + comingSoon.map { GalleryPage.Soon(it) }
