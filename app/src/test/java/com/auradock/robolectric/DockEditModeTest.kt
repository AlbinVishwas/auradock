package com.auradock.robolectric

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.auradock.dock.DockTemplate
import com.auradock.dock.menu.DockEditOverlay
import com.auradock.dock.menu.DockMenuAction
import com.auradock.dock.menu.DockMenuState
import com.auradock.dock.menu.dockMenuActions
import com.auradock.ui.theme.AuraDockTheme
import com.auradock.ui.theme.BoldPalette
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Edit mode's controls (0.3.6; they replace the menu sheet, and keep its rules): the actions row in order with Done last, an action pill
 * reports its action, a tap between controls is a touch but not a close, a tap anywhere else (the card included) is Done, the template's
 * name shows above the card, and Bold gets its colour dots.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w915dp-h412dp-land-xhdpi")
class DockEditModeTest {
    @get:Rule val rule = createComposeRule()

    private val chosen = mutableListOf<DockMenuAction>()
    private val picked = mutableListOf<BoldPalette>()
    private var done = 0
    private var touched = 0
    private var gone = 0

    private fun host(open: Boolean = true, template: DockTemplate = DockTemplate.SPLIT, focusOn: Boolean = true) {
        val state = DockMenuState(open = open, actions = dockMenuActions(focusOn, template, splitEditing = false), template = template)
        rule.setContent {
            AuraDockTheme {
                DockEditOverlay(
                    state, onAction = { chosen += it }, onDone = { done++ }, onTouched = { touched++ }, onGone = { gone++ },
                    palette = BoldPalette.entries.first(), onPickPalette = { picked += it }
                )
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun `on the Widgets page with focus on, Exit, Undo focus, Edit widgets and Done show and a pill reports its action`() {
        host()
        listOf("Exit dock", "Undo focus", "Edit widgets", "Done").forEach { rule.onNodeWithText(it).assertExists() }
        rule.onNodeWithText("Undo focus").performClick()
        assertEquals(listOf(DockMenuAction.UNDO_FOCUS), chosen)
        assertEquals(0, done)
        assertEquals(1, touched)
    }

    @Test
    fun `Undo focus is hidden while focus is off, Exit and Done stay`() {
        host(template = DockTemplate.CLASSIC, focusOn = false)
        rule.onNodeWithText("Undo focus").assertDoesNotExist()
        rule.onNodeWithText("Edit widgets").assertDoesNotExist()
        rule.onNodeWithText("Exit dock").performClick()
        assertEquals(listOf(DockMenuAction.EXIT), chosen)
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
        rule.onRoot().performTouchInput { click(Offset(20f, 20f)) } // the ground above it
        rule.waitForIdle()
        assertEquals(2, done)
    }

    @Test
    fun `a tap in the actions row between pills is a touch but not a close`() {
        host(template = DockTemplate.CLASSIC, focusOn = false)
        rule.onRoot().performTouchInput { click(Offset(30f, height - 30f)) }
        rule.waitForIdle()
        assertEquals(0, done)
        assertEquals(1, touched)
        assertEquals(emptyList<DockMenuAction>(), chosen)
    }

    @Test
    fun `the template's name shows above the card`() {
        host(template = DockTemplate.WORLD)
        rule.onNodeWithText("World").assertExists()
    }

    @Test
    fun `Bold shows its colour dots and picking one keeps edit mode open`() {
        host(template = DockTemplate.BOLD, focusOn = false)
        val second = BoldPalette.entries[1]
        rule.onNodeWithContentDescription("${second.label} colour").performClick()
        assertEquals(listOf(second), picked)
        assertEquals(0, done)
    }

    @Test
    fun `other faces have no colour dots`() {
        host(template = DockTemplate.MINIMAL)
        rule.onNodeWithContentDescription("${BoldPalette.entries[1].label} colour").assertDoesNotExist()
    }

    @Test
    fun `a closed state draws nothing and reports nothing gone`() {
        host(open = false)
        rule.onNodeWithText("Exit dock").assertDoesNotExist()
        assertEquals(0, gone)
    }
}
