package com.auradock.ben.wake

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.core.content.ContextCompat
import com.auradock.ben.BenSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Decides, for the whole app, whether the phone is listening for "Hey Ben" (0.5.0). Each place that can show a dock (the app, the screensaver) calls
 * [update] with whether its dock is on screen and whether Ben's sheet is open; [WakeWordRules] says if the mic may be used, and the foreground service
 * is started or stopped to match. When the phrase is heard, [heard] fires after a soft tone and the dock that is on screen opens Ben listening.
 */
@Singleton
class WakeWordController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: BenSettings,
    val model: WakeWordModel
) {
    private val hosts = HashMap<String, WakeHost>()
    private var serviceOn = false

    private val _heard = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** "Hey Ben" was said while the dock was listening. */
    val heard: SharedFlow<Unit> = _heard.asSharedFlow()

    /** Call from the main thread whenever a host's dock or Ben's sheet appears or goes, or the setting, the mic or the model changes. */
    fun update(host: String, dockShowing: Boolean, benOpen: Boolean) {
        if (dockShowing || benOpen) hosts[host] = WakeHost(dockShowing, benOpen) else hosts.remove(host)
        reevaluate()
    }

    /** The setting, the microphone permission or the model changed: look again. */
    fun reevaluate() {
        val want = WakeWordRules.shouldListen(settings.heyBen.value, micAllowed(), model.isReady(), hosts.values)
        if (want == serviceOn) return
        serviceOn = want
        val intent = Intent(context, WakeWordService::class.java)
        if (want) ContextCompat.startForegroundService(context, intent) else context.stopService(intent)
    }

    fun micAllowed(): Boolean = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    internal fun onHeard() {
        // A soft tone, so the user knows Ben heard. It is played on the notification stream at a low volume.
        runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, TONE_VOLUME).startTone(ToneGenerator.TONE_PROP_ACK, TONE_MILLIS) }
        _heard.tryEmit(Unit)
    }

    /** Android refused to start the service from here: the next [reevaluate] tries again. */
    internal fun serviceRefused() { serviceOn = false }

    private companion object {
        const val TONE_VOLUME = 30
        const val TONE_MILLIS = 150
    }
}
