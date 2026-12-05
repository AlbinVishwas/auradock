package com.auradock.dock.photos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Geocoder
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import com.auradock.dock.boldTimeString
import com.auradock.ui.components.QuietPill
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockDockLayout
import com.auradock.ui.theme.AuraDockPhotos
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockTypography
import com.auradock.ui.theme.dockCaps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.random.Random

/** The files of the album the dock shows, for the Photo widget (set by [com.auradock.dock.DockScreen]; empty in thumbnails and previews). */
val LocalPhotoFiles = staticCompositionLocalOf { emptyList<File>() }

/** Test tags of the Photos page's parts. */
const val PHOTOS_EMPTY_TAG = "photos_empty"
const val PHOTOS_CHOOSE_TAG = "photos_choose"

const val CHOOSE_PHOTOS_LABEL = "Choose photos"
const val EMPTY_NO_BUTTON_TEXT = "Add photos in the AuraDock app"

/**
 * The Photos page (STANDBY_BUILDS Build 3): the album's photos full bleed, shuffled, with the time top left, the date (and, when allowed, the
 * place) bottom left, and a soft 20% black gradient under the bottom for legibility. With no photos it shows the empty state instead.
 * [onChoose] opens the photo picker; null where nothing can launch it (the screensaver), where the empty state is only a line of text.
 * It is drawn inside the dock's burn-in drift like every page, so the big static fill moves with it.
 */
@Composable
fun PhotosPage(
    album: PhotoAlbum?,
    fileOf: (PhotoEntry) -> File,
    timeMillis: Long,
    use24Hour: Boolean,
    showPlaces: Boolean,
    onChoose: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    if (album == null || album.photos.isEmpty()) {
        PhotosEmptyState(onChoose = onChoose, modifier = modifier)
        return
    }
    val files = remember(album) { album.photos.map(fileOf) }
    var shown by remember(album) { mutableIntStateOf(-1) }
    val context = LocalContext.current
    val entry = album.photos.getOrNull(shown)
    val place by produceState<String?>(null, entry, showPlaces) {
        value = null
        val e = entry
        if (showPlaces && e != null && e.hasLocation) value = lookUpPlace(context, e.lat!!, e.lon!!)
    }
    BoxWithConstraints(modifier.fillMaxSize().background(AuraDockColors.Background)) {
        val fixed = Density(LocalDensity.current.density, fontScale = 1f)
        PhotoSlideshow(files = files, intervalMs = AuraDockPhotos.ShuffleMs.toLong(), kenBurns = true, onShown = { shown = it })
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(AuraDockPhotos.GradientHeightShare)
                .background(Brush.verticalGradient(listOf(Color.Transparent, AuraDockPhotos.GradientEnd)))
        )
        val timeStyle = AuraDockPhotos.TimeStyle.copy(
            fontSize = with(fixed) { (constraints.maxHeight * AuraDockPhotos.TimeHeightShare).toSp() },
            lineHeight = with(fixed) { (constraints.maxHeight * AuraDockPhotos.TimeHeightShare).toSp() },
            color = AuraDockColors.DockText
        )
        Text(
            text = boldTimeString(timeMillis, use24Hour),
            style = timeStyle,
            maxLines = 1,
            modifier = Modifier.align(Alignment.TopStart).padding(horizontal = AuraDockDockLayout.screenPadding, vertical = AuraDockDockLayout.safeVertical)
        )
        Text(
            text = dockCaps(captionLine(photoDateLine(timeMillis), place)),
            style = AuraDockTypography.DockLabel,
            color = AuraDockColors.DockText,
            modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = AuraDockDockLayout.screenPadding, vertical = AuraDockDockLayout.safeVertical)
        )
    }
}

/**
 * No photos yet: one "Choose photos" button that opens the system photo picker. Where [onChoose] is null (the screensaver cannot open the
 * picker) it is a quiet line telling where to add them instead.
 */
@Composable
fun PhotosEmptyState(onChoose: (() -> Unit)?, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(AuraDockColors.Background).testTag(PHOTOS_EMPTY_TAG), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.md)) {
            if (onChoose != null) {
                Text(text = "No photos yet", style = AuraDockTypography.DockSecondary, color = AuraDockColors.DockSecondary, textAlign = TextAlign.Center)
                QuietPill(text = CHOOSE_PHOTOS_LABEL, onClick = onChoose, modifier = Modifier.testTag(PHOTOS_CHOOSE_TAG))
            } else {
                Text(text = EMPTY_NO_BUTTON_TEXT, style = AuraDockTypography.DockSecondary, color = AuraDockColors.DockSecondary, textAlign = TextAlign.Center)
            }
        }
    }
}

/** One photo being shown: its decoded bitmap and a number that tells it from the next (so each gets its own zoom). */
private class Slide(val id: Int, val index: Int, val bitmap: ImageBitmap)

/**
 * Shuffled photos filling the box, centre-cropped: every [intervalMs] the next one crossfades in over [AuraDockPhotos.CrossfadeMs]; with [kenBurns]
 * the current one zooms slowly from 1.00 to [AuraDockPhotos.ZoomEnd] over a shuffle's length. The zoom and the fade are `graphicsLayer` values read
 * while drawing, so they never recompose anything. The next photo is decoded off the main thread, at the box's size, before it is needed.
 */
