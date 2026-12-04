package com.auradock.dock.nav

import com.auradock.dock.DockTemplate

/**
 * The dock's three horizontal pages, StandBy style: the widgets (the Split dock) on the left, the photos in the middle (Build 3), the clocks on
 * the right. [index] is the page's place in the row. The pager's own axis counts the pages it offers ([pagesOnOffer]), which is the same
 * thing except in red night mode, when Photos is left out. Saved pages are stored by name, so a dock saved on Widgets or Clocks before
 * Photos existed still reads back.
 */
enum class DockPage(val index: Int) {
    WIDGETS(0), PHOTOS(1), CLOCKS(2);

    companion object {
        /** Where a dock opens the very first time. */
        val default = CLOCKS
        fun at(index: Int): DockPage = when {
            index <= 0 -> WIDGETS
            index == 1 -> PHOTOS
            else -> CLOCKS
        }
        fun parse(stored: String?): DockPage? = entries.firstOrNull { it.name == stored }
    }
}

/** The pages the pager moves through, left to right: all of them, except Photos in red night mode (a lit photo would defeat the red). */
fun pagesOnOffer(nightRed: Boolean): List<DockPage> = if (nightRed) DockPage.entries - DockPage.PHOTOS else DockPage.entries.toList()

/** The page to draw for the saved [page]: itself, or the Clocks page when it is not on offer (the saved page is not changed). */
fun shownPage(page: DockPage, pages: List<DockPage>): DockPage = if (page in pages) page else DockPage.CLOCKS

/** Where the dock is: which page, and which clock face the Clocks page shows. */
data class DockNavState(val page: DockPage = DockPage.default, val face: DockTemplate = DockTemplate.default) {
    /** The one template "in use" that the rest of the app reads (gallery badge, brightness, analytics): Split on the Widgets page. */
    val selected: DockTemplate get() = if (page == DockPage.WIDGETS) DockTemplate.SPLIT else face
}

/**
 * The clock faces the Clocks page moves through with vertical swipes, in the gallery's order: every template on offer except Split
 * (World only while its flag is on). Coming soon cards are not templates, so they never appear.
 */
fun clockFaces(available: List<DockTemplate> = DockTemplate.available): List<DockTemplate> = available - DockTemplate.SPLIT

/** [face], or the first face when it is no longer on offer (World switched off remotely). */
fun faceOrFirst(face: DockTemplate, faces: List<DockTemplate>): DockTemplate = if (face in faces) face else faces.first()

/** The face [steps] away from [face] (positive: the next one down the list); the list does not wrap, so it stops at either end. */
fun faceAfter(face: DockTemplate, steps: Int, faces: List<DockTemplate>): DockTemplate {
    val from = faces.indexOf(faceOrFirst(face, faces))
    return faces[(from + steps).coerceIn(0, faces.lastIndex)]
}

/**
 * Reads the saved place back. [storedPage] and [storedFace] are 0.3.6's own keys; [storedTemplate] is the single template that 0.3.5
 * and older saved. On the first run after the update: a saved Split means the Widgets page (face Bold), any other template the Clocks
 * page showing it. Anything unknown falls back to the defaults (Clocks, Bold).
 */
fun navFromStored(storedPage: String?, storedFace: String?, storedTemplate: String?, faces: List<DockTemplate>): DockNavState {
    fun faceNamed(name: String?) = faces.firstOrNull { it.name == name }
    val page = DockPage.parse(storedPage)
    if (page != null) return DockNavState(page, faceNamed(storedFace) ?: faces.first())
    return when (storedTemplate) {
        null -> DockNavState(DockPage.default, faceNamed(storedFace) ?: faces.first())
        DockTemplate.SPLIT.name -> DockNavState(DockPage.WIDGETS, faces.first())
        else -> DockNavState(DockPage.CLOCKS, faceNamed(storedTemplate) ?: faces.first())
    }
}

/** What choosing [template] in the gallery means for the dock: Split is the Widgets page; any other template is that face on Clocks. */
fun navForTemplate(current: DockNavState, template: DockTemplate): DockNavState =
    if (template == DockTemplate.SPLIT) current.copy(page = DockPage.WIDGETS) else DockNavState(DockPage.CLOCKS, template)

/** The axis a drag is locked to once it passes touch slop: whichever component is larger (a tie counts as vertical). */
enum class DragAxis { HORIZONTAL, VERTICAL }

fun dragAxis(dx: Float, dy: Float): DragAxis = if (kotlin.math.abs(dx) > kotlin.math.abs(dy)) DragAxis.HORIZONTAL else DragAxis.VERTICAL

/**
 * How a movement on the screen reads in the dock's own (landscape) coordinates when [RotatedContent][com.auradock.dock.RotatedContent]
 * turns the dock by [degrees] clockwise (0, 90, 180 or 270). Compose's hit testing does this mapping itself through the rotation layer,
 * so pointer input inside the dock already gets these values; this function states it so it can be tested, and the Robolectric test
 * checks the real gestures agree. A swipe that is "up" as the user sees the dock is always (0, -1) here.
 */
fun screenToDock(dx: Float, dy: Float, degrees: Int): Pair<Float, Float> = when (((degrees % 360) + 360) % 360) {
    90 -> dy to -dx
    180 -> -dx to -dy
    270 -> -dy to dx
    else -> dx to dy
}
