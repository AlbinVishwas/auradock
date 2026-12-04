package com.auradock.dock.nav

import com.auradock.dock.DockTemplate
import com.auradock.dock.DockTemplate.ANALOG
import com.auradock.dock.DockTemplate.BOLD
import com.auradock.dock.DockTemplate.DIGITAL
import com.auradock.dock.DockTemplate.SOLAR
import com.auradock.dock.DockTemplate.CLASSIC
import com.auradock.dock.DockTemplate.FOCUS
import com.auradock.dock.DockTemplate.MINIMAL
import com.auradock.dock.DockTemplate.PRODUCTIVITY
import com.auradock.dock.DockTemplate.SPLIT
import com.auradock.dock.DockTemplate.WORLD
import org.junit.Assert.assertEquals
import org.junit.Test

class DockNavTest {
    private val all = listOf(BOLD, DIGITAL, ANALOG, SOLAR, CLASSIC, FOCUS, MINIMAL, PRODUCTIVITY, WORLD, SPLIT)
    private val withoutWorld = all - WORLD

    // ── Page and face order ───────────────────────────────────────────────────

    @Test fun `faces are the gallery's templates in order, without Split`() =
        assertEquals(listOf(BOLD, DIGITAL, ANALOG, SOLAR, CLASSIC, FOCUS, MINIMAL, PRODUCTIVITY, WORLD), clockFaces(all))

    @Test fun `World is not a face while its flag is off`() =
        assertEquals(listOf(BOLD, DIGITAL, ANALOG, SOLAR, CLASSIC, FOCUS, MINIMAL, PRODUCTIVITY), clockFaces(withoutWorld))

    @Test fun `Coming soon cards are never faces`() {
        // They are not DockTemplates at all: every face is a real, built template, and there are exactly nine (StandBy Build 2 added Digital, Analog and Solar).
        assertEquals(9, clockFaces(all).size)
        assertEquals(clockFaces(all).toSet(), DockTemplate.entries.toSet() - SPLIT)
    }

    @Test fun `the pages run Widgets, Photos, Clocks, and the dock opens on Clocks with Bold`() {
        assertEquals(0, DockPage.WIDGETS.index)
        assertEquals(1, DockPage.PHOTOS.index)
        assertEquals(2, DockPage.CLOCKS.index)
        assertEquals(listOf(DockPage.WIDGETS, DockPage.PHOTOS, DockPage.CLOCKS), DockPage.entries.sortedBy { it.index })
        assertEquals(DockNavState(DockPage.CLOCKS, BOLD), navFromStored(null, null, null, clockFaces(all)))
    }

    @Test fun `a page index maps back to its page`() {
        assertEquals(DockPage.WIDGETS, DockPage.at(0))
        assertEquals(DockPage.PHOTOS, DockPage.at(1))
        assertEquals(DockPage.CLOCKS, DockPage.at(2))
        assertEquals(DockPage.WIDGETS, DockPage.at(-3))
        assertEquals(DockPage.CLOCKS, DockPage.at(9))
        DockPage.entries.forEach { assertEquals(it, DockPage.at(it.index)) }
    }

    @Test fun `Photos is a page by day and left out in red night mode`() {
        assertEquals(listOf(DockPage.WIDGETS, DockPage.PHOTOS, DockPage.CLOCKS), pagesOnOffer(nightRed = false))
        assertEquals(listOf(DockPage.WIDGETS, DockPage.CLOCKS), pagesOnOffer(nightRed = true))
    }

    @Test fun `a dock saved on Photos shows Clocks while Photos is not on offer, and the saved page is untouched`() {
        val night = pagesOnOffer(nightRed = true)
        assertEquals(DockPage.CLOCKS, shownPage(DockPage.PHOTOS, night))
        assertEquals(DockPage.WIDGETS, shownPage(DockPage.WIDGETS, night))
        assertEquals(DockPage.CLOCKS, shownPage(DockPage.CLOCKS, night))
        assertEquals(DockPage.PHOTOS, shownPage(DockPage.PHOTOS, pagesOnOffer(nightRed = false)))
    }

