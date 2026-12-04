package com.auradock.dock.photos

import com.auradock.ui.theme.AuraDockPhotos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.util.Locale
import kotlin.random.Random

class PhotoModelTest {
    private fun library(vararg names: String) =
        names.foldIndexed(PhotoLibraryState()) { i, state, name -> state.withAlbum("id$i", name) }

    // ── Albums ────────────────────────────────────────────────────────────────

    @Test fun `the first album becomes the shown one`() {
        val state = library("Trip", "Home")
        assertEquals("id0", state.selected?.id)
        assertEquals(0, state.selectedIndex)
    }

    @Test fun `a blank name becomes Album N and a long one is cut`() {
        assertEquals("Album 1", library("   ").albums.single().name)
        assertEquals("Album 3", albumNameOrDefault("", 2))
        assertEquals(MAX_ALBUM_NAME, albumNameOrDefault("x".repeat(100), 0).length)
        assertEquals("Trip", albumNameOrDefault("  Trip  ", 0))
    }

    @Test fun `renaming changes only that album`() {
        val state = library("Trip", "Home").renamed("id1", "Garden")
        assertEquals(listOf("Trip", "Garden"), state.albums.map { it.name })
        assertEquals("Album 2", library("Trip", "Home").renamed("id1", "").albums[1].name)
    }

    @Test fun `deleting the shown album moves to the one that took its place`() {
        val state = library("A", "B", "C").selectingIndex(1).deleted("id1")
        assertEquals(listOf("A", "C"), state.albums.map { it.name })
        assertEquals("id2", state.selected?.id)
        // The last album has none after it, so the new last one is shown.
        assertEquals("id1", library("A", "B", "C").selectingIndex(2).deleted("id2").selected?.id)
        // Deleting another album leaves the shown one alone.
        assertEquals("id2", library("A", "B", "C").selectingIndex(2).deleted("id0").selected?.id)
        assertNull(library("A").deleted("id0").selected)
    }

    @Test fun `selecting by index ignores a place that is not there`() {
        val state = library("A", "B")
        assertEquals("id1", state.selectingIndex(1).selected?.id)
        assertEquals(state, state.selectingIndex(5))
        assertEquals(state, state.selectingIndex(-1))
    }

    @Test fun `photos are added up to the album's room and removed by file`() {
        var state = library("A")
        val (full, kept) = state.withPhotos("id0", (1..AuraDockPhotos.MaxPhotosPerAlbum + 10).map { PhotoEntry("$it.jpg") })
        assertEquals(AuraDockPhotos.MaxPhotosPerAlbum, kept)
        assertEquals(AuraDockPhotos.MaxPhotosPerAlbum, full.albums.single().photos.size)
        state = full.withoutPhoto("id0", "1.jpg")
        assertEquals(AuraDockPhotos.MaxPhotosPerAlbum - 1, state.albums.single().photos.size)
        assertEquals(0, state.withPhotos("missing", listOf(PhotoEntry("x.jpg"))).second)
    }

    // ── Saved form ────────────────────────────────────────────────────────────

    @Test fun `the library survives being saved and read back`() {
        val state = library("Trip", "Home").withPhotos("id0", listOf(PhotoEntry("a.jpg", 38.7, -9.1), PhotoEntry("b.jpg"))).first.selectingIndex(1)
        assertEquals(state, decodeLibrary(encodeLibrary(state)))
    }

    @Test fun `nothing saved, or garbage, is an empty library`() {
        assertEquals(PhotoLibraryState(), decodeLibrary(null))
        assertEquals(PhotoLibraryState(), decodeLibrary(""))
        assertEquals(PhotoLibraryState(), decodeLibrary("not json {"))
        assertEquals(PhotoLibraryState(), decodeLibrary("""{"albums": 5}"""))
    }

    @Test fun `an album without an id is dropped and a photo without a file is dropped`() {
        val state = decodeLibrary("""{"albums":[{"name":"x","photos":[]},{"id":"a","name":"Ok","photos":[{"lat":1.0},{"file":"f.jpg"}]}]}""")
        assertEquals(listOf("a"), state.albums.map { it.id })
        assertEquals(listOf("f.jpg"), state.albums.single().photos.map { it.file })
    }

    // ── Shuffle ───────────────────────────────────────────────────────────────

