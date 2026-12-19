package com.auradock.ben

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck

/**
 * Starts what Ben's asks to Gemini need, once, when the app starts (0.5.0): Firebase and App Check. App Check makes the Firebase AI backend answer only this
 * app (Play Integrity in release builds, the debug provider in debug builds, see [AppCheckProviders]). Nothing is sent here: App Check only gets a short-lived
 * token when the first ask is made. No other Firebase product is used, and Firebase Analytics is not included.
 */
object BenBackend {
    fun init(context: Context) {
        runCatching {
            FirebaseApp.initializeApp(context)
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(AppCheckProviders.factory())
        }
    }
}
