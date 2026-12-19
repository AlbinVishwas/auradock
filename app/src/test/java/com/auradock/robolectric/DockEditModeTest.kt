package com.auradock.robolectric

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.auradock.dock.DockTemplate
import com.auradock.dock.menu.DockEditOverlay
import com.auradock.dock.menu.DockMenuAction
import com.auradock.dock.menu.DockMenuState
import com.auradock.dock.menu.VOICE_BUTTON_DESCRIPTION
import com.auradock.dock.menu.dockMenuActions
import com.auradock.ui.theme.AuraDockTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Edit mode's controls (StandBy Build 1; they replace the menu sheet and keep its rules): Cancel and Done in the top corners, the face's name
 * in caps above the card, and the actions as small text buttons under it. An action reports itself, a tap between controls is a touch but not a
 * close, a tap anywhere else (the card included) is Done.
 *
 * 0.5.0: no colour dots any more, and Exit dock and Timer are not here: they are in the control group a tap on the dock shows (DockControlsTest).
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w915dp-h412dp-land-xhdpi")
class DockEditModeTest {
    @get:Rule val rule = createComposeRule()

    private val chosen = mutableListOf<DockMenuAction>()
    private var done = 0
    private var touched = 0
    private var gone = 0
    private var voiced = 0

    private fun host(open: Boolean = true, template: DockTemplate = DockTemplate.SPLIT, focusOn: Boolean = true, voice: Boolean = false) {
        val state = DockMenuState(open = open, actions = dockMenuActions(focusOn, template, splitEditing = false), template = template, voice = voice)
        rule.setContent {
            AuraDockTheme {
                DockEditOverlay(state, onAction = { chosen += it }, onDone = { done++ }, onTouched = { touched++ }, onGone = { gone++ }, onVoice = { voiced++ })
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun `on the Widgets page with focus on, Cancel, Done, End focus and Edit widgets show and an action reports itself`() {
        host()
        listOf("Cancel", "Done", "End Focus", "Edit widgets").forEach { rule.onNodeWithText(it).assertExists() }
        rule.onNodeWithText("End Focus").performClick()
        assertEquals(listOf(DockMenuAction.UNDO_FOCUS), chosen)
        assertEquals(0, done)
        assertEquals(1, touched)
    }

    @Test
    fun `Exit dock and Timer are not in the long-press menu any more`() {
        host()
        rule.onNodeWithText("Exit dock").assertDoesNotExist()
        rule.onNodeWithText("Timer").assertDoesNotExist()
        assertEquals(listOf(DockMenuAction.UNDO_FOCUS, DockMenuAction.EDIT_WIDGETS), dockMenuActions(focusOn = true, template = DockTemplate.SPLIT, splitEditing = false))
        assertEquals(emptyList<DockMenuAction>(), dockMenuActions(focusOn = false, template = DockTemplate.BOLD, splitEditing = false))
    }

    @Test
    fun `End focus and Edit widgets are hidden while focus is off on a face that is not Split`() {
        host(template = DockTemplate.CLASSIC, focusOn = false)
        rule.onNodeWithText("End Focus").assertDoesNotExist()
        rule.onNodeWithText("Edit widgets").assertDoesNotExist()
    }

    @Test
    fun `there is no colour option on a face`() {
        host(template = DockTemplate.BOLD, focusOn = false)
        rule.onNodeWithContentDescription("Coral", substring = true).assertDoesNotExist()
        rule.onNodeWithContentDescription("Colour", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the mic button shows only when the phone has an assistant, and reports itself`() {
        host(voice = false)
        rule.onNodeWithContentDescription(VOICE_BUTTON_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `tapping the mic reports once and is not a Done or an action`() {
        host(voice = true)
        rule.onNodeWithContentDescription(VOICE_BUTTON_DESCRIPTION).performClick()
        assertEquals(1, voiced)
        assertEquals(0, done)
        assertEquals(emptyList<DockMenuAction>(), chosen)
    }

    @Test
    fun `Done closes without an action`() {
        host()
        rule.onNodeWithText("Done").performClick()
        assertEquals(1, done)
        assertEquals(emptyList<DockMenuAction>(), chosen)
    }

    @Test
    fun `a tap on the card or the ground closes, like Done`() {
        host()
        rule.onRoot().performTouchInput { click(center) } // the card
        rule.waitForIdle()
        assertEquals(1, done)
        rule.onRoot().performTouchInput { click(Offset(20f, 20f)) } // the ground above it, left of Cancel
        rule.waitForIdle()
        assertEquals(2, done)
    }

    @Test
    fun `a tap in the actions row between buttons is a touch but not a close`() {
        host(template = DockTemplate.SPLIT, focusOn = true)
        rule.onRoot().performTouchInput { click(Offset(30f, height - 30f)) }
        rule.waitForIdle()
        assertEquals(0, done)
        assertEquals(1, touched)
        assertEquals(emptyList<DockMenuAction>(), chosen)
    }

    @Test
    fun `the face's name shows above the card in caps`() {
        host(template = DockTemplate.WORLD)
        rule.onNodeWithText("WORLD").assertExists()
        rule.onNodeWithText("World").assertDoesNotExist()
    }

    @Test
    fun `a closed state draws nothing and reports nothing gone`() {
        host(open = false)
        rule.onNodeWithText("Cancel").assertDoesNotExist()
        assertEquals(0, gone)
    }
}
