package com.auradock.motion

import com.auradock.ui.theme.AuraDockMotion
import org.junit.Assert.assertEquals
import org.junit.Test

class SwipeCommitTest {
    private val share = AuraDockMotion.CommitShare
    private val flick = AuraDockMotion.FlickVelocityDp

    @Test fun `a slow drag past the threshold commits, short of it goes back`() {
        assertEquals(1, swipeCommit(offset = share + 0.01f, velocityDp = 0f))
        assertEquals(-1, swipeCommit(offset = -(share + 0.01f), velocityDp = 0f))
        assertEquals(0, swipeCommit(offset = share - 0.01f, velocityDp = flick - 1f))
        assertEquals(1, swipeCommit(offset = share, velocityDp = 0f)) // exactly at the threshold counts
    }

    @Test fun `a fast flick switches even below the distance threshold`() {
        assertEquals(1, swipeCommit(offset = 0.05f, velocityDp = flick))
        assertEquals(-1, swipeCommit(offset = -0.05f, velocityDp = -flick * 2))
        assertEquals(1, swipeCommit(offset = 0f, velocityDp = flick + 1f))
    }

    @Test fun `a flick back against a long drag goes back the way it was flicked`() {
        assertEquals(-1, swipeCommit(offset = 0.6f, velocityDp = -flick))
    }

    @Test fun `nothing moves past the ends`() {
        assertEquals(0, swipeCommit(offset = 0.9f, velocityDp = flick, canNext = false))
        assertEquals(0, swipeCommit(offset = -0.9f, velocityDp = -flick, canPrev = false))
        assertEquals(1, swipeCommit(offset = 0.9f, velocityDp = 0f, canPrev = false))
    }
}
