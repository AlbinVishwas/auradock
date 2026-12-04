package com.auradock.dock.live

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The hub: what is full screen, when the alarm rings and stops, and which pills there are. Virtual time is the clock. */
@OptIn(ExperimentalCoroutinesApi::class)
class LiveActivityHubTest {
    private class FakeAlarm : AlarmPlayer {
        var starts = 0
        var stops = 0
        var ringing = false
        override fun start() { starts++; ringing = true }
        override fun stop() { stops++; ringing = false }
    }

    private val scope = TestScope()
    private val alarm = FakeAlarm()
    private val hub = LiveActivityHub({ scope.testScheduler.currentTime }, scope, alarm)

    private fun advance(ms: Long) {
        scope.testScheduler.advanceTimeBy(ms)
        scope.testScheduler.runCurrent()
    }

    private val minute = 60_000L

    @Test fun `starting a timer opens it full screen`() {
        assertTrue(hub.startTimer(25))
        assertEquals(LiveKind.TIMER, hub.fullScreen.value)
        assertEquals(TimerPhase.RUNNING, hub.timer.snapshot.phase)
        hub.cancelTimer()
    }

    @Test fun `a bad length starts nothing`() {
        assertFalse(hub.startTimer(0))
        assertNull(hub.fullScreen.value)
        assertEquals(TimerPhase.IDLE, hub.timer.snapshot.phase)
    }

    @Test fun `the alarm waits for the three flashes and then rings`() {
        hub.startTimer(5)
        advance(5 * minute + 1)
        assertEquals(TimerPhase.FINISHED, hub.timer.snapshot.phase)
        assertEquals(LiveKind.TIMER, hub.fullScreen.value)
        assertEquals(0, alarm.starts)

        advance(1_798) // 1799 ms after the end: the third flash is still going
        assertEquals(0, alarm.starts)
        advance(2)
        assertEquals(1, alarm.starts)
        assertTrue(alarm.ringing)
        hub.cancelTimer()
    }

    @Test fun `a finished timer comes back to full screen even if it was closed to the pill`() {
        hub.startTimer(5)
        hub.closeFullScreen()
        assertNull(hub.fullScreen.value)
        advance(5 * minute + 1)
        assertEquals(LiveKind.TIMER, hub.fullScreen.value)
        hub.cancelTimer()
    }

    @Test fun `cancel stops the alarm and clears the timer`() {
        hub.startTimer(5)
        advance(5 * minute + 2_000)
        assertTrue(alarm.ringing)
        hub.cancelTimer()
        assertFalse(alarm.ringing)
        assertEquals(TimerPhase.IDLE, hub.timer.snapshot.phase)
        assertNull(hub.fullScreen.value)
    }

    @Test fun `closing a finished timer is the same as stopping it`() {
        hub.startTimer(5)
        advance(5 * minute + 2_000)
        hub.closeFullScreen()
        assertFalse(alarm.ringing)
        assertEquals(TimerPhase.IDLE, hub.timer.snapshot.phase)
    }

    @Test fun `closing a running timer keeps it going as a pill`() {
        hub.startTimer(5)
        hub.closeFullScreen()
        assertNull(hub.fullScreen.value)
        assertEquals(TimerPhase.RUNNING, hub.timer.snapshot.phase)
        hub.cancelTimer()
    }

    @Test fun `pausing stops the finish from happening and resuming brings it back`() {
        hub.startTimer(5)
        advance(4 * minute)
        hub.togglePause()
        assertEquals(TimerPhase.PAUSED, hub.timer.snapshot.phase)
        advance(10 * minute)
        assertEquals(TimerPhase.PAUSED, hub.timer.snapshot.phase)
        assertEquals(0, alarm.starts)

        hub.togglePause() // resume with 1 minute left
        assertEquals(TimerPhase.RUNNING, hub.timer.snapshot.phase)
        advance(minute + 1)
        assertEquals(TimerPhase.FINISHED, hub.timer.snapshot.phase)
        hub.cancelTimer()
    }

    @Test fun `an alarm nobody stops stops itself after a minute and the timer is dismissed`() {
        hub.startTimer(5)
        advance(5 * minute + 1_800 + 1)
        assertTrue(alarm.ringing)
        advance(60_000)
        assertFalse(alarm.ringing)
        assertEquals(TimerPhase.IDLE, hub.timer.snapshot.phase)
    }

    @Test fun `starting a timer silences an alarm that is still ringing`() {
        hub.startTimer(5)
        advance(5 * minute + 2_000)
        assertTrue(alarm.ringing)
        hub.startTimer(15)
        assertFalse(alarm.ringing)
        assertEquals(TimerPhase.RUNNING, hub.timer.snapshot.phase)
        hub.cancelTimer()
    }

    @Test fun `focus is put on the dock and taken off again`() {
        hub.showFocus()
        assertTrue(hub.focusPinned.value)
        assertEquals(LiveKind.FOCUS, hub.fullScreen.value)
        hub.hideFocus()
        assertFalse(hub.focusPinned.value)
        assertNull(hub.fullScreen.value)
    }

    @Test fun `the pills are the timer, the music and the pinned focus session, in that order`() {
        assertEquals(emptyList<LiveKind>(), runningActivities(TimerPhase.IDLE, false, false, true))
        assertEquals(listOf(LiveKind.TIMER), runningActivities(TimerPhase.PAUSED, false, false, false))
        assertEquals(listOf(LiveKind.TIMER, LiveKind.MUSIC, LiveKind.FOCUS), runningActivities(TimerPhase.RUNNING, true, true, true))
        // A focus session that has not been put on the dock has no pill, and a pinned one needs a session.
        assertEquals(listOf(LiveKind.MUSIC), runningActivities(TimerPhase.IDLE, true, false, true))
        assertEquals(emptyList<LiveKind>(), runningActivities(TimerPhase.IDLE, false, true, false))
    }

    @Test fun `music opens Now playing only on the change to playing, with the setting on and nothing else full screen`() {
        assertTrue(shouldAutoOpenMusic(wasPlaying = false, isPlaying = true, setting = true, fullScreen = null))
        assertFalse(shouldAutoOpenMusic(false, true, setting = false, fullScreen = null))
        assertFalse(shouldAutoOpenMusic(true, true, true, null)) // already playing
        assertFalse(shouldAutoOpenMusic(false, false, true, null))
        assertFalse(shouldAutoOpenMusic(true, false, true, null)) // stopping
        assertFalse(shouldAutoOpenMusic(false, true, true, LiveKind.TIMER)) // the timer keeps the screen
    }
}
