package com.auradock.dock.menu

import com.auradock.dock.DockTemplate
import com.auradock.dock.menu.DockMenuAction.EDIT_WIDGETS
import com.auradock.dock.menu.DockMenuAction.EXIT
import com.auradock.dock.menu.DockMenuAction.UNDO_FOCUS
import com.auradock.dock.split.SplitSide
import com.auradock.ui.theme.AuraDockMotion
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DockMenuControllerTest {
    private class FakeHints(var value: Boolean = false) : HintFlag {
        var marks = 0
        override fun shown() = value
        override fun markShown() { value = true; marks++ }
    }

    private val focusOn = MutableStateFlow(true)
    private val ran = mutableListOf<DockMenuAction>()
    private val idle = AuraDockMotion.DockMenuIdle.toLong()
    private val hintDelay = AuraDockMotion.DockHintDelay.toLong()
    private val hintShown = AuraDockMotion.DockHintShown.toLong()

    private fun TestScope.controller(hints: HintFlag = FakeHints(value = true)) =
        DockMenuController(backgroundScope, focusOn, hints) { ran += it }

    @Test fun `a long press opens the menu with the actions frozen`() = runTest {
        val c = controller()
        c.onLongPress(800f, 1000f, DockTemplate.SPLIT)
        assertTrue(c.menu.value.open)
        assertEquals(listOf(UNDO_FOCUS, EDIT_WIDGETS), c.menu.value.actions)
        assertEquals(SplitSide.RIGHT, c.menu.value.editSide)
        focusOn.value = false
        assertEquals(listOf(UNDO_FOCUS, EDIT_WIDGETS), c.menu.value.actions)
    }

    @Test fun `a long press while open does nothing`() = runTest {
        val c = controller()
        c.onLongPress(100f, 1000f, DockTemplate.SPLIT)
        val before = c.menu.value
        c.onLongPress(900f, 1000f, DockTemplate.BOLD)
        assertEquals(before, c.menu.value)
    }

    @Test fun `the menu closes after five seconds with no touch`() = runTest {
        val c = controller()
        c.onLongPress(0f, 1000f, DockTemplate.BOLD)
        advanceTimeBy(idle - 1); runCurrent()
        assertTrue(c.menu.value.open)
        advanceTimeBy(2); runCurrent()
        assertFalse(c.menu.value.open)
        c.onSheetGone()
        assertTrue(ran.isEmpty())
    }

    @Test fun `a touch on the sheet restarts the five seconds`() = runTest {
        val c = controller()
        c.onLongPress(0f, 1000f, DockTemplate.BOLD)
        advanceTimeBy(idle - 1000); runCurrent()
        c.onSheetTouched()
        advanceTimeBy(idle - 1); runCurrent()
        assertTrue(c.menu.value.open)
        advanceTimeBy(2); runCurrent()
        assertFalse(c.menu.value.open)
    }

    @Test fun `choosing an action closes first and runs it once when the sheet is gone`() = runTest {
        val c = controller()
        c.onLongPress(0f, 1000f, DockTemplate.BOLD)
        c.choose(UNDO_FOCUS)
        assertFalse(c.menu.value.open)
        assertTrue(ran.isEmpty())
        c.onSheetGone()
        c.onSheetGone()
        assertEquals(listOf(UNDO_FOCUS), ran)
    }

    @Test fun `dismissing drops the pending action`() = runTest {
        val c = controller()
        c.onLongPress(0f, 1000f, DockTemplate.BOLD)
        c.dismiss()
        c.onSheetGone()
        assertTrue(ran.isEmpty())
    }

    @Test fun `the dock hiding closes the menu and drops the pending action`() = runTest {
        val c = controller()
        c.onLongPress(0f, 1000f, DockTemplate.BOLD)
        c.choose(UNDO_FOCUS)
        c.onDockHidden()
        c.onSheetGone()
        assertFalse(c.menu.value.open)
        assertTrue(ran.isEmpty())
    }

    @Test fun `undo focus does nothing if focus went off while open`() = runTest {
        val c = controller()
        c.onLongPress(0f, 1000f, DockTemplate.BOLD)
        c.choose(UNDO_FOCUS)
        focusOn.value = false
        c.onSheetGone()
        assertTrue(ran.isEmpty())
    }

    @Test fun `edit widgets sets the split editing side and closing edit clears it`() = runTest {
        val c = controller()
        c.onLongPress(100f, 1000f, DockTemplate.SPLIT)
        c.choose(EDIT_WIDGETS)
        assertNull(c.splitEditing.value)
        c.onSheetGone()
        assertEquals(SplitSide.LEFT, c.splitEditing.value)
        assertTrue(ran.isEmpty())
        c.onLongPress(100f, 1000f, DockTemplate.SPLIT)
        assertFalse(EDIT_WIDGETS in c.menu.value.actions)
        c.dismiss()
        c.setSplitEditing(null)
        assertNull(c.splitEditing.value)
        c.onLongPress(900f, 1000f, DockTemplate.SPLIT)
        c.choose(EDIT_WIDGETS); c.onSheetGone()
        c.onDockHidden()
        assertNull(c.splitEditing.value)
    }

    @Test fun `the hint shows after 1,5 s and hides after 6 s, then is marked shown`() = runTest {
        val hints = FakeHints()
        val c = controller(hints)
        c.onDockConditions(showing = true, promptShowing = false, stripShowing = false)
        advanceTimeBy(hintDelay - 1); runCurrent()
        assertFalse(c.hint.value)
        advanceTimeBy(2); runCurrent()
        assertTrue(c.hint.value)
        assertEquals(0, hints.marks)
        advanceTimeBy(hintShown); runCurrent()
        assertFalse(c.hint.value)
        assertEquals(1, hints.marks)
    }

    @Test fun `the hint waits for the prompt and the strip`() = runTest {
        val hints = FakeHints()
        val c = controller(hints)
        c.onDockConditions(showing = true, promptShowing = true, stripShowing = false)
        advanceTimeBy(hintDelay * 3); runCurrent()
        assertFalse(c.hint.value)
        c.onDockConditions(showing = true, promptShowing = false, stripShowing = false)
        advanceTimeBy(hintDelay - 500); runCurrent()
        c.onDockConditions(showing = true, promptShowing = false, stripShowing = true) // a strip: the count starts again when it goes
        advanceTimeBy(hintDelay * 3); runCurrent()
        assertFalse(c.hint.value)
        c.onDockConditions(showing = true, promptShowing = false, stripShowing = false)
        advanceTimeBy(hintDelay - 1); runCurrent()
        assertFalse(c.hint.value)
        advanceTimeBy(2); runCurrent()
        assertTrue(c.hint.value)
        c.onDockConditions(showing = true, promptShowing = false, stripShowing = true) // already on screen: it stays and finishes
        assertTrue(c.hint.value)
        advanceTimeBy(hintShown); runCurrent()
        assertFalse(c.hint.value)
        assertEquals(1, hints.marks)
    }

    @Test fun `opening the menu before the hint marks it shown and it never appears`() = runTest {
        val hints = FakeHints()
        val c = controller(hints)
        c.onDockConditions(showing = true, promptShowing = false, stripShowing = false)
        advanceTimeBy(hintDelay / 2); runCurrent()
        c.onLongPress(0f, 1000f, DockTemplate.BOLD)
        assertEquals(1, hints.marks)
        c.dismiss()
        c.onDockConditions(showing = true, promptShowing = false, stripShowing = false)
        advanceTimeBy(hintDelay + hintShown); runCurrent()
        assertFalse(c.hint.value)
        assertEquals(1, hints.marks)
    }

    @Test fun `the hint never shows when already shown`() = runTest {
        val hints = FakeHints(value = true)
        val c = controller(hints)
        c.onDockConditions(showing = true, promptShowing = false, stripShowing = false)
        advanceTimeBy(hintDelay + hintShown); runCurrent()
        assertFalse(c.hint.value)
        assertEquals(0, hints.marks)
    }

    @Test fun `the dock closing while the hint shows does not mark it shown`() = runTest {
        val hints = FakeHints()
        val c = controller(hints)
        c.onDockConditions(showing = true, promptShowing = false, stripShowing = false)
        advanceTimeBy(hintDelay + 1); runCurrent()
        assertTrue(c.hint.value)
        c.onDockHidden()
        assertFalse(c.hint.value)
        assertEquals(0, hints.marks)
    }

    private val notice = AuraDockMotion.FocusOffNotice.toLong()

    @Test fun `End focus shows the confirmation for three seconds`() = runTest {
        val c = controller()
        c.onLongPress(0f, 1000f, DockTemplate.BOLD)
        c.choose(UNDO_FOCUS)
        assertFalse(c.focusOffNotice.value) // not while the sheet is still leaving
        c.onSheetGone()
        assertEquals(listOf(UNDO_FOCUS), ran)
        assertTrue(c.focusOffNotice.value)
        advanceTimeBy(notice - 1); runCurrent()
        assertTrue(c.focusOffNotice.value)
        advanceTimeBy(2); runCurrent()
        assertFalse(c.focusOffNotice.value)
    }

    @Test fun `after End focus the menu does not offer it again, even if Focus is still reported on`() = runTest {
        val c = controller()
        c.onLongPress(0f, 1000f, DockTemplate.BOLD)
        c.choose(UNDO_FOCUS)
        c.onSheetGone()
        // Whatever the phone reports (a restore that did not take, Focus switched back on), this dock has used its Undo.
        assertTrue(focusOn.value)
        c.onLongPress(0f, 1000f, DockTemplate.BOLD)
        assertEquals(emptyList<DockMenuAction>(), c.menu.value.actions)
    }

    @Test fun `a new dock offers End focus again`() = runTest {
        val c = controller()
        c.onLongPress(0f, 1000f, DockTemplate.BOLD)
        c.choose(UNDO_FOCUS)
        c.onSheetGone()
        c.onDockHidden()
        assertFalse(c.focusOffNotice.value)
        c.onLongPress(0f, 1000f, DockTemplate.BOLD)
        assertEquals(listOf(UNDO_FOCUS), c.menu.value.actions)
    }

    @Test fun `no confirmation when Focus went off before the sheet left`() = runTest {
        val c = controller()
        c.onLongPress(0f, 1000f, DockTemplate.BOLD)
        c.choose(UNDO_FOCUS)
        focusOn.value = false
        c.onSheetGone()
        assertTrue(ran.isEmpty())
        assertFalse(c.focusOffNotice.value)
    }
}
