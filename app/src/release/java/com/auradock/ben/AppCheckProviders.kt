package com.auradock.ben

import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/** Release builds prove to Firebase that Ben's asks come from the real app, installed from Google Play, with Play Integrity. */
internal object AppCheckProviders {
    const val IS_DEBUG_PROVIDER = false
    fun factory(): AppCheckProviderFactory = PlayIntegrityAppCheckProviderFactory.getInstance()
}
