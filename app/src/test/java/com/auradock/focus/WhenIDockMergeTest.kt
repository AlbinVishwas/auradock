package com.auradock.focus

import org.junit.Assert.assertEquals
import org.junit.Test

class WhenIDockMergeTest {
    @Test fun `only a switch actively turned on becomes always focus`() {
        assertEquals(WhenIDock.ALWAYS_FOCUS, mergeWhenIDock(null, true))
        assertEquals(WhenIDock.ALWAYS_FOCUS, mergeWhenIDock(WhenIDock.ASK, true))
        assertEquals(WhenIDock.ASK, mergeWhenIDock(null, false))
        assertEquals(WhenIDock.ASK, mergeWhenIDock(null, null))
    }

    @Test fun `a choice already made is kept`() {
        assertEquals(WhenIDock.JUST_DOCK, mergeWhenIDock(WhenIDock.JUST_DOCK, true))
        assertEquals(WhenIDock.ALWAYS_FOCUS, mergeWhenIDock(WhenIDock.ALWAYS_FOCUS, false))
    }
}
