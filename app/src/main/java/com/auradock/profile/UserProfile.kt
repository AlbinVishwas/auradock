package com.auradock.profile

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The first name Home greets with (optional; onboarding sets it). It is the user's own text: it stays on the phone, in a file that is not on
 * the backup list, and is never sent to analytics or Sentry.
 */
@Singleton
class UserProfile @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("auradock_profile", Context.MODE_PRIVATE)
    private val _firstName = MutableStateFlow(prefs.getString(KEY_NAME, "").orEmpty())
    val firstName: StateFlow<String> = _firstName.asStateFlow()

    fun setFirstName(name: String) {
        _firstName.value = name.trim()
        prefs.edit().putString(KEY_NAME, name.trim()).apply()
    }

    private companion object { const val KEY_NAME = "first_name" }
}
