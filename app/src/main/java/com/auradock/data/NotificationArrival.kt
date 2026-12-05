package com.auradock.data

import android.app.PendingIntent
import androidx.compose.ui.graphics.ImageBitmap

/**
 * A notification that just arrived and may pop up on the dock (Build 6). In memory only: the avatar is a bitmap held here and never written to
 * disk, and the content intent is the sending app's own PendingIntent, fired only when the user taps "Open".
 */
data class NotificationArrival(
    val key: String,
    val packageName: String,
    val appName: String,
    /** Who sent it (the notification title; the app name when there is none). */
    val title: String,
    /** The message text. Shown only when the user allowed message text. */
    val content: String,
    val postedAt: Long,
    /** The sender's photo, at most [MAX_AVATAR_PX] on a side; null: the dock draws the initial. */
    val avatar: ImageBitmap? = null,
    val contentIntent: PendingIntent? = null
)

/** The largest side, in pixels, of an avatar or caller photo kept in memory. */
const val MAX_AVATAR_PX = 192

/**
 * What the listener knows about a notification beyond the plain values in [RawNotification]: its content intent, and how to load the
 * sender's photo (slow, so it is only called, off the main thread, for a notification that pops up).
 */
class NotificationExtras(
    val contentIntent: PendingIntent? = null,
    val loadAvatar: (() -> ImageBitmap?)? = null
) {
    companion object {
        val NONE = NotificationExtras()
    }
}

/**
 * Whether a notification pops up on the dock: only a brand-new one ([isNew]: an update to one already showing never does), and only one
 * that got through Focus. "Through" is the session line's own rule ([com.auradock.sessions.classifyArrival]): a picked app always gets
 * through (that is what picking it means, and the dock turns Focus on by default), and so do a VIP and anyone Do Not Disturb lets through.
 * Only picked apps pop up (the same rule as the strip), so in practice that is every new one from a picked app. A held one never pops up;
 * it only counts, as the session line always did.
 */
fun shouldAnnounce(raw: RawNotification, pickedApps: Set<String>, vip: Boolean, isNew: Boolean): Boolean =
    isNew && isRelevant(raw, pickedApps) && countsAsThrough(raw, picked = raw.packageName in pickedApps, vip = vip)

/** The session line's "through": a picked app, a VIP, or nothing silenced it (Do Not Disturb is off or lets it through). */
private fun countsAsThrough(raw: RawNotification, picked: Boolean, vip: Boolean): Boolean =
    picked || vip || !raw.dndActive || raw.allowedByDnd

fun RawNotification.toArrival(avatar: ImageBitmap? = null, contentIntent: PendingIntent? = null): NotificationArrival =
    NotificationArrival(key, packageName, appName, title.ifBlank { appName }, text, postedAt, avatar, contentIntent)
