package com.auradock.dock.nav

import com.auradock.ui.theme.AuraDockMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** How pages and faces look in motion (STANDBY_BUILDS Build 1): pure functions of position, read by the pager's graphicsLayer lambdas. */
class DockPagerLookTest {
    private val eps = 1e-5f

    @Test fun `at rest a page is in place, full size, fully bright and square`() {
        val look = pageLook(index = 1, pos = 1f, settled = 1)
        assertEquals(PageLook(0f, 1f, 1f, 0f, true), look)
    }

    @Test fun `the outgoing page follows the finger, shrinks, rounds, dims and is drawn on top`() {
        // Clocks (1) is being left for Widgets (0): half way.
        val out = pageLook(index = 1, pos = 0.5f, settled = 1)
        assertEquals(0.5f, out.translation, eps)
        assertEquals((1f + AuraDockMotion.PageScaleAway) / 2f, out.scale, eps)
        assertEquals((1f + AuraDockMotion.PageDimMin) / 2f, out.alpha, eps)
        assertEquals(1f, out.corner, eps)
        assertTrue(out.onTop)
        // All the way out: PageScaleAway, PageDimMin.
        val gone = pageLook(index = 1, pos = 0f, settled = 1)
        assertEquals(AuraDockMotion.PageScaleAway, gone.scale, eps)
        assertEquals(AuraDockMotion.PageDimMin, gone.alpha, eps)
    }

    @Test fun `the incoming page starts PageEnterOffset of the width away, at PageDimMin, underneath, and lands bright`() {
        assertEquals(0.15f, AuraDockMotion.PageEnterOffset, eps)
        // The drag has just begun: Widgets (0) is 15% to the left, dim, under Clocks.
        val start = pageLook(index = 0, pos = 1f, settled = 1)
        assertEquals(-AuraDockMotion.PageEnterOffset, start.translation, eps)
        assertEquals(AuraDockMotion.PageDimMin, start.alpha, eps)
        assertEquals(1f, start.scale, eps)
        assertFalse(start.onTop)
        // From Widgets toward Clocks, the incoming page comes from the right.
        assertEquals(AuraDockMotion.PageEnterOffset, pageLook(index = 1, pos = 0f, settled = 0).translation, eps)
        // Half way: half the offset, half way bright.
        val mid = pageLook(index = 0, pos = 0.5f, settled = 1)
        assertEquals(-AuraDockMotion.PageEnterOffset / 2f, mid.translation, eps)
        assertEquals((1f + AuraDockMotion.PageDimMin) / 2f, mid.alpha, eps)
        // Landed.
        assertEquals(PageLook(0f, 1f, 1f, 0f, false), pageLook(index = 0, pos = 0f, settled = 1))
    }

    @Test fun `faces dim to FaceDimMin, 40 percent, not the pages' 30`() {
        assertEquals(0.4f, AuraDockMotion.FaceDimMin, eps)
        assertEquals(1f, faceBrightness(index = 2, pos = 2f), eps)
        assertEquals(AuraDockMotion.FaceDimMin, faceBrightness(index = 3, pos = 2f), eps) // the incoming face as it starts
        assertEquals(AuraDockMotion.FaceDimMin, faceBrightness(index = 1, pos = 2f), eps)
        assertEquals((1f + AuraDockMotion.FaceDimMin) / 2f, faceBrightness(index = 3, pos = 2.5f), eps)
        assertEquals(AuraDockMotion.FaceDimMin, faceBrightness(index = 4, pos = 2f), eps) // never dimmer than the minimum
    }
}
