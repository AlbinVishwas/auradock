package com.auradock.ui.aura

import com.auradock.focus.focusMinutesLeft
import com.auradock.focus.focusOnLine
import com.auradock.ui.screens.dashboard.focusRowText
import com.auradock.ui.theme.AuraDockMotion as M
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuraSequenceTest {
    private val swirlStart = (M.AuraDim + M.AuraRise).toLong()

    private fun full(t: Long, outcome: AuraOutcome? = null, cap: Long? = null) = AuraTimeline.frame(AuraKind.FULL, t, outcome, cap)

    // ── the full sequence ──

    @Test fun `it dims, rises, then swirls while the wait goes on`() {
        assertEquals(AuraPhase.DIM, full(0).phase)
        assertEquals(AuraPhase.RISE, full(M.AuraDim.toLong()).phase)
        assertEquals(AuraPhase.SWIRL, full(swirlStart).phase)
        assertEquals(AuraPhase.SWIRL, full(60_000).phase) // no outcome, no cap: it keeps swirling
    }

    @Test fun `a quick success still swirls for the minimum, then blooms, collapses, holds the result and leaves`() {
        val ok = AuraOutcome(atMs = 100, success = true)
        val swirlEnd = swirlStart + M.AuraSwirlMin
        assertEquals(AuraPhase.SWIRL, full(swirlEnd - 1, ok).phase)
        assertEquals(AuraPhase.BLOOM, full(swirlEnd, ok).phase)
        assertEquals(AuraPhase.COLLAPSE, full(swirlEnd + M.AuraBloom, ok).phase)
        assertEquals(AuraPhase.RESULT, full(swirlEnd + M.AuraBloom + M.AuraCollapse, ok).phase)
        assertEquals(AuraPhase.EXIT, full(swirlEnd + M.AuraBloom + M.AuraCollapse + M.AuraResultHold, ok).phase)
        assertEquals(AuraPhase.DONE, full(swirlEnd + M.AuraBloom + M.AuraCollapse + M.AuraResultHold + M.AuraExit, ok).phase)
    }

    @Test fun `a long wait swirls until its outcome`() {
        val ok = AuraOutcome(atMs = 5_000, success = true)
        assertEquals(AuraPhase.SWIRL, full(4_999, ok).phase)
        assertEquals(AuraPhase.BLOOM, full(5_000, ok).phase)
    }

    @Test fun `a failure never blooms, the swirl fades out and it is done`() {
        val bad = AuraOutcome(atMs = 3_000, success = false)
        assertEquals(AuraPhase.EXIT, full(3_000, bad).phase)
        assertFalse(full(3_000, bad).success!!)
        assertEquals(AuraPhase.DONE, full(3_000L + M.AuraExit, bad).phase)
        for (t in 0L..4_000L step 50L) assertTrue(full(t, bad).phase != AuraPhase.BLOOM)
    }

    @Test fun `starting Focus, past the cap with no answer it fades out as a failure`() {
        val cap = M.AuraSwirlMaxFocus.toLong()
        assertEquals(AuraPhase.SWIRL, full(swirlStart + cap - 1, null, cap).phase)
        val f = full(swirlStart + cap, null, cap)
        assertEquals(AuraPhase.EXIT, f.phase)
        assertEquals(false, f.success)
        // an answer that arrives after the cap does not bring the bloom back
        assertEquals(AuraPhase.EXIT, full(swirlStart + cap + 10, AuraOutcome(swirlStart + cap + 5, true), cap).phase)
    }

    @Test fun `the backdrop dims to the clip's 30 percent, goes black on collapse, and clears at the end`() {
        assertEquals(0f, backdropDim(AuraFrame(AuraPhase.DIM, 0f)), 0.001f)
        assertEquals(M.AuraDimTo, backdropDim(AuraFrame(AuraPhase.SWIRL, 0.5f)), 0.001f)
        assertEquals(1f, backdropDim(AuraFrame(AuraPhase.RESULT, 0.5f)), 0.001f)
        assertEquals(0f, backdropDim(AuraFrame(AuraPhase.DONE, 1f)), 0.001f)
    }

    // ── the dock entry ──

    @Test fun `the dock entry is about one and a half seconds, rise swirl bloom fade`() {
        assertEquals(1_500L, AuraTimeline.entryLengthMs)
        assertEquals(AuraPhase.RISE, AuraTimeline.frame(AuraKind.DOCK_ENTRY, 0, null).phase)
        assertEquals(AuraPhase.SWIRL, AuraTimeline.frame(AuraKind.DOCK_ENTRY, 300, null).phase)
        assertEquals(AuraPhase.BLOOM, AuraTimeline.frame(AuraKind.DOCK_ENTRY, 700, null).phase)
        assertEquals(AuraPhase.EXIT, AuraTimeline.frame(AuraKind.DOCK_ENTRY, 1_050, null).phase)
        assertEquals(1_050L, AuraTimeline.entryFadeStartMs)
        assertEquals(AuraPhase.DONE, AuraTimeline.frame(AuraKind.DOCK_ENTRY, 1_500, null).phase)
    }

    @Test fun `the glow is gone by the end of the dock entry, so the clock is fully readable`() {
        val end = AuraTimeline.frame(AuraKind.DOCK_ENTRY, AuraTimeline.entryLengthMs - 1, null)
        assertTrue(glowLevel(AuraKind.DOCK_ENTRY, end).alpha < 0.01f)
    }

    @Test fun `the five-minute rule`() {
        val now = 10_000_000L
        assertTrue(AuraGate.dockEntryPlays(null, now)) // never left in this run
        assertFalse(AuraGate.dockEntryPlays(now - 60_000, now)) // back within a minute
        assertFalse(AuraGate.dockEntryPlays(now - M.AuraDockRepeatGapMs + 1, now))
        assertTrue(AuraGate.dockEntryPlays(now - M.AuraDockRepeatGapMs, now)) // five minutes on
        assertTrue(AuraGate.dockEntryPlays(now + 60_000, now)) // the clock went back: play rather than never
    }

    @Test fun `a dock up for under three seconds does not count as left`() {
        AuraDockEntry.entered(1_000)
        AuraDockEntry.left(1_500) // the first, transient composition going away
        assertNull(AuraDockEntry.lastLeftAtMs)
        AuraDockEntry.entered(1_600)
        AuraDockEntry.left(1_600 + AuraDockEntry.MIN_STAY_MS)
        assertEquals(1_600 + AuraDockEntry.MIN_STAY_MS, AuraDockEntry.lastLeftAtMs)
    }

    // ── where it may not show ──

    @Test fun `never in red night mode, never with animations removed`() {
        assertTrue(AuraGate.allowed(reducedMotion = false, nightRed = false))
        assertFalse(AuraGate.allowed(reducedMotion = false, nightRed = true))
        assertFalse(AuraGate.allowed(reducedMotion = true, nightRed = false))
        assertFalse(AuraGate.allowed(reducedMotion = true, nightRed = true))
    }

    @Test fun `the dock entry waits a moment for the light and never plays in a dark room`() {
        assertEquals(300L, AuraGate.LIGHT_WAIT_MS)
        assertTrue(com.auradock.dock.night.NightStateMachine.ON_BELOW_LUX > 0f) // the room is dark below this, as red night mode reads it
    }

    // ── the 600 ms threshold ──

    @Test fun `the threshold`() {
        assertFalse(AuraGate.waitShows(599))
        assertTrue(AuraGate.waitShows(600))
    }

    @Test fun `a wait under 600 ms shows nothing`() = runTest {
        val waits = AuraWaits()
        var seen = false
        waits.run(this, "Bringing in your photos", { n: Int -> "$n photos added" }, block = { delay(400); 3 })
        backgroundScope.launchWatch(waits) { seen = true }
        advanceTimeBy(1_000); runCurrent()
        assertFalse(seen)
        assertNull(waits.current.value)
    }

    @Test fun `a wait over 600 ms shows, then reports its result`() = runTest {
        val waits = AuraWaits()
        waits.run(this, "Bringing in your photos", { n: Int -> if (n > 0) "$n photos added" else null }, block = { delay(2_000); 4 })
        advanceTimeBy(599); runCurrent()
        assertNull(waits.current.value)
        advanceTimeBy(2); runCurrent()
        assertEquals("Bringing in your photos", waits.current.value?.status)
        assertNull(waits.current.value?.success)
        advanceTimeBy(2_000); runCurrent()
        assertEquals(true, waits.current.value?.success)
        assertEquals("4 photos added", waits.current.value?.result)
        waits.clear(waits.current.value!!.id)
        assertNull(waits.current.value)
    }

    @Test fun `a long wait that fails reports no result, so no bloom`() = runTest {
        val waits = AuraWaits()
        waits.run(this, "Bringing in your photos", { n: Int -> if (n > 0) "$n photos added" else null }, block = { delay(1_000); 0 })
        advanceTimeBy(1_100); runCurrent()
        assertEquals(false, waits.current.value?.success)
    }

    @Test fun `starting Focus shows at once, with the cap`() = runTest {
        val waits = AuraWaits()
        waits.runNow(this, "Turning on Focus", M.AuraSwirlMaxFocus.toLong(), { on: Boolean -> if (on) focusOnLine(50) else null }, block = { true })
        assertEquals("Turning on Focus", waits.current.value?.status)
        assertEquals(M.AuraSwirlMaxFocus.toLong(), waits.current.value?.swirlMaxMs)
        runCurrent()
        assertEquals("Focus on · 50 min", waits.current.value?.result)
    }

    // ── focus session words ──

    @Test fun `focus words`() {
        assertEquals("Focus on · 50 min", focusOnLine(50))
        assertEquals(31, focusMinutesLeft(endsAtMs = 31 * 60_000L + 1, nowMs = 0))
        assertEquals(50, focusMinutesLeft(endsAtMs = 50 * 60_000L, nowMs = -59_000)) // a fresh 50 min session, read off a minute clock that is up to a minute behind
        assertEquals(1, focusMinutesLeft(endsAtMs = 30_000, nowMs = 0))
        assertEquals("Start focus", focusRowText(null, 0))
        assertEquals("Start focus", focusRowText(1_000, 2_000))
        assertEquals("Focus on · 25 min left", focusRowText(25 * 60_000L, 0))
    }

    private fun kotlinx.coroutines.CoroutineScope.launchWatch(waits: AuraWaits, onShow: () -> Unit) =
        this.launch { waits.current.collect { if (it != null) onShow() } }
}
