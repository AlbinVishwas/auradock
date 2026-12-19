package com.auradock.ben

import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Debug builds use App Check's **debug provider**: it makes a random secret on first use and writes it to logcat (tag `DebugAppCheckProvider`,
 * "Enter this debug secret into the allow list..."). Register that secret once in the Firebase console (App Check, the app's menu, Manage debug tokens)
 * or Ben's asks are refused. See docs/specs/0.5.0/BEN_SETUP.md. The release and perf builds use Play Integrity (src/release).
 */
internal object AppCheckProviders {
    const val IS_DEBUG_PROVIDER = true
    fun factory(): AppCheckProviderFactory = DebugAppCheckProviderFactory.getInstance()
}
