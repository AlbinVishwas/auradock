package com.auradock.ben

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Ben's one saved choice (0.5.0): "Listen for 'Hey Ben'", off by default. It stays on the phone. */
@Singleton
class BenSettings @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("auradock_ben", Context.MODE_PRIVATE)

    private val _heyBen = MutableStateFlow(prefs.getBoolean(KEY_HEY_BEN, false))

    /** Whether the phone listens for "Hey Ben" while the dock is on screen. */
    val heyBen: StateFlow<Boolean> = _heyBen.asStateFlow()

    fun setHeyBen(on: Boolean) {
        prefs.edit().putBoolean(KEY_HEY_BEN, on).apply()
        _heyBen.value = on
    }

    private companion object {
        const val KEY_HEY_BEN = "hey_ben"
    }
}
