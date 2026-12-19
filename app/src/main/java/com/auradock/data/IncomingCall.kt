package com.auradock.data

import android.app.PendingIntent
import androidx.compose.ui.graphics.ImageBitmap

/**
 * The phone is ringing (Build 6): what the dock's call screen shows, read from the phone app's own call notification. In memory only; the
 * photo is never written to disk and nothing here is ever logged.
 */
data class IncomingCall(
    /** The call notification's key: the call ends for the dock when this notification goes, or stops being an incoming call. */
    val key: String,
    val packageName: String,
    val callerName: String,
    /** "Calling mobile…" as the phone app wrote it, or [DEFAULT_CALL_SUBTITLE]. */
    val subtitle: String,
    val photo: ImageBitmap? = null,
    val answer: PendingIntent? = null,
    val decline: PendingIntent? = null,
    /** True once the call is answered: the same notification, now with the in-call buttons. */
    val ongoing: Boolean = false,
    val hangUp: PendingIntent? = null,
    val speaker: PendingIntent? = null,
    val mute: PendingIntent? = null,
    /** Mute is on, as the phone app's own button says ("Unmute"); null when it does not say. */
    val muted: Boolean? = null,
    /** The call notification's own tap intent: the phone app's call screen (the keypad is there). */
    val contentIntent: PendingIntent? = null
)

const val DEFAULT_CALL_SUBTITLE = "Incoming call"

/** `Notification.CallStyle`'s call type for a call that is ringing (`Notification.CALL_TYPE_INCOMING`, API 31). */
const val CALL_TYPE_INCOMING = 1

/** The plain facts about a notification that say whether it is a ringing call, so the rule is unit-testable. */
data class CallSignals(
    /** `EXTRA_CALL_TYPE` (CallStyle, API 31+); null when the notification is not CallStyle. */
    val callType: Int?,
    val category: String?,
    val ongoing: Boolean,
    val hasFullScreenIntent: Boolean,
    /** Do Not Disturb is filtering right now. */
    val dndActive: Boolean,
    /** The ranking says this notification gets through the current filter. */
    val matchesFilter: Boolean
)

/**
 * A ringing call: a CallStyle notification of the incoming type, or (older dialers) a call-category notification that is not ongoing and has a
 * full-screen intent. Not limited to picked apps. When Do Not Disturb is filtering and this one does not get through, the phone is not
 * ringing, so neither is the dock.
 */
fun isIncomingCall(s: CallSignals): Boolean {
    if (s.dndActive && !s.matchesFilter) return false
    if (s.callType != null) return s.callType == CALL_TYPE_INCOMING
    return s.category == CATEGORY_CALL && !s.ongoing && s.hasFullScreenIntent
}

/** `Notification.CallStyle`'s call type for a call in progress (`Notification.CALL_TYPE_ONGOING`, API 31). */
const val CALL_TYPE_ONGOING = 2

/**
 * A call in progress: a CallStyle notification of the ongoing type, or (older dialers) an ongoing call-category notification. Not limited to
 * picked apps. Do Not Disturb does not matter: the user is on the call.
 */
fun isOngoingCall(s: CallSignals): Boolean {
    if (s.callType != null) return s.callType == CALL_TYPE_ONGOING
    return s.category == CATEGORY_CALL && s.ongoing
}

/** The in-call buttons a call notification offers, by what they are titled. */
data class InCallActions<T>(val hangUp: T?, val speaker: T?, val mute: T?, val muted: Boolean?)

/**
 * Which of an ongoing call's actions hang up, switch the speaker and mute: the CallStyle hang-up intent when it has one, otherwise the actions
 * titled "Hang up" / "End" / "Disconnect", "Speaker", "Mute" / "Unmute" (any case). A button the phone app does not offer is null, and the
 * dock does not draw it.
 */
fun <T> pickInCallActions(hangUp: T?, actions: List<Pair<String, T>>): InCallActions<T> {
    fun first(match: (String) -> Boolean): Pair<String, T>? = actions.firstOrNull { (title, _) -> match(title.trim().lowercase()) }
    val end = first { it.startsWith("hang") || it == "end" || it.startsWith("end ") || it.startsWith("disconnect") }
    val speaker = first { it.contains("speaker") }
    val mute = first { it.contains("mute") }
    return InCallActions(
        hangUp = hangUp ?: end?.second,
        speaker = speaker?.second,
        mute = mute?.second,
        muted = mute?.first?.trim()?.lowercase()?.startsWith("unmute")
    )
}

/** "4:07" for a call 247 seconds in, "1:02:03" past an hour. */
fun formatCallTime(seconds: Long): String {
    val s = seconds.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}

/** `Notification.CATEGORY_CALL`. */
const val CATEGORY_CALL = "call"

/**
 * Which of a call notification's actions answer and decline: the CallStyle intents when it has them, otherwise the actions titled
 * "Answer" / "Decline" (any case), otherwise by place (a two-button call notification has Decline first and Answer last).
 */
fun <T> pickCallActions(answer: T?, decline: T?, actions: List<Pair<String, T>>): Pair<T?, T?> {
    fun titled(vararg words: String): T? =
        actions.firstOrNull { (title, _) -> words.any { title.trim().equals(it, ignoreCase = true) } }?.second
    val a = answer ?: titled("Answer", "Accept") ?: actions.takeIf { it.size >= 2 }?.last()?.second
    val d = decline ?: titled("Decline", "Reject", "Hang up") ?: actions.takeIf { it.size >= 2 }?.first()?.second
    return a to d
}

/** The subtitle under the caller's name: the phone app's text, or "Incoming call" when it wrote none. */
fun callSubtitle(text: String?): String = text?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_CALL_SUBTITLE
