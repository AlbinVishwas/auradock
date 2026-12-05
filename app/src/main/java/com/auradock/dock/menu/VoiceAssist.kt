package com.auradock.dock.menu

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import com.auradock.monitoring.Monitoring

/**
 * What the edit-mode mic button opens (STANDBY_BUILDS Build 8, option a): the phone's own assistant. AuraDock records nothing, converts no
 * speech and sends nothing; the assistant (Google, Gemini, whatever the phone has) does all of it. [available] is fixed when this is made.
 */
interface VoiceLauncher {
    val available: Boolean

    /** Opens the assistant. True if an activity was started. */
    fun launch(): Boolean
}

/** The intents tried, in this order: assist (the default assistant the user chose, such as Google Assistant or Gemini), then the voice command (on some phones the Google app opens its hands-free mode for it and closes at once), then a voice web search. */
internal val VoiceActions: List<String> = listOf(Intent.ACTION_ASSIST, Intent.ACTION_VOICE_COMMAND, RecognizerIntent.ACTION_WEB_SEARCH)

/** The first of [VoiceActions] that [pm] can open, as an intent ready to start; null when none can (the mic button is then hidden). */
fun resolveVoiceIntent(pm: PackageManager): Intent? =
    VoiceActions.firstNotNullOfOrNull { action -> Intent(action).takeIf { it.resolveActivity(pm) != null } }

/**
 * The real [VoiceLauncher]. The intent is resolved once, here. [newTask] is for a context that is not an activity (the screensaver's DreamService, the
 * application): the intent gets FLAG_ACTIVITY_NEW_TASK. [afterLaunch] (the dream's `finish()`) runs once the assistant has been started, so the dream wakes
 * and the assistant is not left behind it. Breadcrumb codes only: `voice/assist_opened`, `voice/unavailable`.
 */
class VoiceAssist(
    private val context: Context,
    private val newTask: Boolean = true,
    private val afterLaunch: () -> Unit = {}
) : VoiceLauncher {
    private val intent: Intent? = resolveVoiceIntent(context.packageManager)
    override val available: Boolean = intent != null

    init {
        if (intent == null) Monitoring.breadcrumb("voice", "unavailable")
    }

    override fun launch(): Boolean {
        val start = intent?.let { Intent(it).apply { if (newTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) } }
        val started = start != null && try {
            context.startActivity(start)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
        Monitoring.breadcrumb("voice", if (started) "assist_opened" else "unavailable")
        if (started) afterLaunch()
        return started
    }
}
