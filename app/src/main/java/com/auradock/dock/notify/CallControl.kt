package com.auradock.dock.notify

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat
import com.auradock.data.IncomingCall
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * What the dock asks of the phone's call stack (0.5.0), behind an interface so the rules below are unit-testable.
 *
 * Only the answer and the hang-up use `TelecomManager` (they need `ANSWER_PHONE_CALLS`, asked at first use). `showInCallScreen` needs
 * `READ_PHONE_STATE` (checked on Android 16: it throws without it), which AuraDock does not take, so the keypad is reached through the call
 * notification's own tap intent instead. Adding or merging a call needs the default-dialer role, which AuraDock does not take either.
 */
interface TelecomCalls {
    /** `ANSWER_PHONE_CALLS` is granted, so [accept] and [end] may be called. */
    val canControl: Boolean
    fun accept(): Boolean
    fun end(): Boolean
}

class SystemTelecomCalls(private val context: Context) : TelecomCalls {
    private val telecom get() = context.getSystemService(TelecomManager::class.java)

    override val canControl: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.ANSWER_PHONE_CALLS) == PackageManager.PERMISSION_GRANTED

    @android.annotation.SuppressLint("MissingPermission")
    override fun accept(): Boolean = canControl && runCatching { telecom?.acceptRingingCall(); true }.getOrDefault(false)

    @android.annotation.SuppressLint("MissingPermission")
    override fun end(): Boolean = canControl && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && runCatching { telecom?.endCall() == true }.getOrDefault(false)
}

/** Mute and speaker, as the phone reports them. */
interface CallAudio {
    val muted: Boolean
    val speaker: Boolean

    /** Turns the microphone mute on or off. True when the phone now says what was asked; false when it ignored the request. */
    fun setMuted(on: Boolean): Boolean

    /** Same for the speaker. */
    fun setSpeaker(on: Boolean): Boolean
}

/**
 * Mute with the audio manager's microphone mute; the speaker with `setCommunicationDevice` on Android 12 and later, `setSpeakerphoneOn` below.
 * Both read the state back, so a phone that ignores the request is noticed and the button can be hidden.
 */
class SystemCallAudio(context: Context) : CallAudio {
    private val audio = context.getSystemService(AudioManager::class.java)

    override val muted: Boolean get() = audio?.isMicrophoneMute == true

    override val speaker: Boolean
        get() {
            val am = audio ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) am.communicationDevice?.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            else @Suppress("DEPRECATION") am.isSpeakerphoneOn
        }

    override fun setMuted(on: Boolean): Boolean {
        val am = audio ?: return false
        runCatching { am.isMicrophoneMute = on }
        return am.isMicrophoneMute == on
    }

    override fun setSpeaker(on: Boolean): Boolean {
        val am = audio ?: return false
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // Off means the earpiece; a phone with none (a tablet, the emulator) cannot leave the speaker, so the read-back below says so.
                val want = if (on) AudioDeviceInfo.TYPE_BUILTIN_SPEAKER else AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
                val device = am.availableCommunicationDevices.firstOrNull { it.type == want }
                if (device != null) am.setCommunicationDevice(device) else if (!on) am.clearCommunicationDevice()
            } else @Suppress("DEPRECATION") { am.isSpeakerphoneOn = on }
        }
        return speaker == on
    }
}

/** What the in-call buttons show: which of them this phone supports, and the state of the two toggles. */
data class CallControlsState(
    val muted: Boolean = false,
    val speaker: Boolean = false,
    val muteSupported: Boolean = true,
    val speakerSupported: Boolean = true,
    val keypadSupported: Boolean = true
)

/**
 * Runs the call screen's buttons (0.5.0). The phone app's own call-notification actions come first, as before; the call stack is the fallback.
 *
 * Why a fallback: the notification actions are other apps' `PendingIntent`s, started from the dock. In the screensaver the app has no visible
 * activity, so Android 14 and later may refuse an activity start, and the send is silent: the button did nothing. So after the intent is sent
 * the call is watched for [graceMs]; if it is still ringing (or the intent was missing or failed), `TelecomManager` takes over when
 * `ANSWER_PHONE_CALLS` is granted, and when it is not, [onPermissionNeeded] lets the screen ask once with a reason.
 */
class CallActionRunner(
    private val scope: CoroutineScope,
    private val send: (PendingIntent?) -> Boolean,
    private val telecom: TelecomCalls,
    private val audio: CallAudio,
    /** The call's key while that call is still ringing, or null once it is answered, declined or gone. */
    private val ringingKey: () -> String?,
    private val onPermissionNeeded: () -> Unit,
    private val graceMs: Long = GRACE_MS,
    initial: CallControlsState = CallControlsState()
) {
    // A button the phone ignored once stays hidden until the app's process ends; the next start tries it again.
    private val _controls = MutableStateFlow(initial)
    val controls: StateFlow<CallControlsState> = _controls.asStateFlow()

    fun answer(call: IncomingCall) = run(call, call.answer) { telecom.accept() }

    fun decline(call: IncomingCall) = run(call, call.decline) { telecom.end() }

    /** End call on a call in progress. */
    fun hangUp(call: IncomingCall) {
        if (!send(call.hangUp)) fallback { telecom.end() }
    }

    private fun run(call: IncomingCall, intent: PendingIntent?, viaTelecom: () -> Boolean) {
        if (!send(intent)) { fallback(viaTelecom); return }
        scope.launch {
            delay(graceMs)
            if (ringingKey() == call.key) fallback(viaTelecom)
        }
    }

    private fun fallback(viaTelecom: () -> Boolean) {
        if (telecom.canControl) viaTelecom() else onPermissionNeeded()
    }

    /** Reads the phone's mute and speaker state (call when a call screen appears). */
    fun refresh() { _controls.value = _controls.value.copy(muted = audio.muted, speaker = audio.speaker) }

    private fun update(state: CallControlsState) { _controls.value = state }

    fun toggleMute() {
        val want = !_controls.value.muted
        if (audio.setMuted(want)) refresh() else update(_controls.value.copy(muteSupported = false))
    }

    fun toggleSpeaker() {
        val want = !_controls.value.speaker
        if (audio.setSpeaker(want)) refresh() else update(_controls.value.copy(speakerSupported = false))
    }

    /** Keypad: the phone app's own call screen, from the call notification's tap intent; it has the keypad. Hidden when the phone app gives none. */
    fun keypad(call: IncomingCall) { if (!send(call.contentIntent)) update(_controls.value.copy(keypadSupported = false)) }

    companion object {
        /** How long a sent Answer or Decline may leave the call ringing before the call stack is tried. */
        const val GRACE_MS = 1_200L
    }
}

/** Debug builds only: makes the phone app's call intents look missing, to try the call stack fallback. Never set in release. */
object CallDebug {
    @Volatile var skipIntents = false
}