    @Test fun `a saved Photos page is restored, and pages saved before Photos still read back`() {
        val faces = clockFaces(all)
        assertEquals(DockNavState(DockPage.PHOTOS, FOCUS), navFromStored("PHOTOS", "FOCUS", null, faces))
        assertEquals(DockPage.CLOCKS, DockPage.parse("CLOCKS"))
        assertEquals(DockPage.WIDGETS, DockPage.parse("WIDGETS"))
        assertEquals(DockNavState(DockPage.CLOCKS, MINIMAL), navFromStored("CLOCKS", "MINIMAL", "MINIMAL", faces))
        assertEquals(null, DockPage.parse("SIDEWAYS"))
    }

    @Test fun `on the Photos page the template in use is the face`() {
        assertEquals(FOCUS, DockNavState(DockPage.PHOTOS, FOCUS).selected)
    }

    @Test fun `faces step without wrapping`() {
        val faces = clockFaces(all)
        assertEquals(DIGITAL, faceAfter(BOLD, 1, faces))
        assertEquals(BOLD, faceAfter(BOLD, -1, faces))
        assertEquals(WORLD, faceAfter(WORLD, 1, faces))
        assertEquals(PRODUCTIVITY, faceAfter(WORLD, -1, faces))
    }

    @Test fun `a saved World face falls back to the first face when World is switched off`() {
        val faces = clockFaces(withoutWorld)
        assertEquals(BOLD, faceOrFirst(WORLD, faces))
        assertEquals(DockNavState(DockPage.CLOCKS, BOLD), navFromStored("CLOCKS", "WORLD", "WORLD", faces))
        assertEquals(DockNavState(DockPage.CLOCKS, BOLD), navFromStored(null, null, "WORLD", faces))
    }

    @Test fun `the last page and face are restored`() {
        val faces = clockFaces(all)
        assertEquals(DockNavState(DockPage.WIDGETS, MINIMAL), navFromStored("WIDGETS", "MINIMAL", "SPLIT", faces))
        assertEquals(DockNavState(DockPage.CLOCKS, FOCUS), navFromStored("CLOCKS", "FOCUS", "FOCUS", faces))
    }

    @Test fun `0_3_5's single saved template becomes a page and a face`() {
        val faces = clockFaces(all)
        assertEquals(DockNavState(DockPage.WIDGETS, BOLD), navFromStored(null, null, "SPLIT", faces))
        assertEquals(DockNavState(DockPage.CLOCKS, CLASSIC), navFromStored(null, null, "CLASSIC", faces))
        assertEquals(DockNavState(DockPage.CLOCKS, BOLD), navFromStored(null, null, "GARBAGE", faces))
    }

    @Test fun `the template in use is Split on the Widgets page, else the face`() {
        assertEquals(SPLIT, DockNavState(DockPage.WIDGETS, MINIMAL).selected)
        assertEquals(MINIMAL, DockNavState(DockPage.CLOCKS, MINIMAL).selected)
    }

    @Test fun `the gallery's choice maps to a page or a face`() {
        assertEquals(DockNavState(DockPage.WIDGETS, FOCUS), navForTemplate(DockNavState(DockPage.CLOCKS, FOCUS), SPLIT))
        assertEquals(DockNavState(DockPage.CLOCKS, WORLD), navForTemplate(DockNavState(DockPage.WIDGETS, FOCUS), WORLD))
    }

    // ── Drag axis and rotation ────────────────────────────────────────────────

    @Test fun `the axis is the larger component`() {
        assertEquals(DragAxis.HORIZONTAL, dragAxis(10f, -3f))
        assertEquals(DragAxis.VERTICAL, dragAxis(2f, -9f))
        assertEquals(DragAxis.VERTICAL, dragAxis(5f, 5f))
    }

    private fun Pair<Float, Float>.clean() = (first + 0f) to (second + 0f) // -0f and 0f compare unequal in a Pair

    @Test fun `a swipe up on screen is up on the dock at every rotation`() {
        // What "up" (as the user sees the dock) is on the physical screen at each rotation.
        val screenUp = mapOf(0 to (0f to -1f), 90 to (1f to 0f), 180 to (0f to 1f), 270 to (-1f to 0f))
        for ((deg, up) in screenUp) assertEquals("at $deg", 0f to -1f, screenToDock(up.first, up.second, deg).clean())
    }

    @Test fun `a swipe left on screen is left on the dock at every rotation`() {
        val screenLeft = mapOf(0 to (-1f to 0f), 90 to (0f to -1f), 180 to (1f to 0f), 270 to (0f to 1f))
        for ((deg, left) in screenLeft) assertEquals("at $deg", -1f to 0f, screenToDock(left.first, left.second, deg).clean())
    }
}
