package com.auradock.dock.photos

import com.auradock.ui.theme.AuraDockPhotos
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.random.Random

/*
 * Photos (STANDBY_BUILDS Build 3): the pure parts. Albums are pickable sets of photos; each photo is a downscaled JPEG copy inside the app's
 * private storage (`filesDir/photos/<album id>/<file>`), so nothing depends on the picker's temporary access and nothing leaves the phone.
 * Nothing here ever reaches a log, Sentry or analytics: not a name, a place or a path.
 */

/** One photo of an album: the copy's file name, and where it was taken when the picked file said so (kept on the phone only). */
data class PhotoEntry(val file: String, val lat: Double? = null, val lon: Double? = null) {
    val hasLocation: Boolean get() = lat != null && lon != null
}

data class PhotoAlbum(val id: String, val name: String, val photos: List<PhotoEntry> = emptyList())

/** All the albums, and which one the Photos page (and the Photo widget) shows. */
data class PhotoLibraryState(val albums: List<PhotoAlbum> = emptyList(), val selectedId: String? = null) {
    /** The album shown: the selected one, else the first (or none). */
    val selected: PhotoAlbum? get() = albums.firstOrNull { it.id == selectedId } ?: albums.firstOrNull()

    /** Its place in [albums] (0 when there are none), which is the album stack's position on the Photos page. */
    val selectedIndex: Int get() = albums.indexOfFirst { it.id == selected?.id }.coerceAtLeast(0)
}

/** The longest an album's name may be. */
const val MAX_ALBUM_NAME = 40

/** What the user typed as a name, tidied: trimmed, cut to [MAX_ALBUM_NAME]; blank becomes "Album N" (N counts the albums, so it is the next number). */
fun albumNameOrDefault(typed: String, albumCount: Int): String =
    typed.trim().take(MAX_ALBUM_NAME).trim().ifEmpty { "Album ${albumCount + 1}" }

/** A new, empty album at the end. It becomes the selected one when there was none. */
fun PhotoLibraryState.withAlbum(id: String, name: String): PhotoLibraryState =
    copy(albums = albums + PhotoAlbum(id, albumNameOrDefault(name, albums.size)), selectedId = selectedId ?: id)

fun PhotoLibraryState.renamed(id: String, name: String): PhotoLibraryState =
    copy(albums = albums.map { if (it.id == id) it.copy(name = albumNameOrDefault(name, albums.indexOfFirst { a -> a.id == id })) else it })

/** Without album [id]; if it was the selected one, the one that took its place (or the new last one) is. */
fun PhotoLibraryState.deleted(id: String): PhotoLibraryState {
    val at = albums.indexOfFirst { it.id == id }
    if (at < 0) return this
    val rest = albums - albums[at]
    val keep = if (selectedId == id || selected?.id == id) rest.getOrNull(at.coerceAtMost(rest.lastIndex))?.id else selectedId
    return copy(albums = rest, selectedId = keep)
}

/** [entries] added to the end of album [id], up to [AuraDockPhotos.MaxPhotosPerAlbum]. Returns the new state and how many were kept. */
fun PhotoLibraryState.withPhotos(id: String, entries: List<PhotoEntry>): Pair<PhotoLibraryState, Int> {
    val album = albums.firstOrNull { it.id == id } ?: return this to 0
    val room = (AuraDockPhotos.MaxPhotosPerAlbum - album.photos.size).coerceAtLeast(0)
    val kept = entries.take(room)
    return copy(albums = albums.map { if (it.id == id) it.copy(photos = it.photos + kept) else it }) to kept.size
}

fun PhotoLibraryState.withoutPhoto(id: String, file: String): PhotoLibraryState =
    copy(albums = albums.map { if (it.id == id) it.copy(photos = it.photos.filterNot { p -> p.file == file }) else it })

/** Selects the album at [index] of [albums] (ignored when out of range). */
fun PhotoLibraryState.selectingIndex(index: Int): PhotoLibraryState =
    albums.getOrNull(index)?.let { copy(selectedId = it.id) } ?: this

// ── Saved form ──────────────────────────────────────────────────────────────

/** The library as JSON (built by hand, so shrinking the app cannot rename its fields). */
fun encodeLibrary(state: PhotoLibraryState): String {
    val root = JsonObject()
    state.selectedId?.let { root.addProperty("selected", it) }
    val albums = JsonArray()
    state.albums.forEach { a ->
        val o = JsonObject()
        o.addProperty("id", a.id)
        o.addProperty("name", a.name)
        val photos = JsonArray()
        a.photos.forEach { p ->
            val po = JsonObject()
            po.addProperty("file", p.file)
            p.lat?.let { po.addProperty("lat", it) }
            p.lon?.let { po.addProperty("lon", it) }
            photos.add(po)
        }
        o.add("photos", photos)
        albums.add(o)
    }
    root.add("albums", albums)
    return root.toString()
}

