package com.auradock.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.auradock.dock.DockTemplate
import com.auradock.dock.DockUiState
import com.auradock.dock.FaceAccents
import com.auradock.ui.theme.AuraDockGallery
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.theme.BoldPalette
import kotlinx.coroutines.delay
import java.util.Calendar

/** What a template's still picture depends on: its settings and what it shows, and the date, but not the passing minutes. */
internal data class SnapshotKey(val state: DockUiState, val accent: BoldPalette?, val use24Hour: Boolean, val fontScale: Float)

internal fun snapshotKey(template: DockTemplate, state: DockUiState, use24Hour: Boolean, fontScale: Float): SnapshotKey {
    val day = Calendar.getInstance().apply {
        timeInMillis = state.timeMillis
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    return SnapshotKey(state.copy(timeMillis = day, accents = FaceAccents()), state.accents.picked(template), use24Hour, fontScale)
}

/** One picture per template, for as long as the app lives. */
private val snapshots = mutableStateMapOf<DockTemplate, Pair<SnapshotKey, ImageBitmap>>()

/**
 * A template in the grid (0.4.6): the dock is drawn once, kept as a bitmap, and the bitmap is shown from then on, until the template's
 * settings change. The template's own page keeps the live preview.
 */
@Composable
internal fun DockSnapshot(template: DockTemplate, state: DockUiState, modifier: Modifier = Modifier) {
    val use24Hour = android.text.format.DateFormat.is24HourFormat(LocalContext.current)
    val key = snapshotKey(template, state, use24Hour, LocalDensity.current.fontScale)
    val cached = snapshots[template]?.takeIf { it.first == key }?.second
    if (cached != null) {
        Image(cached, contentDescription = null, modifier = modifier.fillMaxWidth().aspectRatio(AuraDockUiDims.DockPreviewRatio)
            .semantics { contentDescription = "${template.label} preview" })
        return
    }
    val layer = rememberGraphicsLayer()
    Box(modifier.drawWithContent {
        layer.record { this@drawWithContent.drawContent() }
        drawLayer(layer)
    }) {
        DockPicture(template, state)
    }
    LaunchedEffect(key) {
        delay(AuraDockGallery.snapshotSettleMs) // the picture has been laid out and drawn
        // A phone that cannot read the layer back keeps drawing the dock, as before.
        runCatching { layer.toImageBitmap() }.onSuccess { snapshots[template] = key to it }
    }
}
