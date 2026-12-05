package com.auradock.dock.menu

import com.auradock.dock.DockTemplate
import com.auradock.dock.live.TimerEntry
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Edit mode's "Timer" (STANDBY_BUILDS Build 4): a preset closes edit mode, and the timer starts once it has gone. */
@OptIn(ExperimentalCoroutinesApi::class)
class DockMenuTimerTest {
    private class FakeTimer(override var running: Boolean = false) : TimerEntry {
        val started = mutableListOf<Int>()
        var shown = 0
        override fun start(minutes: Int): Boolean { started += minutes; running = true; return true }
        override fun show() { shown++ }
    }

    private class Hints : HintFlag {
        override fun shown() = true
        override fun markShown() = Unit
    }

    private val ran = mutableListOf<DockMenuAction>()

    private fun TestScope.controller(timer: TimerEntry?, focusOn: Boolean = false) =
        DockMenuController(backgroundScope, MutableStateFlow(focusOn), Hints(), null, timer) { ran += it }

    private fun DockMenuController.open() = onLongPress(0f, 1000f, DockTemplate.BOLD)

    @Test fun `Timer is offered only where there is a timer, and says whether one is on`() = runTest {
        val none = controller(null); none.open()
        assertFalse(none.menu.value.timer)
        val idle = controller(FakeTimer()); idle.open()
        assertTrue(idle.menu.value.timer); assertFalse(idle.menu.value.timerRunning)
        val on = controller(FakeTimer(running = true)); on.open()
        assertTrue(on.menu.value.timer); assertTrue(on.menu.value.timerRunning)
    }

    @Test fun `a preset closes edit mode first and starts that many minutes once it has gone`() = runTest {
        listOf(5, 15, 25, 50).forEach { minutes ->
            val timer = FakeTimer()
            val c = controller(timer); c.open()
            c.startTimer(minutes)
            assertFalse(c.menu.value.open)
            assertEquals(emptyList<Int>(), timer.started)
            c.onSheetGone()
            assertEquals(listOf(minutes), timer.started)
            c.onSheetGone()
            assertEquals(listOf(minutes), timer.started)
        }
        assertTrue(ran.isEmpty())
    }

    @Test fun `a length that is not a preset, or a closed menu, starts nothing`() = runTest {
        val timer = FakeTimer()
        val c = controller(timer)
        c.startTimer(5); c.onSheetGone()
        c.open(); c.startTimer(7)
        assertTrue(c.menu.value.open)
        c.dismiss(); c.onSheetGone()
        assertEquals(emptyList<Int>(), timer.started)
    }

    @Test fun `with a timer already on, Timer brings it full screen and starts no other`() = runTest {
        val timer = FakeTimer(running = true)
        val c = controller(timer); c.open()
        c.showTimer()
        assertFalse(c.menu.value.open)
        assertEquals(0, timer.shown)
        c.onSheetGone()
        assertEquals(1, timer.shown)
        assertEquals(emptyList<Int>(), timer.started)
    }

    @Test fun `closing edit mode another way drops a pending timer`() = runTest {
        val timer = FakeTimer()
        val c = controller(timer)
        c.open(); c.startTimer(25); c.dismiss(); c.onSheetGone()
        c.open(); c.startTimer(25); c.onDockHidden(); c.onSheetGone()
        assertEquals(emptyList<Int>(), timer.started)
    }

    @Test fun `the rules for the other actions are unchanged by Timer`() = runTest {
        assertEquals(listOf(DockMenuAction.EXIT), dockMenuActions(focusOn = false, template = DockTemplate.BOLD, splitEditing = false))
        val timer = FakeTimer()
        val c = controller(timer, focusOn = true); c.open()
        assertEquals(listOf(DockMenuAction.EXIT, DockMenuAction.UNDO_FOCUS), c.menu.value.actions)
        c.choose(DockMenuAction.EXIT); c.onSheetGone()
        assertEquals(listOf(DockMenuAction.EXIT), ran)
        assertEquals(emptyList<Int>(), timer.started)
    }
}