@Composable
fun PhotoSlideshow(
    files: List<File>,
    intervalMs: Long,
    kenBurns: Boolean,
    modifier: Modifier = Modifier,
    onShown: (Int) -> Unit = {}
) {
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        val widthPx = constraints.maxWidth
        val heightPx = constraints.maxHeight
        var front by remember(files) { mutableStateOf<Slide?>(null) }
        var back by remember(files) { mutableStateOf<Slide?>(null) }
        val fade = remember(files) { Animatable(1f) }
        LaunchedEffect(files, widthPx, heightPx) {
            if (files.isEmpty()) return@LaunchedEffect
            val deck = ShuffleDeck(files.size, Random.Default)
            var id = 0
            suspend fun nextSlide(): Slide? {
                // An unreadable file is skipped; after one lap of failures there is nothing to show.
                repeat(files.size) {
                    val i = deck.next()
                    loadPhotoBitmap(files[i], widthPx, heightPx)?.let { return Slide(id++, i, it.asImageBitmap()) }
                }
                return null
            }
            val first = nextSlide() ?: return@LaunchedEffect
            front = first
            onShown(first.index)
            while (true) {
                delay(intervalMs)
                val next = nextSlide() ?: continue
                if (files.size == 1 && next.index == front?.index) continue
                back = front
                front = next
                onShown(next.index)
                fade.snapTo(0f)
                fade.animateTo(1f, tween(AuraDockPhotos.CrossfadeMs))
                back = null
            }
        }
        back?.let { slide -> key(slide.id) { SlideLayer(slide, kenBurns, Modifier) } }
        front?.let { slide -> key(slide.id) { SlideLayer(slide, kenBurns, Modifier.graphicsLayer { alpha = fade.value }) } }
    }
}

@Composable
private fun SlideLayer(slide: Slide, kenBurns: Boolean, modifier: Modifier) {
    // Milliseconds since this photo came in; the scale is a function of it ([kenBurnsScale]), applied in the draw layer.
    val elapsed = remember { Animatable(0f) }
    LaunchedEffect(kenBurns) {
        if (kenBurns) elapsed.animateTo(AuraDockPhotos.ShuffleMs.toFloat(), tween(AuraDockPhotos.ShuffleMs, easing = LinearEasing))
    }
    Image(
        bitmap = slide.bitmap,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.fillMaxSize().graphicsLayer {
            val scale = kenBurnsScale(elapsed.value.toLong())
            scaleX = scale
            scaleY = scale
        }
    )
}

/** Decodes [file] at about the [reqWidth] x [reqHeight] size (never larger than needed), off the main thread; null when it cannot be read. */
suspend fun loadPhotoBitmap(file: File, reqWidth: Int, reqHeight: Int): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, reqWidth, reqHeight) }
        BitmapFactory.decodeFile(file.path, options)
    }.getOrNull()
}

// ── The place name ───────────────────────────────────────────────────────────

private val placeCache = ConcurrentHashMap<String, String>() // "" = looked up, nothing found

/**
 * The place name for a photo's position, from the phone's own geocoder, or null when there is none (no geocoder on the phone, no answer, no
 * connection to whatever the phone's location service uses). Only asked when the user turned on "Show photo places". A place is looked up once
 * per area and kept for as long as the app runs; the position goes to the geocoder rounded to about 1 km; the position and the name are never logged or sent anywhere by AuraDock.
 */
suspend fun lookUpPlace(context: Context, rawLat: Double, rawLon: Double): String? {
    // Rounded to two decimals (about 1 km), as for the weather: a town name needs no more, and the exact spot never leaves the app.
    val lat = com.auradock.weather.roundedCoordinate(rawLat)
    val lon = com.auradock.weather.roundedCoordinate(rawLon)
    val key = "%.2f,%.2f".format(java.util.Locale.ROOT, lat, lon)
    placeCache[key]?.let { return it.ifEmpty { null } }
    if (!Geocoder.isPresent()) return null
    val geocoder = Geocoder(context.applicationContext, java.util.Locale.getDefault())
    val label = runCatching {
        val results: List<android.location.Address>? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<android.location.Address>) = cont.resume(addresses)
                        override fun onError(errorMessage: String?) = cont.resume(null)
                    })
                }
            } else withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION") geocoder.getFromLocation(lat, lon, 1)
            }
        results?.firstOrNull()?.let { placeLabel(it.locality, it.subAdminArea, it.adminArea, it.countryName) }
    }.getOrNull()
    placeCache[key] = label.orEmpty()
    return label
}

@com.auradock.ui.preview.PreviewLandscape
@Composable
private fun PhotosEmptyPreview() = com.auradock.ui.theme.AuraDockTheme { PhotosEmptyState(onChoose = {}) }

@com.auradock.ui.preview.PreviewLandscape
@Composable
private fun PhotosEmptyScreensaverPreview() = com.auradock.ui.theme.AuraDockTheme { PhotosEmptyState(onChoose = null) }
