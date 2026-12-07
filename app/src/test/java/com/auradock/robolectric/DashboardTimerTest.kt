package com.auradock.robolectric

import android.app.Application
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.auradock.dock.live.TimerEntry
import com.auradock.ui.focus.FocusSettingsActions
import com.auradock.ui.focus.FocusScreen
import com.auradock.ui.focus.FocusSettingsUiState
import com.auradock.ui.screens.dashboard.showTimerAndDock
import com.auradock.ui.screens.dashboard.startTimerAndDock
import com.auradock.ui.theme.AuraDockTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The Timer segment of the Focus tab (0.4.4; STANDBY_BUILDS Build 4): starting a timer opens the dock on it. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class DashboardTimerTest {
    @get:Rule val rule = createComposeRule()

    private class FakeTimer(override var running: Boolean = false, private val allowed: Boolean = true) : TimerEntry {
        val started = mutableListOf<Int>()
        var shown = 0
        override fun start(minutes: Int): Boolean { if (allowed) { started += minutes; running = true }; return allowed }
        override fun show() { shown++ }
    }

    private val startedFromTab = mutableListOf<Int>()
    private var shownFromTab = 0

    private fun host(timerRunning: Boolean = false, exactAlarmsAllowed: Boolean = true) {
        rule.setContent {
            AuraDockTheme {
                FocusScreen(
                    state = FocusSettingsUiState(
                        focusWhileDocked = true, hasDndAccess = true, hasNotificationAccess = true, apps = emptyList(), pickedApps = emptyList(),
                        showMessageText = false, dockFromAnywhere = false, overlayGranted = false,
                        timerRunning = timerRunning, exactAlarmsAllowed = exactAlarmsAllowed
                    ),
                    actions = FocusSettingsActions(onStartTimer = { startedFromTab += it }, onShowTimer = { shownFromTab++ })
                )
            }
        }
        rule.onNodeWithContentDescription("Timer tab").performClick()
        rule.waitForIdle()
    }

    @Test
    fun `the Timer segment has a wheel, the four presets and Start timer`() {
        host()
        rule.onNodeWithContentDescription("Length picker, 0 hours 25 minutes").assertExists()
        listOf("5", "15", "25", "50").forEach { rule.onNode(hasText(it) and isSelectable()).assertExists() }
        rule.onNodeWithText("Start timer").assertExists()
    }

    @Test
    fun `without exact alarms the segment says the timer may ring a little late`() {
        host(exactAlarmsAllowed = false)
        rule.onNodeWithText("May ring a little late").assertExists()
    }

    @Test
    fun `with exact alarms there is no note`() {
        host(exactAlarmsAllowed = true)
        rule.onNodeWithText("May ring a little late").assertDoesNotExist()
    }

    @Test
    fun `a preset sets the wheel and Start timer reports its minutes`() {
        host()
        rule.onNode(hasText("15") and isSelectable()).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Start timer").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(listOf(15), startedFromTab)
    }

    @Test
    fun `with a timer on, the segment opens the running timer and starts no other`() {
        host(timerRunning = true)
        rule.onNodeWithText("Start timer").assertDoesNotExist()
        rule.onNodeWithText("Show timer").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(1, shownFromTab)
        assertEquals(emptyList<Int>(), startedFromTab)
    }

    @Test
    fun `a preset starts the timer and asks for the dock`() {
        val timer = FakeTimer()
        var docks = 0
        assertTrue(startTimerAndDock(timer, 15) { docks++ })
        assertEquals(listOf(15), timer.started)
        assertEquals(1, docks)
    }

    @Test
    fun `a length the timer refuses opens no dock`() {
        val timer = FakeTimer(allowed = false)
        var docks = 0
        assertFalse(startTimerAndDock(timer, 15) { docks++ })
        assertEquals(0, docks)
    }

    @Test
    fun `a running timer is shown full screen and the dock opens on it`() {
        val timer = FakeTimer(running = true)
        var docks = 0
        showTimerAndDock(timer) { docks++ }
        assertEquals(1, timer.shown)
        assertEquals(1, docks)
        assertEquals(emptyList<Int>(), timer.started)
    }
}
