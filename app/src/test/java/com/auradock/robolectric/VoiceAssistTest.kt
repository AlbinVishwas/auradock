package com.auradock.robolectric

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import android.speech.RecognizerIntent
import androidx.test.core.app.ApplicationProvider
import com.auradock.dock.menu.VoiceAssist
import com.auradock.dock.menu.resolveVoiceIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * The mic button's availability (STANDBY_BUILDS Build 8): the first of voice command, assist and voice web search that the phone can open,
 * none at all hiding the button; launching starts that intent (in a new task, from the screensaver or the application context).
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class VoiceAssistTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun handle(action: String) {
        val info = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply { packageName = "assistant.test"; name = "assistant.test.Main"; exported = true }
        }
        shadowOf(context.packageManager).addResolveInfoForIntent(Intent(action), info)
    }

    @Test fun `with nothing installed no intent resolves and the button is unavailable`() {
        assertNull(resolveVoiceIntent(context.packageManager))
        assertFalse(VoiceAssist(context).available)
    }

    @Test fun `the default assistant is tried first`() {
        handle(Intent.ACTION_VOICE_COMMAND); handle(Intent.ACTION_ASSIST); handle(RecognizerIntent.ACTION_WEB_SEARCH)
        assertEquals(Intent.ACTION_ASSIST, resolveVoiceIntent(context.packageManager)?.action)
    }

    @Test fun `without an assistant it falls back to the voice command`() {
        handle(Intent.ACTION_VOICE_COMMAND); handle(RecognizerIntent.ACTION_WEB_SEARCH)
        assertEquals(Intent.ACTION_VOICE_COMMAND, resolveVoiceIntent(context.packageManager)?.action)
    }

    @Test fun `with only a voice web search it falls back to that`() {
        handle(RecognizerIntent.ACTION_WEB_SEARCH)
        assertEquals(RecognizerIntent.ACTION_WEB_SEARCH, resolveVoiceIntent(context.packageManager)?.action)
        assertTrue(VoiceAssist(context).available)
    }

    @Test fun `launch starts the resolved intent in a new task and then runs afterLaunch`() {
        handle(Intent.ACTION_ASSIST)
        var after = 0
        val voice = VoiceAssist(context, afterLaunch = { after++ })
        assertTrue(voice.launch())
        val started = shadowOf(context as Application).nextStartedActivity
        assertNotNull(started)
        assertEquals(Intent.ACTION_ASSIST, started.action)
        assertNotEquals(0, started.flags and Intent.FLAG_ACTIVITY_NEW_TASK)
        assertEquals(1, after)
    }

    @Test fun `launch with nothing to open starts nothing and reports false`() {
        var after = 0
        val voice = VoiceAssist(context, afterLaunch = { after++ })
        assertFalse(voice.launch())
        assertNull(shadowOf(context as Application).nextStartedActivity)
        assertEquals(0, after)
    }
}
