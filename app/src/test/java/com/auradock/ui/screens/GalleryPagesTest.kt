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
}