    @Test fun `every photo shows once before any shows again`() {
        val deck = ShuffleDeck(7, Random(1))
        repeat(5) {
            val lap = List(7) { deck.next() }
            assertEquals((0 until 7).toSet(), lap.toSet())
        }
    }

    @Test fun `the same photo never shows twice in a row, also across laps`() {
        for (seed in 0 until 50) {
            val deck = ShuffleDeck(4, Random(seed))
            val shown = List(80) { deck.next() }
            shown.zipWithNext().forEach { (a, b) -> assertNotEquals("seed $seed", a, b) }
        }
    }

    @Test fun `one photo repeats itself and no photos gives nothing`() {
        assertEquals(listOf(0, 0, 0), ShuffleDeck(1).let { listOf(it.next(), it.next(), it.next()) })
        assertEquals(-1, ShuffleDeck(0).next())
    }

    @Test fun `the shuffle timings are the spec's`() {
        assertEquals(30_000, AuraDockPhotos.ShuffleMs)
        assertEquals(800, AuraDockPhotos.CrossfadeMs)
        assertEquals(300_000, AuraDockPhotos.WidgetMs)
        assertEquals(1.04f, AuraDockPhotos.ZoomEnd)
    }

    @Test fun `Ken Burns zooms from 1_00 to 1_04 over 30 seconds and stays there`() {
        assertEquals(1.00f, kenBurnsScale(0), 1e-6f)
        assertEquals(1.02f, kenBurnsScale(15_000), 1e-6f)
        assertEquals(1.04f, kenBurnsScale(30_000), 1e-6f)
        assertEquals(1.04f, kenBurnsScale(90_000), 1e-6f)
        assertEquals(1.00f, kenBurnsScale(-5), 1e-6f)
        assertTrue(kenBurnsScale(10_000) < kenBurnsScale(20_000))
    }

    // ── Reading a picked photo ────────────────────────────────────────────────

    @Test fun `a photo is decoded no smaller than the screen needs`() {
        assertEquals(1, sampleSizeFor(2560, 1440, 2400, 1080))
        assertEquals(2, sampleSizeFor(4000, 3000, 1920, 1080))
        assertEquals(4, sampleSizeFor(8000, 6000, 1920, 1080))
        assertEquals(1, sampleSizeFor(800, 600, 2400, 1080))
        assertEquals(1, sampleSizeFor(0, 0, 100, 100))
        assertEquals(1, sampleSizeFor(100, 100, 0, 0))
    }

    @Test fun `EXIF orientation turns a photo upright`() {
        assertEquals(0, exifRotationDegrees(1))
        assertEquals(90, exifRotationDegrees(6))
        assertEquals(180, exifRotationDegrees(3))
        assertEquals(270, exifRotationDegrees(8))
        assertEquals(0, exifRotationDegrees(0))
    }

    @Test fun `a big photo is shrunk to the long edge and a small one is left alone`() {
        assertEquals(2560 to 1440, fitWithin(5120, 2880, 2560))
        assertEquals(1440 to 2560, fitWithin(2880, 5120, 2560))
        assertEquals(1000 to 800, fitWithin(1000, 800, 2560))
    }

    // ── The words on the page ─────────────────────────────────────────────────

    @Test fun `the date is in small caps`() {
        // 2026-12-08 12:00 UTC is a Tuesday.
        val millis = java.time.ZonedDateTime.of(2026, 12, 8, 12, 0, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
        assertEquals("TUE 8 DEC", photoDateLine(millis, ZoneId.of("UTC"), Locale.US))
    }

    @Test fun `the place is the town, else the next biggest area, else nothing`() {
        assertEquals("Lisbon", placeLabel("Lisbon", "Lisboa", "Lisboa", "Portugal"))
        assertEquals("Lisboa", placeLabel(null, " ", "Lisboa", "Portugal"))
        assertEquals("Portugal", placeLabel(null, null, null, "Portugal"))
        assertNull(placeLabel(null, "", null, null))
    }

    @Test fun `the place only joins the date line when there is one`() {
        assertEquals("TUE 8 DEC", captionLine("TUE 8 DEC", null, Locale.US))
        assertEquals("TUE 8 DEC", captionLine("TUE 8 DEC", "  ", Locale.US))
        assertEquals("TUE 8 DEC  ·  LISBON", captionLine("TUE 8 DEC", "Lisbon", Locale.US))
        assertFalse(captionLine("TUE 8 DEC", null, Locale.US).contains("·"))
    }
}
