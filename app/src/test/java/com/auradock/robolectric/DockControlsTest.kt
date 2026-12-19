package com.auradock.robolectric

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.auradock.dock.live.TimerEntry
import com.auradock.dock.menu.DockControls
import com.auradock.dock.menu.DockMenuAction
import com.auradock.dock.menu.DockMenuController
import com.auradock.dock.menu.DockMenuLayer
import com.auradock.dock.menu.HintFlag
import com.auradock.ui.theme.AuraDockTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The control group a tap on the dock shows, and the quick timer sheet, as the dock's owner draws them (DockMenuLayer). */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w915dp-h412dp-land-xhdpi")
class DockControlsTest {
    @get:Rule val rule = createComposeRule()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val hints = object : HintFlag { override fun shown() = true; override fun markShown() = Unit }
    private val started = mutableListOf<Int>()
    private val exits = mutableListOf<DockMenuAction>()
    private var timerOn = false
    private val timer = object : TimerEntry {
        override val running: Boolean get() = timerOn
        override val lastMinutes: Int? = 25
        override fun start(minutes: Int): Boolean { started += minutes; return true }
        override fun show() = Unit
    }
    private val menu = DockMenuController(scope, MutableStateFlow(false), hints, null, timer) { exits += it }

    @After fun tearDown() = scope.cancel()

    private fun host() {
        rule.setContent { AuraDockTheme { Box(Modifier.fillMaxSize()) { DockMenuLayer(menu) } } }
        rule.waitForIdle()
    }

    @Test fun `nothing shows until the dock is tapped`() {
        host()
        rule.onNodeWithText("Exit dock").assertDoesNotExist()
        rule.onNodeWithText("Timer").assertDoesNotExist()
    }

    @Test fun `a tap shows Exit dock and Timer together`() {
        host()
        menu.onDockTapped()
        rule.waitForIdle()
        rule.onNodeWithText("Exit dock").assertExists()
        rule.onNodeWithText("Timer").assertExists()
    }

    @Test fun `Exit dock exits`() {
        host()
        menu.onDockTapped(); rule.waitForIdle()
        rule.onNodeWithText("Exit dock").performClick()
        rule.waitForIdle()
        assertEquals(listOf(DockMenuAction.EXIT), exits)
    }

    @Test fun `Timer opens the chips with the last length first, and a chip starts the timer in one tap`() {
        host()
        menu.onDockTapped(); rule.waitForIdle()
        rule.onNodeWithText("Timer").performClick()
        rule.waitForIdle()
        listOf("25 min", "5 min", "10 min", "15 min", "45 min", "Custom").forEach { rule.onNodeWithText(it).assertExists() }
        rule.onNodeWithText("10 min").performClick()
        rule.waitForIdle()
        assertEquals(listOf(10), started)
        assertTrue(!menu.timerSheet.value)
    }

    @Test fun `with a timer on, the button says Show timer`() {
        timerOn = true
        host()
        menu.onDockTapped(); rule.waitForIdle()
        rule.onNodeWithText("Show timer").assertExists()
    }

    @Test fun `the group alone has no Timer button when the dock has no timer`() {
        rule.setContent { AuraDockTheme { DockControls(visible = true, timerRunning = false, onExit = {}, onTimer = null, onTouched = {}) } }
        rule.onNodeWithText("Exit dock").assertExists()
        rule.onNodeWithText("Timer").assertDoesNotExist()
    }
}
