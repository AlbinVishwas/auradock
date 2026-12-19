package com.auradock.dock.live

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The timer's state machine and the numbers the screens draw from it (no Android, the clock is a variable). */
class TimerMachineTest {
    private var now = 1_000_000L
    private val timer = TimerMachine { now }

    private val minute = 60_000L

    @Test fun `it starts idle with nothing left`() {
        assertEquals(TimerPhase.IDLE, timer.snapshot.phase)
        assertEquals(0L, timer.snapshot.remaining(now))
        assertEquals(0f, timer.snapshot.fraction(now), 0f)
    }

    @Test fun `the presets are 5, 10, 15, 25 and 45 minutes`() {
        assertEquals(listOf(5, 10, 15, 25, 45), TimerPresetsMinutes)
    }

    @Test fun `start runs it for the length asked`() {
        assertTrue(timer.start(25))
        assertEquals(TimerPhase.RUNNING, timer.snapshot.phase)
        assertEquals(25 * minute, timer.snapshot.remaining(now))
        assertEquals(1f, timer.snapshot.fraction(now), 0f)
    }

    @Test fun `a length that is not 1 minute to a day is refused`() {
        assertFalse(timer.start(0))
        assertFalse(timer.start(-5))
        assertFalse(timer.start(MAX_TIMER_MINUTES + 1))
        assertEquals(TimerPhase.IDLE, timer.snapshot.phase)
    }

    @Test fun `the remaining time follows the clock, so it survives anything that does not touch the clock`() {
        timer.start(5)
        now += 90_000
        assertEquals(5 * minute - 90_000, timer.snapshot.remaining(now))
        assertEquals(0.7f, timer.snapshot.fraction(now), 0.0001f)
        // The same snapshot read again later gives the later answer: nothing was stored per second.
        now += 30_000
        assertEquals(5 * minute - 120_000, timer.snapshot.remaining(now))
    }

    @Test fun `pause freezes what is left and resume carries on from it`() {
        timer.start(5)
        now += 100_000
        timer.pause()
        assertEquals(TimerPhase.PAUSED, timer.snapshot.phase)
        val left = 5 * minute - 100_000
        assertEquals(left, timer.snapshot.remaining(now))
        now += 10 * minute // a long wait while paused changes nothing
        assertEquals(left, timer.snapshot.remaining(now))
        assertEquals(TimerPhase.PAUSED, timer.snapshot.phaseAt(now))

        timer.resume()
        assertEquals(TimerPhase.RUNNING, timer.snapshot.phase)
        assertEquals(left, timer.snapshot.remaining(now))
        now += 20_000
        assertEquals(left - 20_000, timer.snapshot.remaining(now))
    }

    @Test fun `pause and resume do nothing in the wrong state`() {
        timer.pause()
        timer.resume()
        assertEquals(TimerPhase.IDLE, timer.snapshot.phase)
        timer.start(5)
        timer.resume() // already running
        assertEquals(TimerPhase.RUNNING, timer.snapshot.phase)
    }

    @Test fun `cancel goes back to idle from running, paused and finished`() {
        timer.start(5)
        timer.cancel()
        assertEquals(TimerPhase.IDLE, timer.snapshot.phase)

        timer.start(5); timer.pause(); timer.cancel()
        assertEquals(TimerPhase.IDLE, timer.snapshot.phase)

        timer.start(5); now += 5 * minute; timer.settle(); timer.cancel()
        assertEquals(TimerPhase.IDLE, timer.snapshot.phase)
    }

    @Test fun `it finishes at the end, and settle reports that once`() {
        timer.start(5)
        now += 5 * minute - 1
        assertEquals(TimerPhase.RUNNING, timer.snapshot.phaseAt(now))
        assertFalse(timer.settle())

        now += 1
        // The snapshot already says FINISHED before settle has recorded it.
        assertEquals(TimerPhase.FINISHED, timer.snapshot.phaseAt(now))
        assertEquals(0L, timer.snapshot.remaining(now))
        assertTrue(timer.settle())
        assertEquals(TimerPhase.FINISHED, timer.snapshot.phase)
        assertFalse(timer.settle())
    }

