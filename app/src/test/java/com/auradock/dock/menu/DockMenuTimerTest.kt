package com.auradock.dock.menu

import com.auradock.dock.DockTemplate
import com.auradock.dock.live.TimerEntry
import com.auradock.ui.theme.AuraDockMotion
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The control group a tap on the dock shows (0.5.0: Exit dock and Timer, replacing the two buttons at the bottom of edit mode) and the quick timer
 * sheet behind "Timer": a chip starts the timer at once, with no Start button.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DockMenuTimerTest {
    private class FakeTimer(override var running: Boolean = false, override val lastMinutes: Int? = null) : TimerEntry {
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
    private val shownFor = AuraDockMotion.DockControlsShown.toLong()

    private fun TestScope.controller(timer: TimerEntry?, focusOn: Boolean = false) =
        DockMenuController(backgroundScope, MutableStateFlow(focusOn), Hints(), null, timer) { ran += it }

    @Test fun `a tap shows the control group, and it goes after four seconds`() = runTest {
        val c = controller(FakeTimer())
        assertFalse(c.controls.value)
        c.onDockTapped()
        assertTrue(c.controls.value)
        advanceTimeBy(shownFor - 1); runCurrent()
        assertTrue(c.controls.value)
        advanceTimeBy(2); runCurrent()
        assertFalse(c.controls.value)
        assertEquals(4000, AuraDockMotion.DockControlsShown)
    }

    @Test fun `a touch on the group keeps it up another four seconds`() = runTest {
        val c = controller(FakeTimer())
        c.onDockTapped()
        advanceTimeBy(shownFor - 500); runCurrent()
        c.onControlsTouched()
        advanceTimeBy(shownFor - 1); runCurrent()
        assertTrue(c.controls.value)
        advanceTimeBy(2); runCurrent()
        assertFalse(c.controls.value)
    }

    @Test fun `Exit dock hides the group and exits once`() = runTest {
        val c = controller(FakeTimer())
        c.onDockTapped()
        c.exitFromControls()
        assertFalse(c.controls.value)
        assertEquals(listOf(DockMenuAction.EXIT), ran)
    }

    @Test fun `a long press takes the group away, and a tap while edit mode is open shows nothing`() = runTest {
        val c = controller(FakeTimer())
        c.onDockTapped()
        c.onLongPress(0f, 1000f, DockTemplate.BOLD)
        assertFalse(c.controls.value)
        c.onDockTapped()
        assertFalse(c.controls.value)
    }

    @Test fun `Timer opens the quick sheet when none is running, and a chip starts it at once`() = runTest {
        val timer = FakeTimer()
        val c = controller(timer)
        c.onDockTapped(); c.onTimerTapped()
        assertFalse(c.controls.value)
        assertTrue(c.timerSheet.value)
        c.startQuickTimer(10)
        assertFalse(c.timerSheet.value)
        assertEquals(listOf(10), timer.started)
    }

    @Test fun `with a timer already on, Timer brings it full screen and opens no sheet`() = runTest {
        val timer = FakeTimer(running = true)
        val c = controller(timer)
        c.onDockTapped(); c.onTimerTapped()
        assertFalse(c.timerSheet.value)
        assertEquals(1, timer.shown)
        assertEquals(emptyList<Int>(), timer.started)
    }

    @Test fun `a custom length is allowed, a length of zero or over a day is not`() = runTest {
        val timer = FakeTimer()
        val c = controller(timer)
        c.onTimerTapped(); c.startQuickTimer(0)
        assertTrue(c.timerSheet.value)
        c.startQuickTimer(24 * 60 + 1)
        assertTrue(c.timerSheet.value)
        c.startQuickTimer(7)
        assertEquals(listOf(7), timer.started)
    }

    @Test fun `the sheet closes by itself after ten idle seconds, and a touch restarts the time`() = runTest {
        val c = controller(FakeTimer())
        c.onTimerTapped()
        advanceTimeBy(AuraDockMotion.DockTimerSheetIdle - 1000L); runCurrent()
        c.onTimerSheetTouched()
        advanceTimeBy(AuraDockMotion.DockTimerSheetIdle - 1L); runCurrent()
        assertTrue(c.timerSheet.value)
        advanceTimeBy(2); runCurrent()
        assertFalse(c.timerSheet.value)
    }

    @Test fun `no timer, no Timer button action`() = runTest {
        val c = controller(null)
        c.onTimerTapped()
        assertFalse(c.timerSheet.value)
    }

    @Test fun `the dock going away takes the group and the sheet with it`() = runTest {
        val c = controller(FakeTimer())
        c.onDockTapped(); c.onTimerTapped()
        c.onDockTapped()
        c.onDockHidden()
        assertFalse(c.controls.value)
        assertFalse(c.timerSheet.value)
    }

    @Test fun `edit mode's presets under Timer still start once the sheet has gone (long-press route)`() = runTest {
        val timer = FakeTimer()
        val c = controller(timer)
        c.onLongPress(0f, 1000f, DockTemplate.BOLD)
        c.startTimer(25)
        assertEquals(emptyList<Int>(), timer.started)
        c.onSheetGone()
        assertEquals(listOf(25), timer.started)
    }
}
