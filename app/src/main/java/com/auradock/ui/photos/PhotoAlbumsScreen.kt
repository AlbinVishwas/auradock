package com.auradock.ui.photos

import com.auradock.ui.theme.AuraDockUi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import com.auradock.dock.photos.MAX_ALBUM_NAME
import com.auradock.dock.photos.PhotoAlbum
import com.auradock.ui.components.GlassSheet
import com.auradock.ui.components.GlassTextField
import com.auradock.ui.components.SecondaryButton
import com.auradock.ui.components.PrimaryButton
import com.auradock.ui.focus.SettingsCard
import com.auradock.ui.theme.AuraDockPhotos
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.theme.AuraDockUiType
import com.auradock.ui.components.EmptyState
import com.auradock.ui.components.ListRow
import com.auradock.ui.settings.Explain
import com.auradock.ui.settings.SettingsPage
import androidx.compose.material.icons.outlined.PhotoLibrary

/** Everything the albums screen shows. */
data class PhotoAlbumsUiState(val albums: List<PhotoAlbum> = emptyList(), val showPlaces: Boolean = false)

/** What the user can do on the albums screen. [onCreate] is given the typed name (blank is fine); the route then opens the picker for the new album. */
data class PhotoAlbumsActions(
    val onCreate: (String) -> Unit = {},
    val onAddPhotos: (albumId: String) -> Unit = {},
    val onRename: (albumId: String, name: String) -> Unit = { _, _ -> },
    val onDelete: (albumId: String) -> Unit = {},
    val onShowPlaces: (Boolean) -> Unit = {}
)

/** Test tags. */
const val ALBUM_NEW_TAG = "album_new"
const val ALBUM_ROW_TAG = "album_row"

private sealed interface AlbumSheet {
    data object Create : AlbumSheet
    data class Rename(val id: String, val name: String) : AlbumSheet
    data class Delete(val id: String, val name: String) : AlbumSheet
}

/**
 * The albums screen (Settings, Photos): the albums that the dock's Photos page swipes through. Add photos to one with the system photo picker, rename
 * it, delete it, make a new one, and the "Show photo places" switch. Stateless apart from which sheet is open.
 */
@Composable
fun PhotoAlbumsScreen(state: PhotoAlbumsUiState, actions: PhotoAlbumsActions, modifier: Modifier = Modifier) {
    var sheet by remember { mutableStateOf<AlbumSheet?>(null) }
    Box(modifier.fillMaxSize()) {
        SettingsPage("Photos") {
            SettingsCard("Albums") {
                Explain(
                    "On the dock, swipe sideways to the Photos page and up or down to change album. Photos are copied into AuraDock on this " +
                        "phone and never leave it. An album holds up to ${AuraDockPhotos.MaxPhotosPerAlbum}."
                )
                if (state.albums.isEmpty()) EmptyState(Icons.Outlined.PhotoLibrary, "No albums yet.")
                state.albums.forEach { album ->
                    AlbumRow(
                        album,
                        onAdd = { actions.onAddPhotos(album.id) },
                        onRename = { sheet = AlbumSheet.Rename(album.id, album.name) },
                        onDelete = { sheet = AlbumSheet.Delete(album.id, album.name) }
                    )
                }
                Box(Modifier.padding(top = AuraDockSpacing.md).testTag(ALBUM_NEW_TAG)) {
                    PrimaryButton(text = "New album", onClick = { sheet = AlbumSheet.Create }, icon = Icons.Outlined.AddPhotoAlternate)
                }
            }
            SettingsCard {
                ListRow(label = "Show photo places", checked = state.showPlaces, onCheckedChange = actions.onShowPlaces)
                Explain(
                    "Off by default. Shows where a photo was taken under the date, for photos that carry a location. " +
                        "The name comes from your phone's own location service, so nothing is sent by AuraDock."
                )
            }
        }
        when (val open = sheet) {
            null -> Unit
            AlbumSheet.Create -> NameSheet(title = "New album", initial = "", action = "Choose photos", onDone = { actions.onCreate(it); sheet = null }, onDismiss = { sheet = null })
            is AlbumSheet.Rename -> NameSheet(title = "Rename album", initial = open.name, action = "Save", onDone = { actions.onRename(open.id, it); sheet = null }, onDismiss = { sheet = null })
            is AlbumSheet.Delete -> GlassSheet(onDismiss = { sheet = null }) {
                Text(text = "Delete \"${open.name}\"?", style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary)
                Text(
                    text = "Its photos are removed from AuraDock. The originals in your gallery are not touched.",
                    style = AuraDockUiType.Body,
                    color = AuraDockUi.TextSecondary
                )
                PrimaryButton(text = "Delete", onClick = { actions.onDelete(open.id); sheet = null })
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { SecondaryButton(text = "Cancel", onClick = { sheet = null }) }
            }
        }
    }
}

@Composable
private fun AlbumRow(album: PhotoAlbum, onAdd: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit) {
    ListRow(
        label = album.name,
        modifier = Modifier.testTag(ALBUM_ROW_TAG),
        detail = if (album.photos.size == 1) "1 photo" else "${album.photos.size} photos",
        divider = true,
        trailing = {
            Row {
                RowIcon(Icons.Outlined.AddPhotoAlternate, "Add photos to ${album.name}", onAdd)
                RowIcon(Icons.Outlined.Edit, "Rename ${album.name}", onRename)
                RowIcon(Icons.Outlined.Delete, "Delete ${album.name}", onDelete)
            }
        }
    )
}

@Composable
private fun RowIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Box(Modifier.size(AuraDockSizes.touchTarget).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = label, tint = AuraDockUi.TextPrimary, modifier = Modifier.size(AuraDockUiDims.Icon))
    }
}

/** A sheet with a name field and one pill: for a new album and for renaming. The name is kept to [MAX_ALBUM_NAME] characters. */
@Composable
private fun NameSheet(title: String, initial: String, action: String, onDone: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial) }
    GlassSheet(onDismiss = onDismiss) {
        Text(text = title, style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary)
        GlassTextField(value = name, onValueChange = { name = it.take(MAX_ALBUM_NAME) }, hint = "Album name", onDone = { onDone(name) })
        PrimaryButton(text = action, onClick = { onDone(name) })
    }
}
