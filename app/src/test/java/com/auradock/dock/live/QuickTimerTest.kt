package com.auradock.dock.live

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickTimerTest {
    @Test fun `the chips are 5, 10, 15, 25 and 45`() {
        assertEquals(listOf(5, 10, 15, 25, 45), TimerPresetsMinutes)
        assertEquals(TimerPresetsMinutes, quickTimerChips(null))
    }

    @Test fun `the length used last comes first and is not repeated`() {
        assertEquals(listOf(25, 5, 10, 15, 45), quickTimerChips(25))
        assertEquals(listOf(7, 5, 10, 15, 25, 45), quickTimerChips(7))
    }

    @Test fun `a remembered length that makes no sense is ignored`() {
        assertEquals(TimerPresetsMinutes, quickTimerChips(0))
        assertEquals(TimerPresetsMinutes, quickTimerChips(MAX_TIMER_MINUTES + 1))
    }
}
