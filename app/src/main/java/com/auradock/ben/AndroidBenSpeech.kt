package com.auradock.ben

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Speech to text for Ben (0.5.0), done by the phone's own recogniser through [SpeechRecognizer]. AuraDock never records or stores audio: the
 * recogniser hands back text and that text is all that goes on. It asks for an **on-device** recogniser where the phone has one (Android 13+), and
 * otherwise asks the phone's recognition service to work offline when it can (`EXTRA_PREFER_OFFLINE`); a phone with neither uses the service's own
 * online recognition, under that service's own policy. Must be used on the main thread. Breadcrumbs carry codes only.
 */
class AndroidBenSpeech(private val context: Context) : BenSpeech {
    private val main = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null

    override val onDevice: Boolean
        get() = Build.VERSION.SDK_INT >= 33 && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

    override val available: Boolean
        get() = onDevice || SpeechRecognizer.isRecognitionAvailable(context)

    override fun start(done: (String) -> Unit, failed: (BenSpeechError) -> Unit) {
        stop()
        val made = if (onDevice && Build.VERSION.SDK_INT >= 33) SpeechRecognizer.createOnDeviceSpeechRecognizer(context) else SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = made
        made.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val words = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
                release(made)
                if (words.isEmpty()) failed(BenSpeechError.NOTHING_HEARD) else done(words)
            }

            override fun onError(error: Int) {
                release(made)
                failed(
                    when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> BenSpeechError.NOTHING_HEARD
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> BenSpeechError.BUSY
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS, SpeechRecognizer.ERROR_CLIENT -> BenSpeechError.UNAVAILABLE
                        else -> BenSpeechError.OTHER
                    }
                )
            }

            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        made.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        )
    }

    override fun stop() {
        recognizer?.let { release(it) }
    }

    private fun release(r: SpeechRecognizer) {
        if (recognizer === r) recognizer = null
        main.post { runCatching { r.cancel(); r.destroy() } }
    }
}
