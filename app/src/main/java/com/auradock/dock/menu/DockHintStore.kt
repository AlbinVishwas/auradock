package com.auradock.dock.menu

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Whether the first-dock hint ("Press and hold for options.") was shown, for the app and the screensaver alike (same process). Kept in its
 * own preferences file, which the backup rules do not include, so it is not backed up.
 */
@Singleton
class DockHintStore @Inject constructor(@ApplicationContext context: Context) : HintFlag {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun shown(): Boolean = prefs.getBoolean(KEY, false)

    override fun markShown() {
        prefs.edit { putBoolean(KEY, true) }
    }

    private companion object {
        const val PREFS = "auradock_dock_hints"
        const val KEY = "long_press_hint_shown"
    }
}
