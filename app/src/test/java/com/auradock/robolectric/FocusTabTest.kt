package com.auradock.robolectric

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.auradock.Features
import com.auradock.sessions.WeeklyFocus
import com.auradock.ui.focus.FocusScreen
import com.auradock.ui.focus.FocusSettingsActions
import com.auradock.ui.focus.FocusSettingsUiState
import com.auradock.ui.focus.ringTime
import com.auradock.ui.theme.AuraDockTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The Focus tab (0.4.4): starting a session, the running view (never a second start), and rituals behind FEATURE_RITUALS. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class FocusTabTest {
    @get:Rule val rule = createComposeRule()

    private val started = mutableListOf<Int>()
    private var ended = 0
    private val now = 1_700_000_000_000L
    private val state = FocusSettingsUiState(
        focusWhileDocked = true, hasDndAccess = true, hasNotificationAccess = true, apps = emptyList(), pickedApps = listOf("a"),
        showMessageText = false, dockFromAnywhere = false, overlayGranted = false, weeklyFocus = WeeklyFocus(List(7) { 0L })
    )

    @After fun flagOff() { Features.FEATURE_RITUALS = false }

    private fun host(s: FocusSettingsUiState) = rule.setContent {
        AuraDockTheme { FocusScreen(s, FocusSettingsActions(onStartFocus = { started += it }, onEndFocus = { ended++ }), clock = { now }) }
    }

    @Test fun `start focus uses the last length until a chip is picked`() {
        host(state)
        rule.onNodeWithText("50:00").assertExists()
        rule.onNodeWithText("25").performClick()
        rule.onNodeWithText("25:00").assertExists()
        rule.onNodeWithText("Start focus").performScrollTo().performClick()
        assertEquals(listOf(25), started)
    }

    @Test fun `a running session offers End session and no second start`() {
        host(state.copy(focusSessionEndsAt = now + 1_930_000L))
        rule.onNodeWithText("32:10").assertExists()
        rule.onNodeWithText("of 50 min").assertExists()
        rule.onNodeWithText("Allowed: 0 people · 1 app").assertExists()
        rule.onNodeWithText("Start focus").assertDoesNotExist()
        rule.onNodeWithText("End session").performScrollTo().performClick()
        assertEquals(1, ended)
        rule.onNodeWithContentDescription("Back").performScrollTo().performClick()
        rule.onNodeWithText("Open session").assertExists()
        rule.onNodeWithText("Start focus").assertDoesNotExist()
    }

    @Test fun `session history is hidden while rituals are off`() {
        assertFalse(Features.FEATURE_RITUALS)
        host(state)
        rule.onNodeWithText("Dock your phone to start a focus session.").assertDoesNotExist()
    }

    @Test fun `session history shows with rituals on`() {
        Features.FEATURE_RITUALS = true
        host(state)
        rule.onNodeWithText("Dock your phone to start a focus session.").assertExists()
    }

    @Test fun `ring times are minutes and seconds`() {
        assertEquals("90:00", ringTime(90 * 60_000L))
        assertEquals("0:01", ringTime(1L))
    }
}
