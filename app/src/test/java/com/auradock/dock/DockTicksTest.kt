package com.auradock.dock

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DockTicksTest {
    @Test fun `a tick is there at once and gone after the hold`() = runTest {
        val ticks = DockTicks(backgroundScope, holdMillis = 600)
        ticks.ticked(7)
        assertEquals(setOf(7L), ticks.ids.toSet())
        advanceTimeBy(599)
        assertEquals(setOf(7L), ticks.ids.toSet())
        advanceTimeBy(2)
        assertEquals(emptySet<Long>(), ticks.ids.toSet())
    }

    @Test fun `un-ticking takes the id out at once and its old wait does nothing later`() = runTest {
        val ticks = DockTicks(backgroundScope, holdMillis = 600)
        ticks.ticked(7)
        advanceTimeBy(300)
        ticks.unticked(7)
        assertEquals(emptySet<Long>(), ticks.ids.toSet())
        ticks.ticked(7) // ticked again 300 ms in: the first wait must not end this one early
        advanceTimeBy(400)
        assertEquals(setOf(7L), ticks.ids.toSet())
    }

    @Test fun `a second tick of the same task restarts its wait`() = runTest {
        val ticks = DockTicks(backgroundScope, holdMillis = 600)
        ticks.ticked(7)
        advanceTimeBy(500)
        ticks.ticked(7)
        advanceTimeBy(500)
        assertEquals(setOf(7L), ticks.ids.toSet())
        advanceTimeBy(101)
        assertEquals(emptySet<Long>(), ticks.ids.toSet())
    }

    @Test fun `two tasks ticked at different times each leave on their own`() = runTest {
        val ticks = DockTicks(backgroundScope, holdMillis = 600)
        ticks.ticked(1)
        advanceTimeBy(400)
        ticks.ticked(2)
        advanceTimeBy(250)
        assertEquals(setOf(2L), ticks.ids.toSet())
        advanceTimeBy(400)
        assertEquals(emptySet<Long>(), ticks.ids.toSet())
    }
}
