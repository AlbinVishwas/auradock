package com.auradock.focus

import org.junit.Assert.assertEquals
import org.junit.Test

class WhenIDockMergeTest {
    @Test fun `switch on becomes always focus, off becomes ask`() {
        assertEquals(WhenIDock.ALWAYS_FOCUS, mergeWhenIDock(null, true, existingInstall = true))
        assertEquals(WhenIDock.ASK, mergeWhenIDock(null, false, existingInstall = true))
        assertEquals(WhenIDock.ALWAYS_FOCUS, mergeWhenIDock(WhenIDock.ASK, true, existingInstall = true))
    }

    @Test fun `an untouched switch was on, but a new install asks`() {
        assertEquals(WhenIDock.ALWAYS_FOCUS, mergeWhenIDock(null, null, existingInstall = true))
        assertEquals(WhenIDock.ASK, mergeWhenIDock(null, null, existingInstall = false))
    }

    @Test fun `a choice already made is kept`() {
        assertEquals(WhenIDock.JUST_DOCK, mergeWhenIDock(WhenIDock.JUST_DOCK, true, existingInstall = true))
        assertEquals(WhenIDock.ALWAYS_FOCUS, mergeWhenIDock(WhenIDock.ALWAYS_FOCUS, false, existingInstall = true))
    }
}
