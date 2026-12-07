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

/** The chips above the Templates grid. */
enum class TemplateFilter(val label: String) { ALL("All"), CLOCKS("Clocks"), WIDGETS("Widgets"), FOCUS("Focus"), PHOTOS("Photos") }

/** The chip a template is listed under besides All, from what it shows. No template is mainly photos (Split only has a Photo widget). */
val DockTemplate.filter: TemplateFilter
    get() = when (this) {
        DockTemplate.BOLD, DockTemplate.DIGITAL, DockTemplate.ANALOG, DockTemplate.SOLAR, DockTemplate.WORLD -> TemplateFilter.CLOCKS
        DockTemplate.CLASSIC, DockTemplate.SPLIT -> TemplateFilter.WIDGETS
        DockTemplate.FOCUS -> TemplateFilter.FOCUS
    }

/** The one line under a template's name in the grid. */
val DockTemplate.line: String
    get() = when (this) {
        DockTemplate.BOLD -> "A giant clock"
        DockTemplate.DIGITAL -> "Tall digits, date"
        DockTemplate.ANALOG -> "A sweeping dial"
        DockTemplate.SOLAR -> "Follows the sun"
        DockTemplate.CLASSIC -> "Date and weather"
        DockTemplate.FOCUS -> "Next event, task"
        DockTemplate.WORLD -> "Day and night map"
        DockTemplate.SPLIT -> "Two widget stacks"
    }

/** The grid's cards for a chip and a search. Coming soon cards are listed under All only. The search looks at names and descriptions. */
fun gridPages(
    templates: List<DockTemplate>,
    comingSoon: List<ComingSoonTemplate>,
    filter: TemplateFilter,
    query: String
): List<GalleryPage> {
    val q = query.trim()
    fun matches(vararg texts: String) = q.isEmpty() || texts.any { it.contains(q, ignoreCase = true) }
    return galleryPages(templates, comingSoon).filter { page ->
        when (page) {
            is GalleryPage.Real -> page.template.let {
                (filter == TemplateFilter.ALL || it.filter == filter) && matches(it.label, it.line, it.description, it.shows, it.bestFor)
            }
            is GalleryPage.Soon -> filter == TemplateFilter.ALL && matches(page.card.title, page.card.description)
        }
    }
}
