package com.auradock.ui.photos

import com.auradock.ui.components.screenBackground
import com.auradock.ui.theme.AuraDockUi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.auradock.ui.components.AuraSheet
import com.auradock.ui.components.AuraSwitch
import com.auradock.ui.components.AuraTextField
import com.auradock.ui.components.BackArrow
import com.auradock.ui.components.GreyTextButton
import com.auradock.ui.components.PrimaryPill
import com.auradock.ui.focus.SettingsCard
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockPhotos
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockTypography
import com.auradock.ui.theme.fromScreenBottom
import com.auradock.ui.theme.fromScreenTop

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
    Box(modifier.fillMaxSize().screenBackground()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = AuraDockSpacing.mdl, end = AuraDockSpacing.mdl, top = fromScreenTop(AuraDockSpacing.xxl), bottom = fromScreenBottom(AuraDockSpacing.xxl - AuraDockSpacing.sm)),
            verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd + AuraDockSpacing.xxs)
        ) {
            BackArrow(Modifier.offset(x = -AuraDockSpacing.sm))
            Text(
                text = "Photos",
                color = AuraDockUi.TextPrimary,
                style = AuraDockTypography.StepTitle,
                modifier = Modifier.padding(start = AuraDockSpacing.sm, end = AuraDockSpacing.sm, bottom = AuraDockSpacing.smd - AuraDockSpacing.xxs)
            )
            SettingsCard {
                Text(text = "Albums", style = AuraDockTypography.CardTitle, color = AuraDockUi.TextPrimary)
                Text(
                    text = "On the dock, swipe sideways to the Photos page and up or down to change album. Photos are copied into AuraDock on this phone and never leave it. " +
                        "An album holds up to ${AuraDockPhotos.MaxPhotosPerAlbum}.",
                    style = AuraDockTypography.Meta,
                    color = AuraDockUi.TextSecondary,
                    modifier = Modifier.padding(top = AuraDockSpacing.xs)
                )
                state.albums.forEach { album ->
                    AlbumRow(
                        album,
                        onAdd = { actions.onAddPhotos(album.id) },
                        onRename = { sheet = AlbumSheet.Rename(album.id, album.name) },
                        onDelete = { sheet = AlbumSheet.Delete(album.id, album.name) }
                    )
                }
                Box(Modifier.padding(top = AuraDockSpacing.md).testTag(ALBUM_NEW_TAG)) {
                    PrimaryPill(text = "New album", onClick = { sheet = AlbumSheet.Create }, icon = Icons.Outlined.AddPhotoAlternate)
                }
            }
            SettingsCard {
                Row(horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.md), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(text = "Show photo places", style = AuraDockTypography.CardTitle, color = AuraDockUi.TextPrimary)
                        Text(
                            text = "Off by default. Shows where a photo was taken under the date, for photos that carry a location. " +
                                "The name comes from your phone's own location service, so nothing is sent by AuraDock.",
                            style = AuraDockTypography.Meta,
                            color = AuraDockUi.TextSecondary,
                            modifier = Modifier.padding(top = AuraDockSpacing.xs)
                        )
                    }
                    AuraSwitch(checked = state.showPlaces, onCheckedChange = actions.onShowPlaces)
                }
            }
        }
        when (val open = sheet) {
            null -> Unit
            AlbumSheet.Create -> NameSheet(title = "New album", initial = "", action = "Choose photos", onDone = { actions.onCreate(it); sheet = null }, onDismiss = { sheet = null })
            is AlbumSheet.Rename -> NameSheet(title = "Rename album", initial = open.name, action = "Save", onDone = { actions.onRename(open.id, it); sheet = null }, onDismiss = { sheet = null })
            is AlbumSheet.Delete -> AuraSheet(onDismiss = { sheet = null }) {
                Text(text = "Delete \"${open.name}\"?", style = AuraDockTypography.CardTitle, color = AuraDockUi.TextPrimary)
                Text(
                    text = "Its photos are removed from AuraDock. The originals in your gallery are not touched.",
                    style = AuraDockTypography.Meta,
                    color = AuraDockUi.TextSecondary
                )
                PrimaryPill(text = "Delete", onClick = { actions.onDelete(open.id); sheet = null })
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { GreyTextButton(text = "Cancel", onClick = { sheet = null }) }
            }
        }
    }
}

@Composable
private fun AlbumRow(album: PhotoAlbum, onAdd: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = AuraDockSpacing.smd).testTag(ALBUM_ROW_TAG),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = album.name, style = AuraDockTypography.RowLabel, color = AuraDockUi.TextPrimary, maxLines = 1)
            Text(
                text = if (album.photos.size == 1) "1 photo" else "${album.photos.size} photos",
                style = AuraDockTypography.Meta, color = AuraDockUi.TextSecondary
            )
        }
        RowIcon(Icons.Outlined.AddPhotoAlternate, "Add photos to ${album.name}", onAdd)
        RowIcon(Icons.Outlined.Edit, "Rename ${album.name}", onRename)
        RowIcon(Icons.Outlined.Delete, "Delete ${album.name}", onDelete)
    }
}

@Composable
private fun RowIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Box(Modifier.size(AuraDockSizes.touchTarget).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = label, tint = AuraDockUi.TextPrimary, modifier = Modifier.size(AuraDockSizes.icon))
    }
}

/** A sheet with a name field and one pill: for a new album and for renaming. The name is kept to [MAX_ALBUM_NAME] characters. */
@Composable
private fun NameSheet(title: String, initial: String, action: String, onDone: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial) }
    AuraSheet(onDismiss = onDismiss) {
        Text(text = title, style = AuraDockTypography.CardTitle, color = AuraDockUi.TextPrimary)
        AuraTextField(value = name, onValueChange = { name = it.take(MAX_ALBUM_NAME) }, hint = "Album name", onDone = { onDone(name) })
        PrimaryPill(text = action, onClick = { onDone(name) })
    }
}
