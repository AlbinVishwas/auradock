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
    val decline: PendingIntent? = null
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
