package com.auradock.dock.photos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.auradock.ui.theme.AuraDockPhotos
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Copies one picked photo into [dest] (downscaled), and returns what to remember about it; null when it could not be read. */
fun interface PhotoImporter {
    fun import(uri: Uri, dest: File): PhotoEntry?
}

/**
 * The user's photo albums, shared by the app and the screensaver (one instance). The albums and the settings are in SharedPreferences
 * (`auradock_photos`, left out of backups together with the photos, which are private copies in `filesDir/photos/<album>/`); everything
 * is on the phone and nothing is logged.
 */
@Singleton
class PhotoLibrary @Inject constructor(@ApplicationContext private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val root = File(context.filesDir, "photos")

    /** How a picked photo is copied; replaced in tests. */
    internal var importer: PhotoImporter = PhotoImporter { uri, dest -> importPhoto(context, uri, dest) }

    private val _state = MutableStateFlow(decodeLibrary(prefs.getString(KEY_LIBRARY, null)))
    val state: StateFlow<PhotoLibraryState> = _state.asStateFlow()

    private val _showPlaces = MutableStateFlow(prefs.getBoolean(KEY_SHOW_PLACES, false))

    /** "Show photo places": the place a photo was taken under the date, when the photo carries it. Off until the user turns it on. */
    val showPlaces: StateFlow<Boolean> = _showPlaces.asStateFlow()

    fun setShowPlaces(show: Boolean) {
        _showPlaces.value = show
        prefs.edit().putBoolean(KEY_SHOW_PLACES, show).apply()
    }

    /** The copy of [entry] in album [albumId]. */
    fun fileOf(albumId: String, entry: PhotoEntry): File = File(File(root, albumId), entry.file)

    /** The files of the album shown on the Photos page (and in the Photo widget). */
    fun selectedFiles(): List<File> = _state.value.selected?.let { a -> a.photos.map { fileOf(a.id, it) } }.orEmpty()

    /** Adds an empty album called [name] (a blank name becomes "Album N") and returns its id. */
    @Synchronized
    fun createAlbum(name: String): String {
        val id = UUID.randomUUID().toString()
        commit(_state.value.withAlbum(id, name))
        return id
    }

    @Synchronized
    fun rename(albumId: String, name: String) = commit(_state.value.renamed(albumId, name))

    /** Deletes the album and its private copies. */
    @Synchronized
    fun delete(albumId: String) {
        commit(_state.value.deleted(albumId))
        File(root, albumId).deleteRecursively()
    }

    @Synchronized
    fun removePhoto(albumId: String, file: String) {
        commit(_state.value.withoutPhoto(albumId, file))
        fileOf(albumId, PhotoEntry(file)).delete()
    }

    /** A swipe on the Photos page: the album at [index] is now the one shown. */
    @Synchronized
    fun select(index: Int) = commit(_state.value.selectingIndex(index))

    /** Copies run here, not in the activity's scope: returning from the picker can recreate the activity, which would cancel the copy halfway. */
    private val copyScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)

    /** [addPhotos] without waiting: what the picker's result calls. */
    fun addPhotosInBackground(albumId: String?, uris: List<Uri>) {
        if (uris.isEmpty()) return
        // A copy that takes longer than the aura's threshold shows "Bringing in your photos" over the app; it blooms only if photos came in.
        com.auradock.ui.aura.AuraWaits.app.run(
            scope = copyScope,
            status = IMPORT_STATUS,
            resultOf = { added: Int -> if (added > 0) importResult(added) else null },
            block = { runCatching { addPhotos(albumId, uris) }.getOrDefault(0) },
            onDone = { added -> android.util.Log.d("PhotoLibrary", "added $added of ${uris.size}") } // counts only
        )
    }

    /**
     * Copies the picked [uris] into album [albumId] (null: the shown album, made when there is none) on a background thread, up to the album's room,
     * and returns how many were added. A photo that cannot be read is skipped.
     */
    suspend fun addPhotos(albumId: String?, uris: List<Uri>): Int = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext 0
        val target = albumId ?: _state.value.selected?.id ?: createAlbum(DEFAULT_ALBUM)
        val album = _state.value.albums.firstOrNull { it.id == target } ?: return@withContext 0
        val room = (AuraDockPhotos.MaxPhotosPerAlbum - album.photos.size).coerceAtLeast(0)
        val dir = File(root, target).apply { mkdirs() }
        val entries = uris.take(room).mapNotNull { uri ->
            val dest = File(dir, UUID.randomUUID().toString() + ".jpg")
            runCatching { importer.import(uri, dest) }
                .onFailure { android.util.Log.w("PhotoLibrary", "import failed: ${it.javaClass.simpleName}") } // the error type only, never the photo
                .getOrNull() ?: run { dest.delete(); null }
        }
        synchronized(this@PhotoLibrary) { commit(_state.value.withPhotos(target, entries).first) }
        entries.size
    }

    private fun commit(next: PhotoLibraryState) {
        _state.value = next
        prefs.edit().putString(KEY_LIBRARY, encodeLibrary(next)).apply()
    }

    companion object {
        const val PREFS_NAME = "auradock_photos"
        private const val KEY_LIBRARY = "library"
        private const val KEY_SHOW_PLACES = "show_places"

        /** The aura's lines while photos are copied in, and after (0.4.2). */
        const val IMPORT_STATUS = "Bringing in your photos"
        fun importResult(added: Int): String = if (added == 1) "1 photo added" else "$added photos added"

        /** The album made when photos are chosen from an empty dock. */
        const val DEFAULT_ALBUM = "Photos"
    }
}

/**
 * Reads the picked photo at [uri], turns it upright (EXIF), shrinks it to [AuraDockPhotos.MaxEdgePx] on the long side and writes it to [dest] as a
 * JPEG. The location is read from the picked file's EXIF when it has one (the system photo picker usually removes it) and is kept only in the
 * library on the phone. Returns null for something that is not a readable image.
 */
internal fun importPhoto(context: Context, uri: Uri, dest: File): PhotoEntry? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    // Reading only the bounds always returns a null bitmap, so only a stream that cannot be opened means "not readable".
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds); Unit } ?: return null
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val options = BitmapFactory.Options().apply {
        inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, AuraDockPhotos.MaxEdgePx, AuraDockPhotos.MaxEdgePx)
    }
    val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null

    var orientation = ExifInterface.ORIENTATION_NORMAL
    var latLong: FloatArray? = null
    runCatching {
        resolver.openInputStream(uri)?.use { stream ->
            val exif = ExifInterface(stream)
            orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            latLong = FloatArray(2).takeIf { exif.getLatLong(it) }
        }
    }

    val (w, _) = fitWithin(decoded.width, decoded.height, AuraDockPhotos.MaxEdgePx)
    val scale = w.toFloat() / decoded.width
    val degrees = exifRotationDegrees(orientation)
    val matrix = Matrix().apply {
        if (degrees != 0) postRotate(degrees.toFloat())
        if (w != decoded.width) postScale(scale, scale)
    }
    val out = if (matrix.isIdentity) decoded else Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    dest.outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, AuraDockPhotos.JpegQuality, it) }
    if (out !== decoded) decoded.recycle()
    out.recycle()
    return PhotoEntry(dest.name, latLong?.get(0)?.toDouble(), latLong?.get(1)?.toDouble())
}
