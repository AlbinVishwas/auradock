package com.auradock.ben

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.auradock.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Builds Ben for a place that shows him: the app's view model and the screensaver each get their own [BenController] (their own sheet and state),
 * all sharing the same hands on the app. Gemini and the phone's speech recogniser are made here, so nothing else needs to know about either.
 */
@Singleton
class BenFactory @Inject constructor(
    @ApplicationContext private val context: Context,
    private val hands: AndroidBenHands
) {
    fun micAllowed(): Boolean = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    /** [requestMic] and [requestContacts] are null where the system cannot be asked (the screensaver); Ben then says to open AuraDock. */
    fun create(scope: CoroutineScope, requestMic: (() -> Unit)? = null, requestContacts: (() -> Unit)? = null): BenController =
        BenController(
            scope = scope,
            brain = GeminiBrain().let { gemini -> BenBrain { text, now -> (if (BuildConfig.DEBUG) BenDebug.brain else null)?.ask(text, now) ?: gemini.ask(text, now) } },
            hands = hands,
            speech = AndroidBenSpeech(context),
            micAllowed = ::micAllowed,
            requestMic = requestMic,
            requestContacts = requestContacts
        )
}
