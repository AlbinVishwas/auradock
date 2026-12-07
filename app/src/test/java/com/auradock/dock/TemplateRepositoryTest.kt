package com.auradock.dock

import android.content.Context
import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import com.auradock.ui.theme.BoldPalette
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class TemplateRepositoryTest {

    private lateinit var context: Context
    private lateinit var prefs: SharedPreferences
    private lateinit var editor: SharedPreferences.Editor

    @Before
    fun setUp() {
        context = mock()
        prefs = mock()
        editor = mock()
        whenever(context.getSharedPreferences(any(), any())).thenReturn(prefs)
        whenever(prefs.edit()).thenReturn(editor)
        whenever(editor.putString(any(), any())).thenReturn(editor)
        whenever(prefs.getBoolean(eq("bold_default_kept"), any())).thenReturn(true) // the one-time 0.4.5 step already ran
    }

    private fun repoWithStored(value: String?): TemplateRepository {
        whenever(prefs.getString(eq("dock_template"), anyOrNull())).thenReturn(value)
        return TemplateRepository(context)
    }

    // ── parsing the stored value ──────────────────────────────────────────────

    @Test
    fun `nothing stored gives the default`() = assertEquals(DockTemplate.BOLD, parseDockTemplate(null))

    @Test
    fun `garbage gives the default`() = assertEquals(DockTemplate.BOLD, parseDockTemplate("NOT_A_TEMPLATE"))

    @Test
    fun `an offered template is restored`() = assertEquals(DockTemplate.ANALOG, parseDockTemplate("ANALOG"))

    @Test
    fun `a removed template falls back to the default`() {
        listOf("MINIMAL", "PRODUCTIVITY").forEach { assertEquals(DockTemplate.BOLD, parseDockTemplate(it)) }
    }

    @Test
    fun `every template is restored`() {
        DockTemplate.entries.forEach { assertEquals(it, parseDockTemplate(it.name)) }
    }

    @Test
    fun `the gallery offers all eight templates, the StandBy faces after Bold`() =
        assertEquals(
            listOf(DockTemplate.BOLD, DockTemplate.DIGITAL, DockTemplate.ANALOG, DockTemplate.SOLAR, DockTemplate.CLASSIC, DockTemplate.FOCUS, DockTemplate.WORLD, DockTemplate.SPLIT),
            DockTemplate.available
        )

    // ── the repository ────────────────────────────────────────────────────────

    @Test
    fun `restores the saved choice on creation`() =
        assertEquals(DockTemplate.ANALOG, repoWithStored("ANALOG").selected.value)

    @Test
    fun `starts with the default when nothing is saved`() =
        assertEquals(DockTemplate.BOLD, repoWithStored(null).selected.value)

    @Test
    fun `selecting updates the flow and writes it to the phone`() {
        val repo = repoWithStored(null)
        repo.select(DockTemplate.ANALOG)
        assertEquals(DockTemplate.ANALOG, repo.selected.value)
        verify(editor).putString("dock_template", "ANALOG")
        verify(editor).apply()
    }

    // ── 0.3.6: pages and faces ────────────────────────────────────────────────

    @Test
    fun `a saved Split from 0_3_5 opens the Widgets page with Bold as the face`() {
        val repo = repoWithStored("SPLIT")
        assertEquals(com.auradock.dock.nav.DockPage.WIDGETS, repo.nav.value.page)
        assertEquals(DockTemplate.BOLD, repo.nav.value.face)
        assertEquals(DockTemplate.SPLIT, repo.selected.value)
    }

    @Test
    fun `choosing Split in the gallery keeps the face for when you swipe back to the clocks`() {
        val repo = repoWithStored("WORLD")
        repo.select(DockTemplate.SPLIT)
        assertEquals(DockTemplate.SPLIT, repo.selected.value)
        assertEquals(DockTemplate.WORLD, repo.nav.value.face)
        repo.setPage(com.auradock.dock.nav.DockPage.CLOCKS)
        assertEquals(DockTemplate.WORLD, repo.selected.value)
    }

    // ── StandBy Build 2: each face's accent ───────────────────────────────────

    @Test
    fun `with nothing saved Bold and Digital are Blue and the rest Coral`() {
        val repo = repoWithStored(null)
        DockTemplate.entries.forEach {
            val expected = if (it == DockTemplate.DIGITAL || it == DockTemplate.BOLD) BoldPalette.Blue else BoldPalette.Coral
            assertEquals(expected, repo.accents.value.of(it))
        }
    }

    @Test
    fun `Bold's old colourway migrates as Bold's accent and nothing else's`() {
        whenever(prefs.getString(eq("bold_palette"), anyOrNull())).thenReturn("Violet")
        val repo = repoWithStored(null)
        assertEquals(BoldPalette.Violet, repo.accents.value.of(DockTemplate.BOLD))
        assertEquals(BoldPalette.Blue, repo.accents.value.of(DockTemplate.DIGITAL)) // its own default, not Bold's
    }

    @Test
    fun `Bold's own accent key wins over the old one`() {
        whenever(prefs.getString(eq("bold_palette"), anyOrNull())).thenReturn("Violet")
        whenever(prefs.getString(eq("accent_BOLD"), anyOrNull())).thenReturn("Mint")
        assertEquals(BoldPalette.Mint, repoWithStored(null).accents.value.of(DockTemplate.BOLD))
    }

    @Test
    fun `each face remembers its own accent`() {
        whenever(prefs.getString(eq("accent_ANALOG"), anyOrNull())).thenReturn("Cyan")
        val repo = repoWithStored(null)
        assertEquals(BoldPalette.Cyan, repo.accents.value.of(DockTemplate.ANALOG))
        repo.selectAccent(DockTemplate.DIGITAL, BoldPalette.Pink)
        assertEquals(BoldPalette.Pink, repo.accents.value.of(DockTemplate.DIGITAL))
        assertEquals(BoldPalette.Cyan, repo.accents.value.of(DockTemplate.ANALOG))
        assertEquals(BoldPalette.Blue, repo.accents.value.of(DockTemplate.BOLD))
        verify(editor).putString("accent_DIGITAL", "Pink")
        verify(editor, never()).putString(eq("bold_palette"), any())
    }

    @Test
    fun `picking Bold's accent also writes the old key, so a downgrade keeps it`() {
        val repo = repoWithStored(null)
        repo.selectAccent(DockTemplate.BOLD, BoldPalette.Amber)
        assertEquals(BoldPalette.Amber, repo.accents.value.of(DockTemplate.BOLD))
        verify(editor).putString("accent_BOLD", "Amber")
        verify(editor).putString("bold_palette", "Amber")
    }

    @Test
    fun `Split takes no accent`() {
        val repo = repoWithStored(null)
        repo.selectAccent(DockTemplate.SPLIT, BoldPalette.Blue)
        assertEquals(null, repo.accents.value.picked(DockTemplate.SPLIT))
        verify(editor, never()).putString(eq("accent_SPLIT"), any())
    }

    @Test
    fun `a face swipe saves the face and the page`() {
        val repo = repoWithStored(null)
        repo.setFace(DockTemplate.CLASSIC)
        assertEquals(DockTemplate.CLASSIC, repo.selected.value)
        verify(editor).putString("dock_face", "CLASSIC")
        verify(editor).putString("dock_page", "CLOCKS")
    }
}