    @Test fun `how long ago it finished is counted from the end, not from when it was noticed`() {
        timer.start(5)
        now += 5 * minute + 700
        assertEquals(700L, timer.snapshot.sinceFinished(now))
        timer.settle()
        now += 300
        assertEquals(1000L, timer.snapshot.sinceFinished(now))
        assertEquals(-1L, TimerSnapshot().sinceFinished(now))
    }

    @Test fun `pausing a timer that is already over finishes it instead`() {
        timer.start(5)
        now += 6 * minute
        timer.pause()
        assertEquals(TimerPhase.FINISHED, timer.snapshot.phase)
    }

    @Test fun `start while one is going replaces it`() {
        timer.start(25)
        now += 10 * minute
        timer.start(5)
        assertEquals(5 * minute, timer.snapshot.remaining(now))
        assertEquals(5 * minute, timer.snapshot.totalMs)
    }

    @Test fun `the last ten seconds are flagged, and only while running`() {
        timer.start(5)
        now += 5 * minute - 10_001
        assertFalse(timer.snapshot.inLastSeconds(now))
        now += 1
        assertTrue(timer.snapshot.inLastSeconds(now)) // exactly 10 s left
        now += 9_999
        assertTrue(timer.snapshot.inLastSeconds(now)) // 1 ms left
        now += 1
        assertFalse(timer.snapshot.inLastSeconds(now)) // over

        timer.start(5)
        now += 5 * minute - 5_000
        timer.pause()
        assertFalse(timer.snapshot.inLastSeconds(now)) // paused: no pulse
    }

    @Test fun `the pulse goes 1, 0·85, 1 once a second in the last ten seconds and is 1 outside them`() {
        assertEquals(1f, pulseAlpha(30_000), 0f)
        assertEquals(1f, pulseAlpha(0), 0f)
        assertEquals(1f, pulseAlpha(10_000), 0.0001f) // whole second: lit
        assertEquals(0.85f, pulseAlpha(9_500), 0.0001f) // half way between two whole seconds: dimmest
        assertEquals(1f, pulseAlpha(9_000), 0.0001f)
        val mid = pulseAlpha(9_750)
        assertTrue(mid > 0.85f && mid < 1f)
    }

    @Test fun `the flash is bright, dark, bright three times and then stays lit`() {
        assertEquals(1f, flashAlpha(0), 0.0001f)
        assertEquals(0f, flashAlpha(300), 0.0001f)
        assertEquals(1f, flashAlpha(600), 0.0001f)
        assertEquals(0f, flashAlpha(900), 0.0001f)
        assertEquals(0f, flashAlpha(1500), 0.0001f) // the third dip
        assertEquals(1f, flashAlpha(1800), 0f)
        assertEquals(1f, flashAlpha(5000), 0f)
        assertEquals(1f, flashAlpha(-1), 0f)
        // Three dips in the flashing window.
        val dips = (0 until 1800 step 300).count { flashAlpha(it.toLong()) < 0.01f }
        assertEquals(3, dips)
    }

    @Test fun `the time reads m-ss, rounds up, and shows hours only when it has them`() {
        assertEquals("25:00", formatClock(25 * minute))
        assertEquals("4:05", formatClock(4 * minute + 5_000))
        assertEquals("0:01", formatClock(1))
        assertEquals("0:01", formatClock(1_000))
        assertEquals("0:02", formatClock(1_001))
        assertEquals("0:00", formatClock(0))
        assertEquals("0:00", formatClock(-50))
        assertEquals("1:05:00", formatClock(65 * minute))
    }

    @Test fun `the text changes when the remainder passes a whole second`() {
        assertEquals(1000L, untilNextSecond(60_000))
        assertEquals(500L, untilNextSecond(1_500))
        assertEquals(1L, untilNextSecond(1_001))
    }

    @Test fun `the focus bar is full at the start of an hour, empty at its end, then starts over`() {
        assertEquals(1f, focusFraction(0), 0f)
        assertEquals(0.5f, focusFraction(30 * minute), 0.0001f)
        assertEquals(1f, focusFraction(60 * minute), 0.0001f)
        assertEquals(0.75f, focusFraction(75 * minute), 0.0001f)
        assertEquals(1f, focusFraction(-5), 0f)
    }
}
