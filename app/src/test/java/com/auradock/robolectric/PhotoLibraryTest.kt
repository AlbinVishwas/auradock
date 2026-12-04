package com.auradock.robolectric

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.auradock.dock.photos.CHOOSE_PHOTOS_LABEL
import com.auradock.dock.photos.EMPTY_NO_BUTTON_TEXT
import com.auradock.dock.photos.PHOTOS_CHOOSE_TAG
import com.auradock.dock.photos.PhotoEntry
import com.auradock.dock.photos.PhotoImporter
import com.auradock.dock.photos.PhotoLibrary
import com.auradock.dock.photos.PhotosEmptyState
import com.auradock.dock.photos.PhotosPage
import com.auradock.ui.theme.AuraDockPhotos
import com.auradock.ui.theme.AuraDockTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** The photo library on a real (Robolectric) Context: albums, the selection, the copies on disk, what is kept between runs, and the empty Photos page. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w915dp-h412dp-land-xhdpi")
class PhotoLibraryTest {
    @get:Rule val rule = createComposeRule()

    private lateinit var context: Context

    /** Stands in for the picker's copy: writes a few bytes and remembers where the "photo" was taken for the one called "geo". */
    private val fakeImporter = PhotoImporter { uri, dest ->
        if (uri.lastPathSegment == "broken") null
        else { dest.writeBytes(byteArrayOf(1, 2, 3)); PhotoEntry(dest.name, if (uri.lastPathSegment == "geo") 38.7 else null, if (uri.lastPathSegment == "geo") -9.1 else null) }
    }

    @Before fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(PhotoLibrary.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        File(context.filesDir, "photos").deleteRecursively()
    }

    private fun library() = PhotoLibrary(context).also { it.importer = fakeImporter }
    private fun uris(vararg names: String) = names.map { Uri.parse("content://media/picker/$it") }

    @Test fun `albums are created, renamed and deleted`() {
        val lib = library()
        val trip = lib.createAlbum("Trip")
        val home = lib.createAlbum("Home")
        assertEquals(listOf("Trip", "Home"), lib.state.value.albums.map { it.name })
        assertEquals(trip, lib.state.value.selected?.id)

        lib.rename(home, "Garden")
        assertEquals("Garden", lib.state.value.albums.last().name)

        lib.delete(trip)
        assertEquals(listOf("Garden"), lib.state.value.albums.map { it.name })
        assertEquals(home, lib.state.value.selected?.id)
    }

    @Test fun `picked photos are copied into the album's private folder`() = runBlocking {
        val lib = library()
        val id = lib.createAlbum("Trip")
        assertEquals(2, lib.addPhotos(id, uris("a", "b")))
        val album = lib.state.value.albums.single()
        assertEquals(2, album.photos.size)
        album.photos.forEach { assertTrue(lib.fileOf(id, it).exists()) }
        assertEquals(id, lib.fileOf(id, album.photos[0]).parentFile?.name)
        assertEquals(2, lib.selectedFiles().size)
    }

    @Test fun `an unreadable photo is skipped and leaves no file behind`() = runBlocking {
        val lib = library()
        val id = lib.createAlbum("Trip")
        assertEquals(1, lib.addPhotos(id, uris("broken", "ok")))
        assertEquals(1, File(context.filesDir, "photos/$id").listFiles()?.size)
    }

    @Test fun `choosing photos on an empty dock makes the Photos album`() = runBlocking {
        val lib = library()
        assertEquals(1, lib.addPhotos(null, uris("a")))
        assertEquals(PhotoLibrary.DEFAULT_ALBUM, lib.state.value.albums.single().name)
    }

    @Test fun `a photo with a location keeps it on the phone`() = runBlocking {
        val lib = library()
        val id = lib.createAlbum("Trip")
        lib.addPhotos(id, uris("geo", "plain"))
        val (geo, plain) = lib.state.value.albums.single().photos
        assertTrue(geo.hasLocation)
        assertFalse(plain.hasLocation)
    }

    @Test fun `an album holds no more than its limit`() = runBlocking {
        val lib = library()
        val id = lib.createAlbum("Big")
        lib.addPhotos(id, uris(*(1..AuraDockPhotos.MaxPhotosPerAlbum).map { "p$it" }.toTypedArray()))
        assertEquals(0, lib.addPhotos(id, uris("one-too-many")))
        assertEquals(AuraDockPhotos.MaxPhotosPerAlbum, lib.state.value.albums.single().photos.size)
    }

    @Test fun `deleting an album removes its copies, removing a photo removes its file`() = runBlocking {
        val lib = library()
        val id = lib.createAlbum("Trip")
        lib.addPhotos(id, uris("a", "b"))
        val first = lib.state.value.albums.single().photos[0]
        lib.removePhoto(id, first.file)
        assertFalse(lib.fileOf(id, first).exists())
        assertEquals(1, lib.state.value.albums.single().photos.size)
        lib.delete(id)
        assertFalse(File(context.filesDir, "photos/$id").exists())
    }

    @Test fun `swiping to another album selects it`() {
        val lib = library()
        lib.createAlbum("A"); val b = lib.createAlbum("B")
        lib.select(1)
        assertEquals(b, lib.state.value.selected?.id)
        assertEquals(1, lib.state.value.selectedIndex)
    }

    @Test fun `albums and the choice of album are kept for the next run`() = runBlocking {
        val first = library()
        val a = first.createAlbum("A"); val b = first.createAlbum("B")
        first.addPhotos(a, uris("x"))
        first.select(1)
        val second = library()
        assertEquals(listOf("A", "B"), second.state.value.albums.map { it.name })
        assertEquals(1, second.state.value.albums[0].photos.size)
        assertEquals(b, second.state.value.selected?.id)
    }

    @Test fun `places are off until the user turns them on`() {
        val lib = library()
        assertFalse(lib.showPlaces.value)
        lib.setShowPlaces(true)
        assertTrue(lib.showPlaces.value)
        assertTrue(library().showPlaces.value)
        lib.setShowPlaces(false)
        assertFalse(library().showPlaces.value)
    }

    @Test fun `nothing selected before any album exists`() {
        val lib = library()
        assertNull(lib.state.value.selected)
        assertTrue(lib.selectedFiles().isEmpty())
    }

    // ── The empty Photos page ─────────────────────────────────────────────────

    @Test fun `the empty state offers one Choose photos button that opens the picker`() {
        var opened = 0
        rule.setContent { AuraDockTheme { PhotosEmptyState(onChoose = { opened++ }) } }
        rule.onNodeWithText(CHOOSE_PHOTOS_LABEL).assertIsDisplayed()
        rule.onNodeWithTag(PHOTOS_CHOOSE_TAG).performClick()
        assertEquals(1, opened)
    }

    @Test fun `in the screensaver the empty state is a line of text without a button`() {
        rule.setContent { AuraDockTheme { PhotosEmptyState(onChoose = null) } }
        rule.onNodeWithText(EMPTY_NO_BUTTON_TEXT).assertIsDisplayed()
        rule.onNodeWithText(CHOOSE_PHOTOS_LABEL).assertDoesNotExist()
    }

    @Test fun `the Photos page of an album with no photos is the empty state`() {
        rule.setContent {
            AuraDockTheme {
                PhotosPage(album = null, fileOf = { File("none") }, timeMillis = 0L, use24Hour = true, showPlaces = false, onChoose = {})
            }
        }
        rule.onNodeWithText(CHOOSE_PHOTOS_LABEL).assertIsDisplayed()
    }
}
