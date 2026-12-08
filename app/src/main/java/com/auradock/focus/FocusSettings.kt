package com.auradock.focus

import android.content.Context
import com.auradock.focus.vip.Vip
import com.auradock.focus.vip.decodeVips
import com.auradock.focus.vip.encodeVips
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** The user's Focus choices, saved on the phone. Shared by the app and the screensaver. */
@Singleton
class FocusSettings @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("auradock_focus_settings", Context.MODE_PRIVATE)

    /** The VIP list (names and contact keys) lives in its own file, which is not on the backup list: it never leaves the phone. */
    private val vipPrefs = context.getSharedPreferences("auradock_vips", Context.MODE_PRIVATE).also { local ->
        // 0.3.2 and older kept the list in the backed-up file. Move it over once, then remove it from there.
        if (prefs.contains(KEY_VIPS)) {
            if (!local.contains(KEY_VIPS)) local.edit().putString(KEY_VIPS, prefs.getString(KEY_VIPS, "").orEmpty()).commit()
            prefs.edit().remove(KEY_VIPS).apply()
        }
    }

    init {
        val stored = WhenIDock.entries.firstOrNull { it.name == prefs.getString(KEY_WHEN_I_DOCK, null) }
        if (!prefs.getBoolean(KEY_MERGED, false)) {
            // 0.4.5: "Focus while docked" became part of "When I dock". Done once.
            val merged = mergeWhenIDock(stored, if (prefs.contains(KEY_FOCUS)) prefs.getBoolean(KEY_FOCUS, true) else null)
            prefs.edit().putString(KEY_WHEN_I_DOCK, merged.name).remove(KEY_FOCUS).putBoolean(KEY_MERGED, true).putBoolean(KEY_ASK_DEFAULT, true).apply()
        } else if (!prefs.getBoolean(KEY_ASK_DEFAULT, false)) {
            // 0.4.5 and 0.4.6 turned an untouched switch into "Always focus" and kept no trace of which it was, so that value goes back to Ask once.
            val edit = prefs.edit().putBoolean(KEY_ASK_DEFAULT, true)
            if (stored == WhenIDock.ALWAYS_FOCUS) edit.putString(KEY_WHEN_I_DOCK, WhenIDock.ASK.name)
            edit.apply()
        }
    }

    private val _whenIDock = MutableStateFlow(
        WhenIDock.entries.firstOrNull { it.name == prefs.getString(KEY_WHEN_I_DOCK, null) } ?: WhenIDock.ASK
    )

    /** Ask (the default), always focus, or just dock. "Always focus" also turns Do Not Disturb on for docks that open by themselves. */
    val whenIDock: StateFlow<WhenIDock> = _whenIDock.asStateFlow()

    fun setWhenIDock(choice: WhenIDock) {
        _whenIDock.value = choice
        prefs.edit().putString(KEY_WHEN_I_DOCK, choice.name).apply()
    }

    private val _lastFocusMinutes = MutableStateFlow(prefs.getInt(KEY_LAST_MINUTES, DEFAULT_FOCUS_MINUTES))

    /** The length of the last focus session started: the one offered first next time. */
    val lastFocusMinutes: StateFlow<Int> = _lastFocusMinutes.asStateFlow()

    fun setLastFocusMinutes(minutes: Int) {
        _lastFocusMinutes.value = minutes
        prefs.edit().putInt(KEY_LAST_MINUTES, minutes).apply()
    }

    private val _showMessageText = MutableStateFlow(prefs.getBoolean(KEY_TEXT, false))

    /** Off by default: the dock shows who a message is from, not what it says. */
    val showMessageText: StateFlow<Boolean> = _showMessageText.asStateFlow()

    fun setShowMessageText(show: Boolean) {
        _showMessageText.value = show
        prefs.edit().putBoolean(KEY_TEXT, show).apply()
    }

    private val _nowPlayingAutoOpen = MutableStateFlow(prefs.getBoolean(KEY_NOW_PLAYING_OPEN, false))

    /** Off by default: when on, the dock shows Now playing full screen as soon as music starts while it is docked. */
    val nowPlayingAutoOpen: StateFlow<Boolean> = _nowPlayingAutoOpen.asStateFlow()

    fun setNowPlayingAutoOpen(enabled: Boolean) {
        _nowPlayingAutoOpen.value = enabled
        prefs.edit().putBoolean(KEY_NOW_PLAYING_OPEN, enabled).apply()
    }

    private val _pickedApps = MutableStateFlow(
        prefs.getString(KEY_APPS, "").orEmpty().split(',').filter { it.isNotBlank() }.take(MAX_PICKED_APPS)
    )

    /** The (up to three) apps whose notifications the dock shows, in the order they were picked. */
    val pickedApps: StateFlow<List<String>> = _pickedApps.asStateFlow()

    /** Picks or un-picks [packageName]. Returns false if it could not be picked because three are already chosen. */
    fun toggleApp(packageName: String): Boolean {
        val next = togglePick(_pickedApps.value, packageName)
        if (next == _pickedApps.value) return false
        _pickedApps.value = next
        prefs.edit().putString(KEY_APPS, next.joinToString(",")).apply()
        return true
    }

    private val _dockFromAnywhere = MutableStateFlow(prefs.getBoolean(KEY_ANYWHERE, false))

    /** Off by default: when on, a background service watches for the phone being set on a stand (see DockWatcherService). */
    val dockFromAnywhere: StateFlow<Boolean> = _dockFromAnywhere.asStateFlow()

    fun setDockFromAnywhere(enabled: Boolean) {
        _dockFromAnywhere.value = enabled
        prefs.edit().putBoolean(KEY_ANYWHERE, enabled).apply()
    }

    private val _vips = MutableStateFlow(decodeVips(vipPrefs.getString(KEY_VIPS, "").orEmpty()))

    /** The (up to five) people who can always reach the user. Names and contact keys only, kept on the phone. */
    val vips: StateFlow<List<Vip>> = _vips.asStateFlow()

    fun addVip(vip: Vip): Boolean {
        val next = com.auradock.focus.vip.addVip(_vips.value, vip)
        if (next == _vips.value) return false
        saveVips(next)
        return true
    }

    fun removeVip(lookupKey: String) = saveVips(com.auradock.focus.vip.removeVip(_vips.value, lookupKey))

    private fun saveVips(list: List<Vip>) {
        _vips.value = list
        vipPrefs.edit().putString(KEY_VIPS, encodeVips(list)).apply()
    }

    private val _vipRingThrough = MutableStateFlow(prefs.getBoolean(KEY_VIP_RING, false))

    /** Off until the user switches it on (which also asks for the permission to change contacts). */
    val vipRingThrough: StateFlow<Boolean> = _vipRingThrough.asStateFlow()

    fun setVipRingThrough(enabled: Boolean) {
        _vipRingThrough.value = enabled
        prefs.edit().putBoolean(KEY_VIP_RING, enabled).apply()
    }

    private val _vipConfirmed = MutableStateFlow(prefs.getBoolean(KEY_VIP_CONFIRMED, false))

    /** True once the user has read the "Favourites can sync" sheet and turned ring-through on. It is shown only that first time. */
    val vipConfirmed: StateFlow<Boolean> = _vipConfirmed.asStateFlow()

    fun markVipConfirmed() {
        _vipConfirmed.value = true
        prefs.edit().putBoolean(KEY_VIP_CONFIRMED, true).apply()
    }

    private companion object {
        const val KEY_WHEN_I_DOCK = "when_i_dock"
        const val KEY_LAST_MINUTES = "last_focus_minutes"
        const val DEFAULT_FOCUS_MINUTES = 50
        const val KEY_NOW_PLAYING_OPEN = "now_playing_auto_open"
        const val KEY_VIP_CONFIRMED = "vip_confirmed"
        const val KEY_VIPS = "vips"
        const val KEY_VIP_RING = "vip_ring_through"
        const val KEY_ANYWHERE = "dock_from_anywhere"
        const val KEY_FOCUS = "focus_while_docked"
        const val KEY_MERGED = "when_i_dock_merged"
        const val KEY_ASK_DEFAULT = "when_i_dock_ask_default"
        const val KEY_APPS = "picked_apps"
        const val KEY_TEXT = "show_message_text"
    }
}
