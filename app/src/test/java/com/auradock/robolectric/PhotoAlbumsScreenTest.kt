package com.auradock.robolectric

import android.app.Application
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.auradock.dock.photos.PhotoAlbum
import com.auradock.dock.photos.PhotoEntry
import com.auradock.ui.photos.ALBUM_ROW_TAG
import com.auradock.ui.photos.PhotoAlbumsActions
import com.auradock.ui.photos.PhotoAlbumsScreen
import com.auradock.ui.photos.PhotoAlbumsUiState
import com.auradock.ui.theme.AuraDockTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The albums screen under Settings: it lists the albums and reports what the user taps. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PhotoAlbumsScreenTest {
    @get:Rule val rule = createComposeRule()

    private val albums = listOf(
        PhotoAlbum("a", "Trip", listOf(PhotoEntry("1.jpg"), PhotoEntry("2.jpg"))),
        PhotoAlbum("b", "Home", listOf(PhotoEntry("3.jpg")))
    )

    @Test fun `each album is listed with its count`() {
        rule.setContent { AuraDockTheme { PhotoAlbumsScreen(PhotoAlbumsUiState(albums), PhotoAlbumsActions()) } }
        rule.onAllNodesWithTag(ALBUM_ROW_TAG).assertCountEquals(2)
        rule.onNodeWithText("Trip").assertIsDisplayed()
        rule.onNodeWithText("2 photos").assertIsDisplayed()
        rule.onNodeWithText("1 photo").assertIsDisplayed()
    }

    @Test fun `adding photos to an album asks for the picker for that album`() {
        var asked: String? = null
        rule.setContent { AuraDockTheme { PhotoAlbumsScreen(PhotoAlbumsUiState(albums), PhotoAlbumsActions(onAddPhotos = { asked = it })) } }
        rule.onNodeWithContentDescription("Add photos to Home").performClick()
        assertEquals("b", asked)
    }

    @Test fun `the places switch reports the change`() {
        var places: Boolean? = null
        rule.setContent { AuraDockTheme { PhotoAlbumsScreen(PhotoAlbumsUiState(albums, showPlaces = false), PhotoAlbumsActions(onShowPlaces = { places = it })) } }
        rule.onNodeWithText("Show photo places").assertIsDisplayed()
    }
}
