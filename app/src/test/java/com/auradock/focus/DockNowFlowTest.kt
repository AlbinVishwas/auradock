package com.auradock.focus

import org.junit.Assert.assertEquals
import org.junit.Test

class DockNowFlowTest {
    private var running = false
    private val started = mutableListOf<Int>()
    private val docks = mutableListOf<Boolean>() // withoutFocus
    private val remembered = mutableListOf<WhenIDock>()
    private val flow = DockNowFlow(
        focusRunning = { running },
        remember = { remembered += it },
        startFocusAndDock = { started += it; running = true; docks += false },
        dock = { docks += it }
    )

    @Test fun `with a session running Dock now docks at once and starts nothing, whatever the setting`() {
        running = true
        WhenIDock.entries.forEach { flow.tap(it, 50) }
        assertEquals(emptyList<Int>(), started)
        assertEquals(listOf(false, false, false), docks)
    }

    @Test fun `a session that started while the question was open is not started again or switched off`() {
        running = true
        flow.startFocus(25, dontAskAgain = false)
        flow.justDock(dontAskAgain = false)
        assertEquals(emptyList<Int>(), started)
        assertEquals(listOf(false, false), docks)
    }

    @Test fun `Always focus starts one session, and a second Dock now only docks`() {
        flow.tap(WhenIDock.ALWAYS_FOCUS, 90)
        flow.tap(WhenIDock.ALWAYS_FOCUS, 90)
        assertEquals(listOf(90), started)
        assertEquals(2, docks.size)
    }

    @Test fun `Just dock docks without focus`() {
        flow.tap(WhenIDock.JUST_DOCK, 50)
        assertEquals(emptyList<Int>(), started)
        assertEquals(listOf(true), docks)
    }

    @Test fun `the sheet saves the choice only with Don't ask again`() {
        flow.justDock(dontAskAgain = false)
        assertEquals(emptyList<WhenIDock>(), remembered)
        flow.justDock(dontAskAgain = true)
        flow.startFocus(25, dontAskAgain = true)
        assertEquals(listOf(WhenIDock.JUST_DOCK, WhenIDock.ALWAYS_FOCUS), remembered)
        assertEquals(listOf(25), started)
    }
}
