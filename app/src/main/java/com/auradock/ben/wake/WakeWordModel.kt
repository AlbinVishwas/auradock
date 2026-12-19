package com.auradock.ben.wake

import android.content.Context
import com.auradock.monitoring.Monitoring
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton

enum class WakeModelStatus { MISSING, DOWNLOADING, READY, FAILED }

/**
 * The speech files "Hey Ben" listens with (0.5.0): Vosk's small US English model (Apache 2.0, about 40 MB), fetched **once**, when the user turns "Listen for
 * 'Hey Ben'" on, so the app itself stays small for everyone else. The file is checked against a fixed SHA-256 before it is used, kept in the app's own
 * private storage (not backed up), and removed with the app. After this one download, listening needs no network: audio never leaves the phone.
 */
@Singleton
class WakeWordModel @Inject constructor(@ApplicationContext private val context: Context) {
    private val root get() = File(context.noBackupFilesDir, "vosk")

    /** Where the model is, when [isReady]. */
    val dir: File get() = File(root, "model")

    private val _status = MutableStateFlow(if (isReady()) WakeModelStatus.READY else WakeModelStatus.MISSING)
    val status: StateFlow<WakeModelStatus> = _status.asStateFlow()

    fun isReady(): Boolean = File(dir, "am/final.mdl").exists() && File(dir, "graph/HCLr.fst").exists()

    /** Downloads and unpacks the model. Safe to call again: it does nothing if ready or already running. */
    suspend fun download() {
        if (isReady()) { _status.value = WakeModelStatus.READY; return }
        if (_status.value == WakeModelStatus.DOWNLOADING) return
        _status.value = WakeModelStatus.DOWNLOADING
        val ok = withContext(Dispatchers.IO) { runCatching { fetch() }.getOrDefault(false) }
        _status.value = if (ok && isReady()) WakeModelStatus.READY else WakeModelStatus.FAILED
        Monitoring.breadcrumb("ben", if (ok) "wake_model_ready" else "wake_model_failed")
    }

    /** Back to "missing" after a failure, so the switch can try again. */
    fun reset() { if (_status.value == WakeModelStatus.FAILED) _status.value = if (isReady()) WakeModelStatus.READY else WakeModelStatus.MISSING }

    private fun fetch(): Boolean {
        root.deleteRecursively()
        root.mkdirs()
        val zip = File(root, "model.zip")
        val digest = MessageDigest.getInstance("SHA-256")
        val connection = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply { connectTimeout = 15_000; readTimeout = 30_000 }
        try {
            if (connection.responseCode != 200) return false
            DigestInputStream(connection.inputStream, digest).use { input -> zip.outputStream().use { input.copyTo(it) } }
        } finally {
            connection.disconnect()
        }
        if (hex(digest.digest()) != MODEL_SHA256) { zip.delete(); return false }
        val staging = File(root, "staging").apply { deleteRecursively(); mkdirs() }
        zip.inputStream().use { unzip(it, staging) }
        zip.delete()
        // The archive holds one folder (vosk-model-small-en-us-0.15): that folder becomes "model".
        val inner = staging.listFiles()?.singleOrNull { it.isDirectory } ?: return false
        return inner.renameTo(dir).also { staging.deleteRecursively() }
    }

    companion object {
        const val MODEL_URL = "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip"
        const val MODEL_SHA256 = "30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498"

        /** Unpacks [input] into [target]. An entry that would land outside [target] ("../x") is refused, so a bad archive cannot write elsewhere. */
        fun unzip(input: InputStream, target: File) {
            val base = target.canonicalFile
            ZipInputStream(input).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val out = File(base, entry.name).canonicalFile
                    require(out.path == base.path || out.path.startsWith(base.path + File.separator)) { "unsafe entry" }
                    if (entry.isDirectory) out.mkdirs() else {
                        out.parentFile?.mkdirs()
                        out.outputStream().use { zip.copyTo(it) }
                    }
                }
            }
        }

        private fun hex(bytes: ByteArray) = bytes.joinToString("") { "%02x".format(it) }
    }
}
