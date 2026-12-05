package com.auradock.dock

import com.auradock.dock.world.GeoPoint
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.Locale

/** StandBy Build 2: the pure rules behind the Digital, Analog and Solar faces and Bold's Float alarm. */
class ClockFacesTest {
    private val utc: ZoneId = ZoneOffset.UTC
    private fun at(h: Int, m: Int, s: Int = 0, ms: Int = 0, day: Int = 8): Long =
        ZonedDateTime.of(2026, 1, day, h, m, s, ms * 1_000_000, utc).toInstant().toEpochMilli()

    private val hour = 3_600_000L

    // ── Digital ────────────────────────────────────────────────────────────────

    @Test fun `the Digital column has the weekday and day, the temperature and the alarm when there is one`() {
        val c = digitalColumn(at(7, 15), 21.4, at(8, 0, day = 9), use24Hour = false, zone = utc, locale = Locale.UK)
        assertEquals("THU", c.weekday) // 8 January 2026 is a Thursday
        assertEquals("8", c.day)
        assertEquals("21°", c.temperature)
        assertEquals("8:00 AM", c.alarm)
    }

    @Test fun `the Digital alarm line is hidden when no alarm is set, and the temperature when there is no weather`() {
        val c = digitalColumn(at(7, 15), null, null, use24Hour = false, zone = utc, locale = Locale.UK)
        assertEquals("THU", c.weekday)
        assertEquals("8", c.day)
        assertNull(c.temperature)
        assertNull(c.alarm)
    }

    @Test fun `the alarm reads 12-hour with AM and PM, or 24-hour`() {
        assertEquals("12:05 AM", alarmTimeLabel(at(0, 5), use24Hour = false, zone = utc))
        assertEquals("1:30 PM", alarmTimeLabel(at(13, 30), use24Hour = false, zone = utc))
        assertEquals("13:30", alarmTimeLabel(at(13, 30), use24Hour = true, zone = utc))
    }

    // ── Float (Bold) ──────────────────────────────────────────────────────────

    @Test fun `Float shows the alarm only within 12 hours`() {
        val now = at(22, 0)
        assertFalse(floatShowsAlarm(null, now))
        assertTrue(floatShowsAlarm(now + 8 * hour, now))
        assertTrue(floatShowsAlarm(now + 12 * hour, now))
        assertFalse(floatShowsAlarm(now + 12 * hour + 1, now))
        assertFalse(floatShowsAlarm(now - 1, now)) // already gone
    }

    // ── Analog ────────────────────────────────────────────────────────────────

    @Test fun `hand angles for given times`() {
        assertEquals(HandAngles(0f, 0f, 0f), analogAngles(at(0, 0), utc))
        assertEquals(HandAngles(90f, 0f, 0f), analogAngles(at(15, 0), utc))
        val half = analogAngles(at(10, 30, 15, 500), utc)
        assertEquals(315f, half.hour, 0.001f) // 10.5 hours x 30
        assertEquals(180f, half.minute, 0.001f) // the minute hand steps, it does not creep with the seconds
        assertEquals(93f, half.second, 0.001f) // 15.5 s x 6: the second hand sweeps
        assertEquals(354f, analogAngles(at(11, 59), utc).minute, 0.001f)
    }

    @Test fun `a hand always steps the short way round, forwards across 12`() {
        assertEquals(360f, shortestTarget(354f, 0f), 0.001f)
        assertEquals(6f, shortestTarget(0f, 6f), 0.001f)
        assertEquals(-6f, shortestTarget(0f, 354f), 0.001f)
    }

    @Test fun `no second hand at night`() {
        assertTrue(analogShowsSecondHand(night = false))
        assertFalse(analogShowsSecondHand(night = true))
    }

    // ── Solar ─────────────────────────────────────────────────────────────────

