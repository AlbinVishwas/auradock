package com.auradock.robolectric

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.auradock.dock.DockTemplate
import com.auradock.dock.live.TimerEntry
import com.auradock.ui.screens.dashboard.DashboardActions
import com.auradock.ui.screens.dashboard.DashboardScreen
import com.auradock.ui.screens.dashboard.DashboardUiState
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

/** The dashboard's Timer row and sheet (STANDBY_BUILDS Build 4): a preset starts the timer and opens the dock on it. */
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

    private val startedFromSheet = mutableListOf<Int>()
    private var shownFromRow = 0

    private fun host(timerRunning: Boolean = false, exactAlarmsAllowed: Boolean = true) {
        rule.setContent {
            AuraDockTheme {
                DashboardScreen(
                    state = DashboardUiState(template = DockTemplate.default, timeMillis = 1_700_000_000_000L, timerRunning = timerRunning, exactAlarmsAllowed = exactAlarmsAllowed),
                    actions = DashboardActions(onStartTimer = { startedFromSheet += it }, onShowTimer = { shownFromRow++ })
                )
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun `the Timer row opens a sheet with the four presets`() {
        host()
        rule.onNodeWithText("Timer").performScrollTo().performClick()
        rule.waitForIdle()
        listOf("5 min", "15 min", "25 min", "50 min").forEach { rule.onNodeWithText(it).assertExists() }
    }

    @Test
    fun `without exact alarms the sheet says the timer may ring a little late`() {
        host(exactAlarmsAllowed = false)
        rule.onNodeWithText("Timer").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("May ring a little late").assertExists()
    }

    @Test
    fun `with exact alarms the sheet has no note`() {
        host(exactAlarmsAllowed = true)
        rule.onNodeWithText("Timer").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("25 min").assertExists()
        rule.onNodeWithText("May ring a little late").assertDoesNotExist()
    }

    @Test
    fun `a preset reports its minutes and closes the sheet`() {
        host()
        rule.onNodeWithText("Timer").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("25 min").performClick()
        rule.waitForIdle()
        assertEquals(listOf(25), startedFromSheet)
        rule.onNodeWithText("25 min").assertDoesNotExist()
    }

    @Test
    fun `with a timer on, the row says so and opens the running timer, not the sheet`() {
        host(timerRunning = true)
        rule.onNodeWithText("Timer running").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(1, shownFromRow)
        rule.onNodeWithText("5 min").assertDoesNotExist()
        assertEquals(emptyList<Int>(), startedFromSheet)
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