/** Reads it back; anything missing or broken gives an empty library rather than an error, so a bad file cannot break the dock. */
fun decodeLibrary(stored: String?): PhotoLibraryState {
    if (stored.isNullOrBlank()) return PhotoLibraryState()
    return runCatching {
        val root = JsonParser.parseString(stored).asJsonObject
        val albums = root.getAsJsonArray("albums").mapNotNull { element ->
            val o = element.asJsonObject
            val id = o.get("id")?.asString?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val photos = o.getAsJsonArray("photos")?.mapNotNull { pe ->
                val po = pe.asJsonObject
                val file = po.get("file")?.asString?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                PhotoEntry(file, po.get("lat")?.takeUnless { it.isJsonNull }?.asDouble, po.get("lon")?.takeUnless { it.isJsonNull }?.asDouble)
            }.orEmpty()
            PhotoAlbum(id, o.get("name")?.asString.orEmpty().ifBlank { "Album" }, photos)
        }
        PhotoLibraryState(albums, root.get("selected")?.takeUnless { it.isJsonNull }?.asString)
    }.getOrDefault(PhotoLibraryState())
}

// ── Shuffle and Ken Burns ───────────────────────────────────────────────────

/**
 * The order photos come in: every photo once, shuffled, then a fresh shuffle whose first photo is never the one just shown. A single photo
 * stays itself; an empty album gives nothing.
 */
class ShuffleDeck(private val count: Int, private val random: Random = Random.Default) {
    private var order: List<Int> = emptyList()
    private var next = 0
    private var last = -1

    /** The index of the next photo to show, or -1 when there are none. */
    fun next(): Int {
        if (count <= 0) return -1
        if (next >= order.size) {
            var fresh = (0 until count).shuffled(random)
            if (count > 1 && fresh.first() == last) fresh = fresh.drop(1) + fresh.first()
            order = fresh
            next = 0
        }
        return order[next++].also { last = it }
    }
}

/** How long, in ms, the current photo has been showing -> the Ken Burns scale: 1.00 at the start, [AuraDockPhotos.ZoomEnd] after [durationMs], and it stays there. */
fun kenBurnsScale(elapsedMs: Long, durationMs: Long = AuraDockPhotos.ShuffleMs.toLong()): Float {
    val progress = (elapsedMs.toFloat() / durationMs).coerceIn(0f, 1f)
    return 1f + (AuraDockPhotos.ZoomEnd - 1f) * progress
}

// ── Reading a picked photo ──────────────────────────────────────────────────

/**
 * The `inSampleSize` for decoding a [srcWidth] x [srcHeight] image so it is still at least [reqWidth] x [reqHeight] (a power of two, as the
 * decoder wants). Never below 1; an unknown size decodes whole.
 */
fun sampleSizeFor(srcWidth: Int, srcHeight: Int, reqWidth: Int, reqHeight: Int): Int {
    if (srcWidth <= 0 || srcHeight <= 0 || reqWidth <= 0 || reqHeight <= 0) return 1
    var sample = 1
    while (srcWidth / (sample * 2) >= reqWidth && srcHeight / (sample * 2) >= reqHeight) sample *= 2
    return sample
}

/** How many degrees clockwise a photo with EXIF orientation [orientation] (1..8) must be turned to stand upright (the mirrored ones are rare and left alone). */
fun exifRotationDegrees(orientation: Int): Int = when (orientation) {
    6, 5 -> 90
    3, 4 -> 180
    8, 7 -> 270
    else -> 0
}

/** [width] x [height] shrunk so the longer side is at most [maxEdge], keeping the shape; never enlarged. */
fun fitWithin(width: Int, height: Int, maxEdge: Int): Pair<Int, Int> {
    val longest = maxOf(width, height)
    if (longest <= maxEdge || longest <= 0) return width to height
    val scale = maxEdge.toFloat() / longest
    return maxOf(1, (width * scale).toInt()) to maxOf(1, (height * scale).toInt())
}

// ── The words on the page ───────────────────────────────────────────────────

/** The date line at the bottom left, in small caps: "THU 8 DEC". */
fun photoDateLine(millis: Long, zone: ZoneId = ZoneId.systemDefault(), locale: Locale = Locale.getDefault()): String =
    DateTimeFormatter.ofPattern("EEE d MMM", locale).format(Instant.ofEpochMilli(millis).atZone(zone)).uppercase(locale).replace(".", "")

/** The place name to show from what a geocoder returned: the town or city, else the county, else the region, else the country; null when it gave nothing. */
fun placeLabel(locality: String?, subAdminArea: String?, adminArea: String?, country: String?): String? =
    listOf(locality, subAdminArea, adminArea, country).firstOrNull { !it.isNullOrBlank() }?.trim()

/** The line under the time of day: the date, and after it the place when there is one ("THU 8 DEC", "THU 8 DEC  ·  LISBON"). */
fun captionLine(date: String, place: String?, locale: Locale = Locale.getDefault()): String =
    if (place.isNullOrBlank()) date else "$date  ·  ${place.uppercase(locale)}"
