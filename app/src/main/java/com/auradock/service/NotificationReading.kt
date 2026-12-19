package com.auradock.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Person
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.auradock.data.CallSignals
import com.auradock.data.IncomingCall
import com.auradock.data.MAX_AVATAR_PX
import com.auradock.data.callSubtitle
import com.auradock.data.isIncomingCall
import com.auradock.data.isOngoingCall
import com.auradock.data.pickInCallActions
import com.auradock.data.pickCallActions

/**
 * Reads what Build 6 needs from a notification: the sender's photo for an arrival, and the call for the call screen. Nothing read here is
 * logged or written to disk; the photos are decoded into memory, at most [MAX_AVATAR_PX] on a side.
 */
object NotificationReading {

    /** Where the sender's photo is: the messaging-style sender, then the people list, then the large icon. Null: none (the dock draws the initial). */
    fun avatarIcon(notification: Notification): Icon? {
        val extras = notification.extras ?: return notification.getLargeIcon()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val messages = runCatching { extras.getParcelableArray(Notification.EXTRA_MESSAGES) }.getOrNull()
            messages?.reversed()?.forEach { message ->
                val sender = (message as? Bundle)?.let { runCatching { it.getParcelable<Parcelable>("sender_person") }.getOrNull() } as? Person
                sender?.icon?.let { return it }
            }
            val people = runCatching { extras.getParcelableArrayList<Parcelable>(Notification.EXTRA_PEOPLE_LIST) }.getOrNull()
            people?.forEach { person -> (person as? Person)?.icon?.let { return it } }
        }
        return notification.getLargeIcon()
    }

    /** Decodes [icon] into an in-memory bitmap no larger than [MAX_AVATAR_PX] on a side. Slow: call it off the main thread. */
    fun load(context: Context, icon: Icon?): ImageBitmap? = runCatching {
        val drawable = icon?.loadDrawable(context) ?: return null
        val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: MAX_AVATAR_PX
        val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: MAX_AVATAR_PX
        val scale = minOf(1f, MAX_AVATAR_PX.toFloat() / maxOf(w, h))
        drawable.toBitmap((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888).asImageBitmap()
    }.getOrNull()

    /** The plain facts [isIncomingCall] decides on. */
    fun callSignals(notification: Notification, ongoing: Boolean, dndActive: Boolean, matchesFilter: Boolean): CallSignals {
        val extras = notification.extras
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && extras?.containsKey(Notification.EXTRA_CALL_TYPE) == true) {
            extras.getInt(Notification.EXTRA_CALL_TYPE)
        } else null
        return CallSignals(
            callType = type,
            category = notification.category,
            ongoing = ongoing,
            hasFullScreenIntent = notification.fullScreenIntent != null,
            dndActive = dndActive,
            matchesFilter = matchesFilter
        )
    }

    /** The ringing call this notification stands for, or null when it is not one. The photo is left out: load it with [callPhotoIcon]. */
    fun incomingCall(key: String, packageName: String, notification: Notification, signals: CallSignals): IncomingCall? {
        val ringing = isIncomingCall(signals)
        if (!ringing && !isOngoingCall(signals)) return null
        val extras = notification.extras ?: Bundle.EMPTY
        var answer: PendingIntent? = null
        var decline: PendingIntent? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            answer = runCatching { extras.getParcelable<Parcelable>(Notification.EXTRA_ANSWER_INTENT) as? PendingIntent }.getOrNull()
            decline = runCatching { extras.getParcelable<Parcelable>(Notification.EXTRA_DECLINE_INTENT) as? PendingIntent }.getOrNull()
        }
        val actions = notification.actions.orEmpty().mapNotNull { a -> a.actionIntent?.let { (a.title?.toString().orEmpty()) to it } }
        val (pickedAnswer, pickedDecline) = if (ringing) pickCallActions(answer, decline, actions) else null to null
        var hangUp: PendingIntent? = null
        if (!ringing && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hangUp = runCatching { extras.getParcelable<Parcelable>(Notification.EXTRA_HANG_UP_INTENT) as? PendingIntent }.getOrNull()
        }
        val inCall = if (ringing) null else pickInCallActions(hangUp, actions)
        val name = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            .ifEmpty { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) callPerson(extras)?.name?.toString().orEmpty() else "" }
        return IncomingCall(
            key = key,
            packageName = packageName,
            callerName = name,
            subtitle = callSubtitle(extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()),
            answer = pickedAnswer,
            decline = pickedDecline,
            ongoing = !ringing,
            hangUp = inCall?.hangUp,
            speaker = inCall?.speaker,
            mute = inCall?.mute,
            muted = inCall?.muted,
            contentIntent = notification.contentIntent
        )
    }

    /** The caller's photo: the CallStyle person's icon, then the large icon. */
    fun callPhotoIcon(notification: Notification): Icon? =
        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) callPerson(notification.extras)?.icon else null) ?: notification.getLargeIcon()

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.S)
    private fun callPerson(extras: Bundle?): Person? {
        if (extras == null) return null
        return runCatching { extras.getParcelable<Parcelable>(Notification.EXTRA_CALL_PERSON) as? Person }.getOrNull()
    }
}
