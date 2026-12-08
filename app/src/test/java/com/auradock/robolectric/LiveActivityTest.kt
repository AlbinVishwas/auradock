package com.auradock.robolectric

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.auradock.dock.live.AlarmPlayer
import com.auradock.dock.live.FocusLiveScreen
import com.auradock.dock.live.LiveActivityHost
import com.auradock.dock.live.LiveActivityHub
import com.auradock.dock.live.LiveInputs
import com.auradock.dock.live.LiveKind
import com.auradock.dock.live.NowPlayingLiveScreen
import com.auradock.dock.live.TimerLiveScreen
import com.auradock.dock.live.TimerPhase
import com.auradock.dock.live.TimerSnapshot
import com.auradock.dock.live.averageArtColor
import com.auradock.dock.split.MediaControls
import com.auradock.dock.split.NowPlayingState
import com.auradock.ui.theme.AuraDockTheme
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The live activities with real composition: the timer's layout (time, label, buttons), the pill that stands for a running one, the grow to
 * full screen on a tap and the way back with Back, Now playing's controls, music opening Now playing only when the setting is on, and
 * the average colour taken from the art. The clock is a variable and the hub's scope is a test scope that never runs by itself.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w915dp-h412dp-land-xhdpi")
class LiveActivityTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private class QuietAlarm : AlarmPlayer {
        override fun start() = Unit
        override fun stop() = Unit
    }

    private var now = 0L
    private val hub = LiveActivityHub({ now }, TestScope(), QuietAlarm())
    private var inputs by mutableStateOf(LiveInputs(nowPlaying = null, sessionStartElapsed = null, autoOpenMusic = false))
    private val log = mutableListOf<String>()
    private val media = MediaControls(playPause = { log += "playPause" }, next = { log += "next" }, previous = { log += "previous" })

    private fun track(playing: Boolean = true) = NowPlayingState(
        title = "Some Song", artist = "Some Artist", art = null, appIcon = null, appName = "Player",
        playing = playing, durationMs = 0, positionMs = 0, positionAt = 0, speed = 1f
    )

    /** The layer in a dock-sized window. A running bar asks for a frame every frame, so the test clock is driven by hand. */
    private fun host() {
        rule.mainClock.autoAdvance = false
        rule.setContent { AuraDockTheme { LiveActivityHost(inputs, media, hub, autoOpenArmMs = 0L) } }
        settle()
    }

    /** Changes what the dock feeds the layer, the way a flow would: on the main thread, then a second of frames. */
    private fun set(next: LiveInputs) {
        rule.runOnUiThread { inputs = next }
        rule.waitForIdle() // delivers the state change; the clock is not running by itself
        settle()
    }

    private fun settle(ms: Long = 1_000) {
        rule.mainClock.advanceTimeBy(ms)
        rule.waitForIdle()
    }

    // ── The timer's layout ────────────────────────────────────────────────────────────────────────────────────────────

    @Test fun `the timer shows its label, the time and pause and cancel buttons`() {
        var paused = 0
        var cancelled = 0
        val snapshot = TimerSnapshot(TimerPhase.RUNNING, totalMs = 25 * 60_000L, endAt = 25 * 60_000L)
        rule.mainClock.autoAdvance = false
        rule.setContent { AuraDockTheme { TimerLiveScreen(snapshot, { 0L }, onTogglePause = { paused++ }, onCancel = { cancelled++ }) } }
        settle()
        rule.onNodeWithText("TIMER").assertIsDisplayed()
        rule.onNodeWithText("25:00").assertIsDisplayed()
        rule.onNodeWithContentDescription("Pause timer").assertIsDisplayed().performClick()
        rule.onNodeWithContentDescription("Cancel timer").assertIsDisplayed().performClick()
        assertEquals(1, paused)
        assertEquals(1, cancelled)
    }

    @Test fun `a paused timer offers resume and shows what is left`() {
        val snapshot = TimerSnapshot(TimerPhase.PAUSED, totalMs = 5 * 60_000L, pausedLeft = 4 * 60_000L + 5_000L)
        rule.setContent { AuraDockTheme { TimerLiveScreen(snapshot, { 0L }, onTogglePause = {}, onCancel = {}) } }
        rule.waitForIdle()
        rule.onNodeWithText("4:05").assertIsDisplayed()
        rule.onNodeWithContentDescription("Resume timer").assertIsDisplayed()
    }

    @Test fun `a finished timer has only a stop button, and a tap anywhere stops it`() {
        var cancelled = 0
        val snapshot = TimerSnapshot(TimerPhase.FINISHED, totalMs = 5 * 60_000L, endAt = 0L)
        rule.setContent { AuraDockTheme { TimerLiveScreen(snapshot, { 10_000L }, onTogglePause = {}, onCancel = { cancelled++ }) } }
        rule.waitForIdle()
        rule.onNodeWithText("0:00").assertIsDisplayed()
        rule.onNodeWithContentDescription("Pause timer").assertDoesNotExist()
        rule.onNodeWithText("TIMER").performClick() // not a button: a tap on the screen
        assertEquals(1, cancelled)
    }

    @Test fun `the focus activity is labelled Focus and counts the session up`() {
        rule.setContent { AuraDockTheme { FocusLiveScreen(startElapsed = 0L, clock = { 65_000L }, onRemove = {}) } }
        rule.waitForIdle()
        rule.onNodeWithText("FOCUS").assertIsDisplayed()
        rule.onNodeWithText("1:05").assertIsDisplayed()
    }

    // ── The pill and the full screen ──────────────────────────────────────────────────────────────────────────────────

    @Test fun `a running timer that is not full screen shows as a pill with its time`() {
        hub.timer.start(5)
        host()
        rule.onNodeWithContentDescription("Open timer").assertIsDisplayed()
        rule.onNodeWithText("5:00").assertIsDisplayed()
        rule.onNodeWithContentDescription("Pause timer").assertDoesNotExist()
        hub.cancelTimer()
    }

    @Test fun `with nothing running there is no pill`() {
        host()
        rule.onNodeWithContentDescription("Open timer").assertDoesNotExist()
        rule.onNodeWithContentDescription("Open now playing").assertDoesNotExist()
        rule.onNodeWithContentDescription("Open Focus session").assertDoesNotExist()
    }

    @Test fun `tapping the pill opens the timer full screen, and Back closes it to the pill`() {
        hub.timer.start(5)
        host()
        rule.onNodeWithContentDescription("Open timer").performClick()
        settle()
        assertEquals(LiveKind.TIMER, hub.fullScreen.value)
        rule.onNodeWithContentDescription("Pause timer").assertIsDisplayed()
        rule.onNodeWithContentDescription("Open timer").assertDoesNotExist() // the pill has grown into the screen

        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        settle()
        assertNull(hub.fullScreen.value)
        rule.onNodeWithContentDescription("Open timer").assertIsDisplayed()
        rule.onNodeWithContentDescription("Pause timer").assertDoesNotExist()
        assertEquals(TimerPhase.RUNNING, hub.timer.snapshot.phase) // closing does not stop it
        hub.cancelTimer()
    }

    @Test fun `starting a timer from the API opens it full screen`() {
        host()
        hub.startTimer(25)
        settle()
        rule.onNodeWithText("25:00").assertIsDisplayed()
        rule.onNodeWithContentDescription("Pause timer").assertIsDisplayed()
        hub.cancelTimer()
    }

    @Test fun `the pause button pauses and the cancel button ends it`() {
        host()
        hub.startTimer(25)
        settle()
        rule.onNodeWithContentDescription("Pause timer").performClick()
        settle()
        assertEquals(TimerPhase.PAUSED, hub.timer.snapshot.phase)
        rule.onNodeWithContentDescription("Resume timer").performClick()
        settle()
        assertEquals(TimerPhase.RUNNING, hub.timer.snapshot.phase)
        rule.onNodeWithContentDescription("Cancel timer").performClick()
        settle()
        assertEquals(TimerPhase.IDLE, hub.timer.snapshot.phase)
        assertNull(hub.fullScreen.value)
        rule.onNodeWithContentDescription("Open timer").assertDoesNotExist()
    }

    @Test fun `a track that is playing shows a pill that opens Now playing`() {
        inputs = inputs.copy(nowPlaying = track())
        host()
        rule.onNodeWithContentDescription("Open now playing").assertIsDisplayed().performClick()
        settle()
        assertEquals(LiveKind.MUSIC, hub.fullScreen.value)
        rule.onNodeWithText("Some Song").assertIsDisplayed()
        rule.onNodeWithText("Some Artist").assertIsDisplayed()
    }

    @Test fun `a paused track has no pill`() {
        inputs = inputs.copy(nowPlaying = track(playing = false))
        host()
        rule.onNodeWithContentDescription("Open now playing").assertDoesNotExist()
    }

    // ── Now playing ───────────────────────────────────────────────────────────────────────────────────────────────────

    @Test fun `Now playing has the title, the artist and previous, play-pause and next that reach the player`() {
        rule.setContent { AuraDockTheme { NowPlayingLiveScreen(track(), media) } }
        rule.waitForIdle()
        rule.onNodeWithText("Some Song").assertIsDisplayed()
        rule.onNodeWithText("Some Artist").assertIsDisplayed()
        rule.onNodeWithContentDescription("Previous track").performClick()
        rule.onNodeWithContentDescription("Pause").performClick() // it is playing, so the button pauses
        rule.onNodeWithContentDescription("Next track").performClick()
        assertEquals(listOf("previous", "playPause", "next"), log)
    }

    @Test fun `a paused track offers Play`() {
        rule.setContent { AuraDockTheme { NowPlayingLiveScreen(track(playing = false), media) } }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Play").assertIsDisplayed()
    }

    @Test fun `music that starts while docked opens Now playing when the setting is on`() {
        inputs = LiveInputs(null, null, autoOpenMusic = true)
        host()
        assertNull(hub.fullScreen.value)
        set(inputs.copy(nowPlaying = track()))
        assertEquals(LiveKind.MUSIC, hub.fullScreen.value)
    }

    @Test fun `music that starts does not open Now playing when the setting is off`() {
        inputs = LiveInputs(null, null, autoOpenMusic = false)
        host()
        set(inputs.copy(nowPlaying = track()))
        assertNull(hub.fullScreen.value)
        rule.onNodeWithContentDescription("Open now playing").assertIsDisplayed() // only the pill
    }

    @Test fun `music that was already playing when the dock appeared does not open Now playing`() {
        inputs = LiveInputs(track(), null, autoOpenMusic = true)
        host()
        assertNull(hub.fullScreen.value)
    }

    @Test fun `Now playing leaves when the track goes away`() {
        inputs = LiveInputs(track(), null, autoOpenMusic = false)
        host()
        hub.openFullScreen(LiveKind.MUSIC)
        settle()
        set(inputs.copy(nowPlaying = null))
        assertNull(hub.fullScreen.value)
    }

    @Test fun `the focus session gets a pill once it is put on the dock`() {
        inputs = LiveInputs(null, sessionStartElapsed = 0L, autoOpenMusic = false)
        host()
        rule.onNodeWithContentDescription("Open Focus session").assertDoesNotExist() // a session runs whenever docked: no pill until asked
        hub.showFocus()
        settle()
        rule.onNodeWithText("FOCUS").assertIsDisplayed()
        hub.closeFullScreen()
        settle()
        rule.onNodeWithContentDescription("Open Focus session").assertIsDisplayed()
    }

    // ── The art's colour ──────────────────────────────────────────────────────────────────────────────────────────────

    @Test fun `the average colour of a solid picture is that colour`() {
        val bmp = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).apply { eraseColor(AndroidColor.rgb(200, 40, 90)) }
        val c = averageArtColor(bmp)
        assertEquals(200f / 255f, c.red, 0.01f)
        assertEquals(40f / 255f, c.green, 0.01f)
        assertEquals(90f / 255f, c.blue, 0.01f)
        assertTrue(c.alpha == 1f)
    }
}
