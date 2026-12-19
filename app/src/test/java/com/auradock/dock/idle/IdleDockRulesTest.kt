package com.auradock.dock.idle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IdleDockRulesTest {
    private val onBattery = BatteryState(60, charging = false)
    private fun enter(
        after: IdleDockAfter = IdleDockAfter.MIN_2, open: Boolean = true, showing: Boolean = false, landscape: Boolean = true,
        battery: BatteryState = onBattery, idleMs: Long = 2 * 60_000L
    ) = IdleDockRules.shouldEnter(after, open, showing, landscape, battery, idleMs)

    @Test fun `it is off by default`() {
        assertEquals(IdleDockAfter.OFF, IdleDockAfter.default)
        assertFalse(enter(after = IdleDockAfter.OFF, idleMs = 10 * 60_000L))
    }

    @Test fun `it opens once the idle time is up and not before`() {
        assertTrue(enter())
        assertFalse(enter(idleMs = 2 * 60_000L - 1))
        assertTrue(enter(after = IdleDockAfter.MIN_1, idleMs = 60_000L))
        assertTrue(enter(after = IdleDockAfter.MIN_5, idleMs = 5 * 60_000L))
    }

    @Test fun `it needs the app open, a sideways phone and no charger`() {
        assertFalse(enter(open = false))
        assertFalse(enter(landscape = false))
        assertFalse(enter(battery = BatteryState(60, charging = true)))
        assertFalse(enter(showing = true))
    }

    @Test fun `it does not open on a nearly flat battery`() {
        assertTrue(enter(battery = BatteryState(20, false)))
        assertFalse(enter(battery = BatteryState(19, false)))
    }

    @Test fun `an idle dock on battery closes below 20 percent and never while charging`() {
        assertTrue(IdleDockRules.shouldLeave(true, BatteryState(19, false)))
        assertFalse(IdleDockRules.shouldLeave(true, BatteryState(20, false)))
        assertFalse(IdleDockRules.shouldLeave(true, BatteryState(5, true)))
        assertFalse(IdleDockRules.shouldLeave(false, BatteryState(5, false)))
    }

    @Test fun `saved names read back and unknown ones fall back to off`() {
        assertEquals(IdleDockAfter.MIN_5, IdleDockAfter.fromName("MIN_5"))
        assertEquals(IdleDockAfter.OFF, IdleDockAfter.fromName("nonsense"))
        assertEquals(IdleDockAfter.OFF, IdleDockAfter.fromName(null))
    }
}
