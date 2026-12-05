package com.auradock.dock.live

import com.auradock.ui.theme.AuraDockLive
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The hub and the saved side of the timer: what it tells it, what it takes back, and who rings. Virtual time is the clock. */
@OptIn(ExperimentalCoroutinesApi::class)
class LiveActivityHubSyncTest {
    private class FakeAlarm : AlarmPlayer {
        var starts = 0
        override fun start() { starts++ }
        override fun stop() = Unit
    }

    /** Remembers what the hub told it; [saved] is what [load] hands back, [ringer] what [finished] answers. */
    private class FakeSync : TimerSync {
        override var inexactOnly = false
        val calls = mutableListOf<String>()
        var saved: StoredTimer? = null
        var ringer = Ringer.APP
        var onScreenAtFinish: Boolean? = null
        override fun started(totalMs: Long) { calls += "started $totalMs" }
        override fun paused(leftMs: Long) { calls += "paused $leftMs" }
        override fun resumed(leftMs: Long) { calls += "resumed $leftMs" }
        override fun cancelled() { calls += "cancelled" }
        override fun finished(onScreen: Boolean): Ringer { onScreenAtFinish = onScreen; calls += "finished"; return ringer }
        override fun load(): StoredTimer? = saved
    }

    private val scope = TestScope()
    private val alarm = FakeAlarm()
    private val sync = FakeSync()
    private val hub = LiveActivityHub({ scope.testScheduler.currentTime }, scope, alarm, sync)
    private val minute = 60_000L

    private fun advance(ms: Long) {
        scope.testScheduler.advanceTimeBy(ms)
        scope.testScheduler.runCurrent()
    }

    @Test fun `starting, pausing, resuming and cancelling are all told to the saved side`() {
        hub.startTimer(5)
        advance(minute)
        hub.togglePause()
        hub.togglePause()
        hub.cancelTimer()
        assertEquals(listOf("started ${5 * minute}", "paused ${4 * minute}", "resumed ${4 * minute}", "cancelled"), sync.calls)
    }

    @Test fun `a timer restored while running keeps counting and ends on the hub's clock`() {
        sync.saved = StoredTimer(TimerPhase.RUNNING, 5 * minute, leftMs = 2 * minute)
        hub.restore()
        assertEquals(TimerPhase.RUNNING, hub.timer.snapshot.phase)
        assertEquals(2 * minute, hub.timer.snapshot.remaining(hub.now()))
        advance(2 * minute + 1)
        assertEquals(TimerPhase.FINISHED, hub.timer.snapshot.phase)
        hub.cancelTimer()
    }

    @Test fun `a timer restored paused waits where it stopped`() {
        sync.saved = StoredTimer(TimerPhase.PAUSED, 5 * minute, leftMs = 3 * minute)
        hub.restore()
        assertEquals(TimerPhase.PAUSED, hub.timer.snapshot.phase)
        assertEquals(3 * minute, hub.timer.snapshot.remaining(hub.now()))
    }

    @Test fun `a timer that ended while the app was gone comes up done, silent, and goes after a minute`() {
        sync.saved = StoredTimer(TimerPhase.FINISHED, 5 * minute, leftMs = -10_000L)
        hub.restore()
        assertEquals(TimerPhase.FINISHED, hub.timer.snapshot.phase)
        assertEquals(LiveKind.TIMER, hub.fullScreen.value)
        advance(AuraDockLive.AlarmMaxMs)
        assertEquals(0, alarm.starts)
        assertEquals(TimerPhase.IDLE, hub.timer.snapshot.phase)
    }

    @Test fun `nothing saved restores nothing`() {
        hub.restore()
        assertEquals(TimerPhase.IDLE, hub.timer.snapshot.phase)
        assertNull(hub.fullScreen.value)
    }

    @Test fun `the notification's Pause and Resume reach a live hub`() {
        hub.startTimer(5)
        sync.saved = StoredTimer(TimerPhase.PAUSED, 5 * minute, leftMs = 4 * minute)
        hub.syncFromStore()
        assertEquals(TimerPhase.PAUSED, hub.timer.snapshot.phase)
        assertEquals(4 * minute, hub.timer.snapshot.remaining(hub.now()))

        sync.saved = StoredTimer(TimerPhase.RUNNING, 5 * minute, leftMs = 4 * minute)
        hub.syncFromStore()
        assertEquals(TimerPhase.RUNNING, hub.timer.snapshot.phase)
        advance(4 * minute + 1)
        assertEquals(TimerPhase.FINISHED, hub.timer.snapshot.phase)
        hub.cancelTimer()
    }

    @Test fun `the notification's Cancel clears a live hub, full screen and all`() {
        hub.startTimer(5)
        sync.saved = null
        hub.syncFromStore()
        assertEquals(TimerPhase.IDLE, hub.timer.snapshot.phase)
        assertNull(hub.fullScreen.value)
    }

    @Test fun `when the dock is the ringer the ringtone starts after the flashes`() {
        sync.ringer = Ringer.APP
        hub.startTimer(5)
        advance(5 * minute + AuraDockLive.FlashTotalMs + 1)
        assertEquals(1, alarm.starts)
        hub.cancelTimer()
    }

    @Test fun `when the notification is the ringer the dock stays quiet but still shows the end`() {
        sync.ringer = Ringer.NOTIFICATION
        hub.startTimer(5)
        advance(5 * minute + AuraDockLive.FlashTotalMs + 1)
        assertEquals(0, alarm.starts)
        assertEquals(TimerPhase.FINISHED, hub.timer.snapshot.phase)
        assertEquals(LiveKind.TIMER, hub.fullScreen.value)
        hub.cancelTimer()
    }

    @Test fun `the end alarm having rung first makes a live hub finish without ringing`() {
        hub.startTimer(5)
        sync.saved = StoredTimer(TimerPhase.FINISHED, 5 * minute, leftMs = -50L)
        sync.ringer = Ringer.NOTIFICATION
        hub.syncFromStore()
        advance(AuraDockLive.FlashTotalMs + 1)
        assertEquals(TimerPhase.FINISHED, hub.timer.snapshot.phase)
        assertEquals(0, alarm.starts)
        hub.cancelTimer()
    }

    @Test fun `the dock tells the saved side whether it is on screen when the timer ends`() {
        hub.setLayerVisible(true)
        hub.startTimer(5)
        advance(5 * minute + 1)
        assertEquals(true, sync.onScreenAtFinish)
        hub.cancelTimer()
    }

    @Test fun `on screen counts every dock that is up, and never goes below none`() {
        assertFalse(hub.timerOnScreen)
        hub.setLayerVisible(true)
        hub.setLayerVisible(true)
        hub.setLayerVisible(false)
        assertTrue(hub.timerOnScreen)
        hub.setLayerVisible(false)
        hub.setLayerVisible(false)
        assertFalse(hub.timerOnScreen)
    }

    @Test fun `the inexact note comes from the saved side`() {
        assertFalse(hub.inexactOnly)
        sync.inexactOnly = true
        assertTrue(hub.inexactOnly)
        assertFalse(LiveActivityHub({ 0L }, scope, alarm).inexactOnly) // no saved side: nothing to say
    }
}
