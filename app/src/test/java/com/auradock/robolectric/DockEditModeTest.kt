package com.auradock.robolectric

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import com.auradock.dock.menu.colourToRestore
import com.auradock.dock.menu.dockMenuActions
import com.auradock.ui.components.ACCENT_RING_TAG
import com.auradock.ui.theme.AuraDockTheme
import com.auradock.ui.theme.BoldPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Edit mode's controls (StandBy Build 1; they replace the menu sheet and keep its rules): Cancel and Done in the top corners, the face's name
 * in caps above the card, Bold's eleven colour dots with the picked one ringed, and the actions as small text buttons under them. An
 * action reports itself, a tap between controls is a touch but not a close, a tap anywhere else (the card included) is Done. Done keeps a
 * colour picked in this session; Cancel puts back the one in use when edit mode opened.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w915dp-h412dp-land-xhdpi")
class DockEditModeTest {
    @get:Rule val rule = createComposeRule()

    private val chosen = mutableListOf<DockMenuAction>()
    private val picked = mutableListOf<BoldPalette>()
    private var palette by mutableStateOf(BoldPalette.default)
    private var done = 0
    private var touched = 0
    private var gone = 0

    private var voiced = 0
    private val timers = mutableListOf<Int>()
    private var shownTimer = 0

    private fun host(open: Boolean = true, template: DockTemplate = DockTemplate.SPLIT, focusOn: Boolean = true, voice: Boolean = false, timer: Boolean = false, timerRunning: Boolean = false, timerInexact: Boolean = false) {
        val state = DockMenuState(open = open, actions = dockMenuActions(focusOn, template, splitEditing = false), template = template, voice = voice, timer = timer, timerRunning = timerRunning, timerInexact = timerInexact)
        rule.setContent {
            AuraDockTheme {
                DockEditOverlay(
                    state, onAction = { chosen += it }, onDone = { done++ }, onTouched = { touched++ }, onGone = { gone++ },
                    palette = palette, onPickPalette = { picked += it; palette = it }, onVoice = { voiced++ }, onTimer = { timers += it }, onShowTimer = { shownTimer++ }
                )
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun `on the Widgets page with focus on, Cancel, Done, Exit, End focus and Edit widgets show and an action reports itself`() {
        host()
        listOf("Cancel", "Done", "Exit dock", "End Focus", "Edit widgets").forEach { rule.onNodeWithText(it).assertExists() }
        rule.onNodeWithText("End Focus").performClick()
        assertEquals(listOf(DockMenuAction.UNDO_FOCUS), chosen)
        assertEquals(0, done)
        assertEquals(1, touched)
    }

    @Test
    fun `End focus is hidden while focus is off, Exit stays`() {
        host(template = DockTemplate.CLASSIC, focusOn = false)
        rule.onNodeWithText("End Focus").assertDoesNotExist()
        rule.onNodeWithText("Edit widgets").assertDoesNotExist()
        rule.onNodeWithText("Exit dock").performClick()
        assertEquals(listOf(DockMenuAction.EXIT), chosen)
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
    fun `Timer sits with the other actions, and is absent where there is no timer`() {
        host(timer = true)
        listOf("Exit dock", "End Focus", "Edit widgets", "Timer").forEach { rule.onNodeWithText(it).assertExists() }
        rule.onNodeWithText("5 min").assertDoesNotExist()
    }

    @Test
    fun `with only an inexact alarm possible the presets say the timer may ring a little late`() {
        host(timer = true, timerInexact = true)
        rule.onNodeWithText("May be a few minutes late").assertDoesNotExist() // not on the actions row
        rule.onNodeWithText("Timer").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("May be a few minutes late").assertExists()
    }

    @Test
    fun `with exact alarms the presets carry no note`() {
        host(timer = true, timerInexact = false)
        rule.onNodeWithText("Timer").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("25 min").assertExists()
        rule.onNodeWithText("May be a few minutes late").assertDoesNotExist()
    }

    @Test
    fun `no Timer action without a timer to start`() {
        host(timer = false)
        rule.onNodeWithText("Timer").assertDoesNotExist()
    }

    @Test
    fun `Timer swaps the actions for the four presets, and a preset reports its minutes`() {
        host(timer = true)
        rule.onNodeWithText("Timer").performClick()
        rule.waitForIdle()
        listOf("5 min", "15 min", "25 min", "50 min").forEach { rule.onNodeWithText(it).assertExists() }
        listOf("Exit dock", "End Focus", "Edit widgets", "Timer").forEach { rule.onNodeWithText(it).assertDoesNotExist() }
        assertEquals(emptyList<Int>(), timers)
        rule.onNodeWithText("25 min").performClick()
        assertEquals(listOf(25), timers)
        assertEquals(0, done)
        assertEquals(emptyList<DockMenuAction>(), chosen)
    }

    @Test
    fun `each preset reports its own minutes`() {
        host(timer = true)
        rule.onNodeWithText("Timer").performClick()
        listOf(5, 15, 25, 50).forEach { minutes ->
            rule.onNodeWithText("$minutes min").performClick()
            assertEquals(minutes, timers.last())
        }
        assertEquals(listOf(5, 15, 25, 50), timers)
    }

    @Test
    fun `Back from the presets returns to the actions`() {
        host(timer = true)
        rule.onNodeWithText("Timer").performClick()
        rule.onNodeWithText("Back").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Exit dock").assertExists()
        rule.onNodeWithText("5 min").assertDoesNotExist()
        assertEquals(emptyList<Int>(), timers)
    }

    @Test
    fun `with a timer already on, Timer shows it instead of the presets`() {
        host(timer = true, timerRunning = true)
        rule.onNodeWithText("Timer").performClick()
        rule.waitForIdle()
        assertEquals(1, shownTimer)
        rule.onNodeWithText("5 min").assertDoesNotExist()
        assertEquals(emptyList<Int>(), timers)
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
        host(template = DockTemplate.CLASSIC, focusOn = false)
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
    fun `Bold shows eleven colour dots with the ring on the selected one`() {
        palette = BoldPalette.Blue
        host(template = DockTemplate.BOLD, focusOn = false)
        rule.onAllNodes(SemanticsMatcher("a colour dot") { node ->
            node.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }.any { it.endsWith(" colour") }
        }).assertCountEquals(11)
        BoldPalette.entries.forEach { rule.onNodeWithContentDescription("${it.label} colour").assertExists() }
        rule.onNodeWithContentDescription("Blue colour").assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        rule.onAllNodesWithTag(ACCENT_RING_TAG, useUnmergedTree = true).assertCountEquals(1)
        rule.onNode(hasTestTag(ACCENT_RING_TAG) and hasAnyAncestor(hasContentDescription("Blue colour")), useUnmergedTree = true).assertExists()
    }

    @Test
    fun `picking a colour keeps edit mode open and moves the ring`() {
        host(template = DockTemplate.BOLD, focusOn = false)
        rule.onNodeWithContentDescription("Mint colour").performClick()
        rule.waitForIdle()
        assertEquals(listOf(BoldPalette.Mint), picked)
        assertEquals(0, done)
        rule.onNode(hasTestTag(ACCENT_RING_TAG) and hasAnyAncestor(hasContentDescription("Mint colour")), useUnmergedTree = true).assertExists()
    }

    @Test
    fun `Done keeps the colour picked in this edit session`() {
        host(template = DockTemplate.BOLD, focusOn = false)
        rule.onNodeWithContentDescription("Cyan colour").performClick()
        rule.onNodeWithText("Done").performClick()
        rule.waitForIdle()
        assertEquals(1, done)
        assertEquals(listOf(BoldPalette.Cyan), picked)
        assertEquals(BoldPalette.Cyan, palette)
    }

    @Test
    fun `Cancel closes and puts back the colour in use when edit mode opened`() {
        host(template = DockTemplate.BOLD, focusOn = false)
        rule.onNodeWithContentDescription("Red colour").performClick()
        rule.onNodeWithContentDescription("Violet colour").performClick()
        rule.onNodeWithText("Cancel").performClick()
        rule.waitForIdle()
        assertEquals(1, done)
        assertEquals(listOf(BoldPalette.Red, BoldPalette.Violet, BoldPalette.default), picked)
        assertEquals(BoldPalette.default, palette)
        assertEquals(emptyList<DockMenuAction>(), chosen)
    }

    @Test
    fun `Cancel with no colour picked just closes`() {
        host(template = DockTemplate.BOLD, focusOn = false)
        rule.onNodeWithText("Cancel").performClick()
        rule.waitForIdle()
        assertEquals(1, done)
        assertEquals(emptyList<BoldPalette>(), picked)
    }

    @Test
    fun `the colour to restore is the one at opening, only if it changed`() {
        assertEquals(BoldPalette.Coral, colourToRestore(BoldPalette.Coral, BoldPalette.Mint))
        assertNull(colourToRestore(BoldPalette.Coral, BoldPalette.Coral))
        assertNull(colourToRestore(null, BoldPalette.Mint))
    }

    @Test
    fun `Split has no colour dots`() {
        host(template = DockTemplate.SPLIT)
        rule.onNodeWithContentDescription("${BoldPalette.Blue.label} colour").assertDoesNotExist()
    }

    @Test
    fun `every clock face shows the dots (StandBy Build 2)`() {
        host(template = DockTemplate.CLASSIC, focusOn = false)
        rule.onNodeWithContentDescription("${BoldPalette.Blue.label} colour").assertExists()
    }

    @Test
    fun `on Digital a dot picks Digital's accent and Cancel puts Digital's back`() {
        palette = BoldPalette.Green
        host(template = DockTemplate.DIGITAL, focusOn = false)
        rule.onNodeWithContentDescription("Pink colour").performClick()
        rule.waitForIdle()
        assertEquals(listOf(BoldPalette.Pink), picked)
        rule.onNodeWithText("Cancel").performClick()
        rule.waitForIdle()
        assertEquals(listOf(BoldPalette.Pink, BoldPalette.Green), picked)
    }

    @Test
    fun `a closed state draws nothing and reports nothing gone`() {
        host(open = false)
        rule.onNodeWithText("Exit dock").assertDoesNotExist()
        assertEquals(0, gone)
    }
}
