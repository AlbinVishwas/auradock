package com.auradock.dock.night

import com.auradock.dock.ChargerType
import com.auradock.dock.chargerTypeOf
import com.auradock.ui.theme.AuraDockNight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NightStateMachineTest {
    private val hold = NightStateMachine.HOLD_MS

    @Test fun `the thresholds and the hold are 3 lux, 10 lux and 10 seconds`() {
        assertEquals(3f, NightStateMachine.ON_BELOW_LUX, 0f)
        assertEquals(10f, NightStateMachine.OFF_ABOVE_LUX, 0f)
        assertEquals(10_000L, hold)
    }

    @Test fun `it starts off and stays off with no readings`() {
        val m = NightStateMachine()
        assertFalse(m.on)
        assertFalse(m.onTime(1_000_000))
    }

    @Test fun `a dark reading turns it on only after ten seconds`() {
        val m = NightStateMachine()
        assertFalse(m.onReading(1f, 0))
        assertFalse(m.onTime(hold - 1))
        assertTrue(m.onTime(hold))
    }

    @Test fun `a sensor that keeps sending dark readings turns it on at the same moment`() {
        val m = NightStateMachine()
        var t = 0L
        while (t < hold) { assertFalse(m.onReading(2f, t)); t += 2_000 }
        assertTrue(m.onReading(2f, hold))
    }

    @Test fun `exactly 3 lux is not dark`() {
        val m = NightStateMachine()
        m.onReading(3f, 0)
        assertFalse(m.onTime(hold * 5))
    }

    @Test fun `a reading above 3 lux in the middle of the hold starts the count again`() {
        val m = NightStateMachine()
        m.onReading(1f, 0)
        m.onReading(5f, 6_000) // between the thresholds: not dark, the count is lost
        m.onReading(1f, 7_000)
        assertFalse(m.onTime(7_000 + hold - 1))
        assertTrue(m.onTime(7_000 + hold))
    }

    private fun dark(): NightStateMachine = NightStateMachine().also { it.onReading(0f, 0); it.onTime(hold) }

    @Test fun `once on, readings between 3 and 10 lux keep it on`() {
        val m = dark()
        assertTrue(m.on)
        m.onReading(3f, hold + 1)
        assertTrue(m.onTime(hold * 10))
        m.onReading(10f, hold * 11) // exactly 10 is not above 10
        assertTrue(m.onTime(hold * 20))
    }

    @Test fun `once on, bright light turns it off only after ten seconds`() {
        val m = dark()
        val t0 = hold + 100
        assertTrue(m.onReading(50f, t0))
        assertTrue(m.onTime(t0 + hold - 1))
        assertFalse(m.onTime(t0 + hold))
    }

    @Test fun `a dip back to 10 lux or less during the bright hold starts the count again`() {
        val m = dark()
        val t0 = hold + 100
        m.onReading(50f, t0)
        m.onReading(8f, t0 + 5_000)
        m.onReading(50f, t0 + 6_000)
        assertTrue(m.onTime(t0 + 6_000 + hold - 1))
        assertFalse(m.onTime(t0 + 6_000 + hold))
    }

    @Test fun `hysteresis does not flicker when the light sits between the thresholds`() {
        val m = NightStateMachine()
        var t = 0L
        repeat(60) { m.onReading(if (it % 2 == 0) 4f else 9f, t); t += 5_000 }
        assertFalse(m.on)
    }

    @Test fun `reset forgets the reading and turns it off`() {
        val m = dark()
        m.reset()
        assertFalse(m.on)
        assertFalse(m.onTime(hold * 100)) // no reading left to hold
    }

    // ── the setting ───────────────────────────────────────────────────────────

    @Test fun `Always and Off ignore the room, Auto follows it`() {
        assertTrue(nightRedActive(NightMode.ALWAYS, autoDark = false))
        assertFalse(nightRedActive(NightMode.OFF, autoDark = true))
        assertTrue(nightRedActive(NightMode.AUTO, autoDark = true))
        assertFalse(nightRedActive(NightMode.AUTO, autoDark = false))
    }

    @Test fun `the mode is read back from its code and defaults to Auto`() {
        NightMode.entries.forEach { assertEquals(it, NightMode.parse(it.code)) }
        assertEquals(NightMode.AUTO, NightMode.parse(null))
        assertEquals(NightMode.AUTO, NightMode.parse("garbage"))
    }

    // ── the red ───────────────────────────────────────────────────────────────

    private fun apply(m: androidx.compose.ui.graphics.ColorMatrix, r: Float, g: Float, b: Float): Triple<Float, Float, Float> {
        val v = m.values
        fun row(i: Int) = (v[i * 5] * r + v[i * 5 + 1] * g + v[i * 5 + 2] * b + v[i * 5 + 4] / 255f).coerceIn(0f, 1f)
        return Triple(row(0), row(1), row(2))
    }

    @Test fun `at fraction 0 the matrix leaves colours alone`() {
        val (r, g, b) = apply(nightRedMatrix(0f), 0.2f, 0.5f, 0.9f)
        assertEquals(0.2f, r, 1e-4f); assertEquals(0.5f, g, 1e-4f); assertEquals(0.9f, b, 1e-4f)
    }

    @Test fun `fully red, white is the deep red and black stays black`() {
        val red = AuraDockNight.Red
        val white = apply(nightRedMatrix(1f), 1f, 1f, 1f)
        val lift = AuraDockNight.ContrastGain + AuraDockNight.ContrastOffset // white's luminance (1) through the curve
        assertEquals(minOf(1f, red.red * lift), white.first, 1e-3f)
        assertEquals(red.green * lift, white.second, 1e-3f)
        assertEquals(red.blue * lift, white.third, 1e-3f)
        assertEquals(Triple(0f, 0f, 0f), apply(nightRedMatrix(1f), 0f, 0f, 0f))
    }

    @Test fun `fully red, the three text tiers stay in order and are all red`() {
        val m = nightRedMatrix(1f)
        val primary = apply(m, 0xF2 / 255f, 0xF1 / 255f, 0xEA / 255f)
        val secondary = apply(m, 0xE4 / 255f, 0xE3 / 255f, 0xDC / 255f)
        val tertiary = apply(m, 0xD2 / 255f, 0xD1 / 255f, 0xCA / 255f)
        assertTrue(primary.first > secondary.first && secondary.first > tertiary.first && tertiary.first > 0.5f)
        listOf(primary, secondary, tertiary).forEach { assertTrue("only the red channel dominates", it.first > it.second * 4 && it.second >= it.third) }
    }

    @Test fun `the fade is the blend of the two`() {
        val half = apply(nightRedMatrix(0.5f), 1f, 1f, 1f)
        assertTrue(half.second > AuraDockNight.Red.green && half.second < 1f) // greener than the red, less than white
    }

    // ── chargers ──────────────────────────────────────────────────────────────

    @Test fun `AC, USB and dock are wired, wireless is wireless, not charging is wired`() {
        assertEquals(ChargerType.WIRED, chargerTypeOf(android.os.BatteryManager.BATTERY_PLUGGED_AC))
        assertEquals(ChargerType.WIRED, chargerTypeOf(android.os.BatteryManager.BATTERY_PLUGGED_USB))
        assertEquals(ChargerType.WIRED, chargerTypeOf(android.os.BatteryManager.BATTERY_PLUGGED_DOCK))
        assertEquals(ChargerType.WIRELESS, chargerTypeOf(android.os.BatteryManager.BATTERY_PLUGGED_WIRELESS))
        assertEquals(ChargerType.WIRED, chargerTypeOf(0))
    }
}
