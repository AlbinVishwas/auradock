package com.auradock.dock.notify

import android.app.PendingIntent
import com.auradock.data.IncomingCall
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.mock

@OptIn(ExperimentalCoroutinesApi::class)
class CallActionRunnerTest {
    private class FakeTelecom(var allowed: Boolean) : TelecomCalls {
        var accepts = 0
        var ends = 0
        override val canControl get() = allowed
        override fun accept(): Boolean { accepts++; return true }
        override fun end(): Boolean { ends++; return true }
    }

    private class FakeAudio(var obeysMute: Boolean = true, var obeysSpeaker: Boolean = true) : CallAudio {
        override var muted = false
        override var speaker = false
        override fun setMuted(on: Boolean): Boolean { if (obeysMute) muted = on; return muted == on }
        override fun setSpeaker(on: Boolean): Boolean { if (obeysSpeaker) speaker = on; return speaker == on }
    }

    private val intent: PendingIntent = mock()
    private val ringing = IncomingCall(key = "k", packageName = "p", callerName = "Sam", subtitle = "", answer = intent, decline = intent)

    private class Rig(scope: TestScope, val telecom: FakeTelecom, val audio: FakeAudio, sendResult: Boolean, stillRinging: () -> String?) {
        var asked = 0
        var sent = 0
        val runner = CallActionRunner(scope, { sent++; sendResult }, telecom, audio, stillRinging, { asked++ }, graceMs = 1_000)
    }

    @Test fun `a sent intent that ends the ring needs no fallback`() = runTest {
        var key: String? = "k"
        val rig = Rig(this, FakeTelecom(true), FakeAudio(), true) { key }
        rig.runner.answer(ringing)
        key = null
        advanceTimeBy(1_500); runCurrent()
        assertEquals(1, rig.sent); assertEquals(0, rig.telecom.accepts); assertEquals(0, rig.asked)
    }

    @Test fun `a call still ringing after the grace is answered through the call stack`() = runTest(StandardTestDispatcher()) {
        val rig = Rig(this, FakeTelecom(true), FakeAudio(), true) { "k" }
        rig.runner.answer(ringing)
        advanceTimeBy(900); runCurrent()
        assertEquals(0, rig.telecom.accepts)
        advanceTimeBy(300); runCurrent()
        assertEquals(1, rig.telecom.accepts)
    }

    @Test fun `a missing or failed intent goes straight to the call stack`() = runTest {
        val rig = Rig(this, FakeTelecom(true), FakeAudio(), false) { "k" }
        rig.runner.decline(ringing.copy(decline = null))
        assertEquals(1, rig.telecom.ends)
    }

    @Test fun `without the permission the screen is asked once and nothing is called`() = runTest {
        val rig = Rig(this, FakeTelecom(false), FakeAudio(), false) { "k" }
        rig.runner.answer(ringing)
        assertEquals(1, rig.asked); assertEquals(0, rig.telecom.accepts)
    }

    @Test fun `mute and speaker follow what the phone reports`() = runTest {
        val rig = Rig(this, FakeTelecom(true), FakeAudio(), true) { null }
        rig.runner.toggleMute(); rig.runner.toggleSpeaker()
        assertTrue(rig.runner.controls.value.muted); assertTrue(rig.runner.controls.value.speaker)
        rig.runner.toggleMute()
        assertFalse(rig.runner.controls.value.muted)
    }

    @Test fun `a phone that ignores mute or speaker loses that button`() = runTest {
        val rig = Rig(this, FakeTelecom(true), FakeAudio(obeysMute = false, obeysSpeaker = false), true) { null }
        rig.runner.toggleMute(); rig.runner.toggleSpeaker()
        assertFalse(rig.runner.controls.value.muteSupported); assertFalse(rig.runner.controls.value.speakerSupported)
    }

    @Test fun `keypad opens the phone app's call screen and hides when there is none`() = runTest {
        val rig = Rig(this, FakeTelecom(true), FakeAudio(), true) { null }
        rig.runner.keypad(ringing.copy(contentIntent = intent))
        assertEquals(1, rig.sent); assertTrue(rig.runner.controls.value.keypadSupported)
        val none = Rig(this, FakeTelecom(true), FakeAudio(), false) { null }
        none.runner.keypad(ringing)
        assertFalse(none.runner.controls.value.keypadSupported)
    }
}
