package com.auradock.data

import android.util.Log
import com.auradock.focus.FocusSettings
import com.auradock.focus.vip.isFromVip
import com.auradock.sessions.SessionTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The notifications from the user's picked apps, kept in memory only (never saved to disk) and fed by the notification
 * listener service. A normal injected singleton: the service, the dock and the screensaver all share this one instance.
 */
@Singleton
class NotificationRepository @Inject constructor(
    private val settings: FocusSettings,
    private val sessions: SessionTracker
) {
    private val _items = MutableStateFlow<List<NotificationItem>>(emptyList())
    val items: StateFlow<List<NotificationItem>> = _items.asStateFlow()

    /** Reads the notifications currently showing in the shade; set while the listener is connected. */
    @Volatile private var activeSource: (() -> List<RawNotification>)? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Every key posted since the listener connected (picked or not): a key seen again is an update, and never pops up. */
    private val knownKeys = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    /** The content intent and (once loaded) the avatar of each notification in [items], for the details view. Memory only. */
    private val extrasByKey = java.util.concurrent.ConcurrentHashMap<String, KeptExtras>()

    private class KeptExtras(val contentIntent: android.app.PendingIntent?, @Volatile var avatar: androidx.compose.ui.graphics.ImageBitmap? = null)

    private val _arrivals = MutableSharedFlow<NotificationArrival>(replay = 0, extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /**
     * A brand-new notification from a picked app that got through Focus ([shouldAnnounce]): the dock pops it up. No replay, so a dock that opens
     * later never shows an old one; a burst keeps only the newest waiting.
     */
    val arrivals: SharedFlow<NotificationArrival> = _arrivals.asSharedFlow()

    private val _incomingCall = MutableStateFlow<IncomingCall?>(null)

    /** The call ringing right now (any app's CallStyle call notification), or null. */
    val incomingCall: StateFlow<IncomingCall?> = _incomingCall.asStateFlow()

    init {
        // When the user changes their picked apps, rebuild from what is showing right now (a newly picked app's existing
        // notifications appear; a dropped app's disappear).
        scope.launch { settings.pickedApps.drop(1).collect { rebuild() } }
    }

    fun attach(source: () -> List<RawNotification>) {
        activeSource = source
        rebuild()
    }

    fun detach() {
        activeSource = null
    }

    fun onPosted(raw: RawNotification, extras: NotificationExtras = NotificationExtras.NONE) {
        val picked = settings.pickedApps.value.toSet()
        val vip = isFromVip(settings.vips.value, raw.personUris, raw.title)
        sessions.onNotification(raw, picked = raw.packageName in picked, vip = vip) // counted for the focus session; the text is never kept
        val isNew = knownKeys.add(raw.key)
        if (isRelevant(raw, picked)) {
            _items.update { upsert(it, raw.toItem()) }
            val kept = KeptExtras(extras.contentIntent, extrasByKey[raw.key]?.avatar)
            extrasByKey[raw.key] = kept
            if (shouldAnnounce(raw, picked, vip, isNew)) {
                // The photo is decoded off the main thread; the arrival goes out once it is ready (or without one).
                scope.launch {
                    val avatar = runCatching { extras.loadAvatar?.invoke() }.getOrNull()
                    kept.avatar = avatar
                    _arrivals.tryEmit(raw.toArrival(avatar, extras.contentIntent))
                }
            }
            Log.d(TAG, "cached ${raw.packageName} (${_items.value.size} total)")
        } else {
            // An update that no longer qualifies (it became "ongoing", say) must not leave the old version behind.
            _items.update { removeByKey(it, raw.key) }
            extrasByKey.remove(raw.key)
        }
    }

    /**
     * The listener read a notification for a ringing call: [call] is the call (photo not yet loaded), or null when the notification with [key] is
     * not (or no longer) a ringing call, which ends the call it was. The photo is decoded off the main thread and added when ready.
     */
    fun onCallNotification(key: String, call: IncomingCall?, loadPhoto: (() -> androidx.compose.ui.graphics.ImageBitmap?)? = null) {
        if (call == null) {
            _incomingCall.update { if (it?.key == key) null else it }
            return
        }
        _incomingCall.value = call.copy(photo = _incomingCall.value?.takeIf { it.key == key }?.photo)
        if (loadPhoto != null && _incomingCall.value?.photo == null) scope.launch {
            val photo = runCatching { loadPhoto() }.getOrNull() ?: return@launch
            _incomingCall.update { if (it?.key == key) it.copy(photo = photo) else it }
        }
    }

    /** What the details view shows for a notification in the strip (its avatar only if it popped up), or null when it has gone. */
    fun details(key: String): NotificationArrival? {
        val item = _items.value.firstOrNull { it.key == key } ?: return null
        val kept = extrasByKey[key]
        return NotificationArrival(item.key, item.packageName, item.appName, item.title, item.content, item.postedAt, kept?.avatar, kept?.contentIntent)
    }

    fun onRemoved(key: String) {
        sessions.onNotificationRemoved(key)
        knownKeys.remove(key)
        extrasByKey.remove(key)
        _incomingCall.update { if (it?.key == key) null else it }
        _items.update { removeByKey(it, key) }
        Log.d(TAG, "removed (${_items.value.size} left)")
    }

    private fun rebuild() {
        val picked = settings.pickedApps.value.toSet()
        val source = activeSource
        _items.value = if (source == null) {
            retainPicked(_items.value, picked)
        } else {
            val showing = runCatching { source() }.getOrDefault(emptyList())
            // What is already in the shade is not new: it never pops up, now or when it is next updated.
            showing.forEach { knownKeys.add(it.key) }
            showing
                .filter { isRelevant(it, picked) }
                .map { it.toItem() }
                .sortedByDescending { it.postedAt }
                .take(MAX_CACHED_NOTIFICATIONS)
        }
        val keep = _items.value.map { it.key }.toSet()
        extrasByKey.keys.retainAll(keep)
        Log.d(TAG, "rebuilt: ${_items.value.size} from picked apps $picked")
    }

    private companion object {
        const val TAG = "NotificationRepo"
    }
}
