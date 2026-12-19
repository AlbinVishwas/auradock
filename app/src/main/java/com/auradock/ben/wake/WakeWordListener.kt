package com.auradock.ben.wake

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import com.auradock.monitoring.Monitoring
import org.vosk.LibVosk
import org.vosk.LogLevel
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File

/**
 * Listens for "hey ben" and nothing else (0.5.0), on the phone, with Vosk (open source, Apache 2.0). The recogniser is given a grammar of just that phrase,
 * so it can only ever answer "hey ben" or "unknown": it cannot transcribe anything else. The audio is read into a small buffer, handed to the recogniser and
 * dropped; it is not stored and is never sent anywhere. Stopping releases the microphone at once. [onHeard] runs on the listener's own thread.
 */
class WakeWordListener(private val modelDir: File, private val onHeard: () -> Unit) {
    @Volatile private var running = false
    private var thread: Thread? = null

    @SuppressLint("MissingPermission") // checked by the caller (WakeWordController) before the service starts
    fun start() {
        if (running) return
        running = true
        thread = Thread({
            var model: Model? = null
            var recognizer: Recognizer? = null
            var record: AudioRecord? = null
            try {
                LibVosk.setLogLevel(LogLevel.WARNINGS)
                model = Model(modelDir.absolutePath)
                recognizer = Recognizer(model, SAMPLE_RATE.toFloat(), GRAMMAR)
                val minBuffer = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
                record = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuffer, BUFFER_BYTES) * 2)
                if (record.state != AudioRecord.STATE_INITIALIZED) { Monitoring.breadcrumb("ben", "wake_mic_unavailable"); return@Thread }
                record.startRecording()
                val buffer = ByteArray(BUFFER_BYTES)
                while (running) {
                    val read = record.read(buffer, 0, buffer.size)
                    if (read <= 0) continue
                    val final = recognizer.acceptWaveForm(buffer, read)
                    val text = if (final) recognizer.result else recognizer.partialResult
                    if (heard(text)) {
                        recognizer.reset()
                        if (running) onHeard()
                    }
                }
            } catch (e: Throwable) {
                Log.w(TAG, "wake word stopped: ${e.javaClass.simpleName}")
                Monitoring.breadcrumb("ben", "wake_failed")
            } finally {
                runCatching { record?.stop() }
                runCatching { record?.release() }
                runCatching { recognizer?.close() }
                runCatching { model?.close() }
            }
        }, "BenWake").also { it.start() }
    }

    /** Stops listening and lets go of the microphone. Waits briefly for the thread, so the mic is free before Ben's own recogniser starts. */
    fun stop() {
        running = false
        thread?.let { runCatching { it.join(STOP_WAIT_MS) } }
        thread = null
    }

    companion object {
        private const val TAG = "BenWake"
        private const val SAMPLE_RATE = 16_000
        private const val BUFFER_BYTES = 4_096
        private const val STOP_WAIT_MS = 1_500L

        /** The only phrase the recogniser can answer with, plus "unknown" for everything else. */
        const val GRAMMAR = "[\"hey ben\", \"[unk]\"]"

        /** True if a Vosk answer (`{"text": "hey ben"}` or `{"partial": "hey ben"}`) is the wake phrase. */
        fun heard(json: String): Boolean = Regex("\"(?:text|partial)\"\\s*:\\s*\"([^\"]*)\"").find(json)?.groupValues?.get(1)?.trim() == "hey ben"
    }
}
