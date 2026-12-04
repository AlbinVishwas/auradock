package com.auradock.dock

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MinuteRollTest {
    @Test fun `13-59 to 14-00 rolls the second hour digit and both minute digits`() {
        assertEquals(setOf(1, 3, 4), changedSlots("13:59", "14:00"))
    }

    @Test fun `14-02 to 14-03 rolls only the last digit`() {
        assertEquals(setOf(4), changedSlots("14:02", "14:03"))
    }

    @Test fun `the same time rolls nothing`() {
        assertEquals(emptySet<Int>(), changedSlots("14:03", "14:03"))
    }

    @Test fun `a length change rolls every digit slot of the new time`() {
        assertEquals(setOf(0, 1, 3, 4), changedSlots("9:59", "10:00"))
        assertEquals(setOf(0, 2, 3), changedSlots("12:59", "1:00"))
    }

    @Test fun `a length change rolls every digit of the old time away`() {
        assertEquals(setOf(0, 2, 3), leavingSlots("9:59", "10:00"))
        assertEquals(setOf(4), leavingSlots("14:02", "14:03"))
    }

    @Test fun `the colon never rolls`() {
        val pairs = listOf("13:59" to "14:00", "9:59" to "10:00", "12:59" to "1:00", "23:59" to "00:00", "1:09" to "1:10", "07:05" to "7:05")
        pairs.forEach { (old, new) ->
            assertFalse("$old → $new", new.indexOf(':') in changedSlots(old, new))
            assertFalse("$old → $new", old.indexOf(':') in leavingSlots(old, new))
        }
    }

    @Test fun `minutes alone, as the clock widget rolls them`() {
        assertEquals(setOf(0, 1), changedSlots("59", "00"))
        assertEquals(setOf(1), changedSlots("02", "03"))
    }

    @Test fun `digit indices skip the colon`() {
        assertArrayEquals(intArrayOf(0, 1, -1, 2, 3), digitIndices("13:59"))
        assertArrayEquals(intArrayOf(0, -1, 1, 2), digitIndices("9:59"))
    }
}