    @Test fun `the sky stops are chosen by the sun height`() {
        assertEquals(skyOf(SolarPhase.NIGHT), solarSky(-30.0, rising = true))
        assertEquals(skyOf(SolarPhase.DAY), solarSky(40.0, rising = false))
        assertEquals(skyOf(SolarPhase.DAWN), solarSky(0.0, rising = true))
        assertEquals(skyOf(SolarPhase.DUSK), solarSky(0.0, rising = false))
        assertEquals(SolarPhase.NIGHT to SolarPhase.DAWN, solarStops(-6.0, rising = true).let { it.first to it.second })
        assertEquals(SolarPhase.DUSK to SolarPhase.DAY, solarStops(7.5, rising = false).let { it.first to it.second })
        assertEquals(0.5f, solarStops(7.5, rising = false).third, 0.001f)
    }

    @Test fun `the named colours are the spec's`() {
        assertEquals(AuraDockColors.SolarDawnTop, skyOf(SolarPhase.DAWN).top) // peach
        assertEquals(AuraDockColors.SolarDawnBottom, skyOf(SolarPhase.DAWN).bottom) // lilac
        assertEquals(AuraDockColors.SolarNightBottom, AuraDockColors.Background) // deep blue to black
    }

    @Test fun `the sky changes continuously with no jump at any stop`() {
        var e = -20.0
        var last = solarSky(e, rising = true)
        while (e < 30.0) {
            e += 0.05
            val next = solarSky(e, rising = true)
            assertTrue("jump at $e", maxDiff(last, next) < 0.02f)
            last = next
        }
    }

    private fun maxDiff(a: SkyColors, b: SkyColors): Float = listOf(
        a.top.red - b.top.red, a.top.green - b.top.green, a.top.blue - b.top.blue,
        a.bottom.red - b.bottom.red, a.bottom.green - b.bottom.green, a.bottom.blue - b.bottom.blue
    ).maxOf { kotlin.math.abs(it) }

    @Test fun `the sun's height and direction at a place`() {
        val equator = GeoPoint(0.0, 0.0)
        val noon = ZonedDateTime.of(2026, 3, 20, 12, 0, 0, 0, utc).toInstant().toEpochMilli()
        assertTrue(sunElevation(noon, equator) > 80.0)
        assertTrue(sunElevation(noon + 12 * hour, equator) < -80.0)
        assertTrue(sunRising(noon - 6 * hour, equator))
        assertFalse(sunRising(noon + 6 * hour, equator))
        assertNotEquals(solarSky(sunElevation(noon, equator), true), solarSky(sunElevation(noon + 12 * hour, equator), true))
    }

    @Test fun `Solar fades in from black over 600 ms`() {
        assertEquals(600, AuraDockMotion.SolarFadeIn)
        assertEquals(1f, solarFadeAlpha(0), 0.001f)
        val mid = solarFadeAlpha(300)
        assertTrue(mid in 0.01f..0.99f)
        assertEquals(0f, solarFadeAlpha(600), 0.001f)
        assertEquals(0f, solarFadeAlpha(5_000), 0.001f)
    }

    // ── Accents ───────────────────────────────────────────────────────────────

    @Test fun `every face but Split takes an accent, Coral until one is picked (blue for the stretched-digit faces)`() {
        val none = FaceAccents()
        val stretched = setOf(DockTemplate.DIGITAL, DockTemplate.MINIMAL)
        DockTemplate.entries.forEach {
            assertEquals(if (it in stretched) com.auradock.ui.theme.BoldPalette.Blue else com.auradock.ui.theme.BoldPalette.Coral, none.of(it))
        }
        assertFalse(FaceAccents.takesAccent(DockTemplate.SPLIT))
        assertTrue(DockTemplate.entries.filter { it != DockTemplate.SPLIT }.all(FaceAccents::takesAccent))
        val picked = none.with(DockTemplate.ANALOG, com.auradock.ui.theme.BoldPalette.Cyan)
        assertEquals(com.auradock.ui.theme.BoldPalette.Cyan, picked.of(DockTemplate.ANALOG))
        assertEquals(com.auradock.ui.theme.BoldPalette.Coral, picked.of(DockTemplate.BOLD))
        assertNull(picked.picked(DockTemplate.MINIMAL))
    }
}
