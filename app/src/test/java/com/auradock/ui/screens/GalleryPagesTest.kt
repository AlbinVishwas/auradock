package com.auradock.ui.screens

import com.auradock.dock.DockTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The gallery's pages: the real templates, then the Coming soon cards that cannot be chosen. */
class GalleryPagesTest {
    private val templates = DockTemplate.entries

    @Test fun `coming soon cards follow the last real template`() {
        val pages = galleryPages(templates, ComingSoonTemplate.entries)
        assertEquals(templates.size + ComingSoonTemplate.entries.size, pages.size)
        assertEquals(templates.map { GalleryPage.Real(it) }, pages.take(templates.size))
        assertEquals(ComingSoonTemplate.entries.map { GalleryPage.Soon(it) }, pages.drop(templates.size))
    }

    @Test fun `the walkthrough gets no coming soon pages`() {
        val pages = galleryPages(templates, emptyList())
        assertEquals(templates.map { GalleryPage.Real(it) }, pages)
        assertTrue(pages.none { it is GalleryPage.Soon })
    }

    @Test fun `the thank-you shows only on the card that was tapped`() {
        val github = GalleryPage.Soon(ComingSoonTemplate.GITHUB)
        val claude = GalleryPage.Soon(ComingSoonTemplate.CLAUDE_USAGE)
        assertTrue(github.showsThanks(ComingSoonTemplate.GITHUB))
        assertFalse(claude.showsThanks(ComingSoonTemplate.GITHUB))
        assertFalse(github.showsThanks(null))
        assertFalse(GalleryPage.Real(DockTemplate.BOLD).showsThanks(ComingSoonTemplate.GITHUB))
    }

    @Test fun `coming soon cards are not dock templates`() {
        val templateNames = DockTemplate.entries.map { it.name }.toSet()
        ComingSoonTemplate.entries.forEach { card ->
            assertTrue("${card.name} is a DockTemplate", card.name !in templateNames)
            assertTrue("${card.code} is a DockTemplate code", card.code !in templateNames.map { it.lowercase() })
        }
    }

    private fun grid(filter: TemplateFilter = TemplateFilter.ALL, query: String = "") =
        gridPages(templates, ComingSoonTemplate.entries, filter, query)

    private fun names(pages: List<GalleryPage>) = pages.map { (it as GalleryPage.Real).template }

    @Test fun `All lists every template and then the coming soon cards`() {
        assertEquals(galleryPages(templates, ComingSoonTemplate.entries), grid())
    }

    @Test fun `each chip lists its templates and every template is under exactly one chip`() {
        assertEquals(
            listOf(DockTemplate.BOLD, DockTemplate.DIGITAL, DockTemplate.ANALOG, DockTemplate.SOLAR, DockTemplate.WORLD).toSet(),
            names(grid(TemplateFilter.CLOCKS)).toSet()
        )
        assertEquals(setOf(DockTemplate.CLASSIC, DockTemplate.SPLIT), names(grid(TemplateFilter.WIDGETS)).toSet())
        assertEquals(listOf(DockTemplate.FOCUS), names(grid(TemplateFilter.FOCUS)))
        assertTrue(grid(TemplateFilter.PHOTOS).isEmpty())
        val chipped = TemplateFilter.entries.filter { it != TemplateFilter.ALL }.flatMap { names(grid(it)) }
        assertEquals(templates.size, chipped.size)
        assertEquals(templates.toSet(), chipped.toSet())
    }

    @Test fun `search ignores case and spaces, keeps to the chip, and can find nothing`() {
        assertTrue(GalleryPage.Real(DockTemplate.ANALOG) in grid(query = "  ANALOG "))
        assertEquals(listOf(GalleryPage.Soon(ComingSoonTemplate.GITHUB)), grid(query = "github"))
        assertTrue(grid(TemplateFilter.WIDGETS, "analog").isEmpty())
        assertTrue(grid(query = "zebra").isEmpty())
    }
}
