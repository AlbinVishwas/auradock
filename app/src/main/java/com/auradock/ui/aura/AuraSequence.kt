package com.auradock.ui.aura

import com.auradock.ui.theme.AuraDockMotion

/**
 * The aura's phases, in the order they can play. The full sequence (a real wait, starting Focus) is
 * DIM → RISE → SWIRL → BLOOM → COLLAPSE → RESULT → EXIT; on a failure it is DIM → RISE → SWIRL → EXIT (no bloom). The dock entry is
 * RISE → SWIRL → BLOOM → EXIT. [DONE] means nothing is drawn any more.
 */
enum class AuraPhase { DIM, RISE, SWIRL, BLOOM, COLLAPSE, RESULT, EXIT, DONE }

/** Which sequence: the full one (with a status line, a result and the dimmed backdrop), or the short dock entry. */
enum class AuraKind { FULL, DOCK_ENTRY }

/** The edge the glow rises from. The dock uses the bottom (the charging port). */
enum class AuraOrigin { BOTTOM, TOP }

/** Where a sequence is: its [phase] and how far through it, 0..1. [success] is known once the wait has ended (null before). */
data class AuraFrame(val phase: AuraPhase, val progress: Float, val success: Boolean? = null)

/** The wait ended [atMs] after the sequence started, well or not. */
data class AuraOutcome(val atMs: Long, val success: Boolean)

/**
 * The aura's timeline as a pure function of time, so it is tested without a clock or a frame. Timings are the Aura* tokens.
 *
 * The swirl lasts at least [AuraDockMotion.AuraSwirlMin] and until the outcome is known. With [swirlMaxMs] (starting Focus), a wait
 * still open after that long ends as a failure: the glow fades out and no bloom plays.
 */
object AuraTimeline {

    fun frame(kind: AuraKind, elapsedMs: Long, outcome: AuraOutcome?, swirlMaxMs: Long? = null): AuraFrame =
        when (kind) {
            AuraKind.DOCK_ENTRY -> entry(elapsedMs)
            AuraKind.FULL -> full(elapsedMs, outcome, swirlMaxMs)
        }

    /** Total length of the dock entry, for tests and for scheduling the dock's fade-in. */
    val entryLengthMs: Long =
        (AuraDockMotion.AuraEntryRise + AuraDockMotion.AuraEntrySwirl + AuraDockMotion.AuraEntryBloom + AuraDockMotion.AuraEntryFade).toLong()

    /** When the dock entry's last phase (the glow fading out as the clock fades in) starts. */
    val entryFadeStartMs: Long = entryLengthMs - AuraDockMotion.AuraEntryFade

    private fun entry(t: Long): AuraFrame {
        val steps = listOf(
            AuraPhase.RISE to AuraDockMotion.AuraEntryRise.toLong(),
            AuraPhase.SWIRL to AuraDockMotion.AuraEntrySwirl.toLong(),
            AuraPhase.BLOOM to AuraDockMotion.AuraEntryBloom.toLong(),
            AuraPhase.EXIT to AuraDockMotion.AuraEntryFade.toLong()
        )
        return walk(steps, t, success = true)
    }

    private fun full(t: Long, outcome: AuraOutcome?, swirlMaxMs: Long?): AuraFrame {
        val dim = AuraDockMotion.AuraDim.toLong()
        val rise = AuraDockMotion.AuraRise.toLong()
        val swirlStart = dim + rise
        val swirlMin = AuraDockMotion.AuraSwirlMin.toLong()
        if (t < swirlStart) return walk(listOf(AuraPhase.DIM to dim, AuraPhase.RISE to rise), t, success = null)

        // When the swirl ends, and how: the outcome (no earlier than the minimum swirl), or the cap running out first.
        val capEnd = swirlMaxMs?.let { swirlStart + it }
        val (swirlEnd, success) = when {
            outcome != null && (capEnd == null || outcome.atMs <= capEnd) -> maxOf(swirlStart + swirlMin, outcome.atMs) to outcome.success
            capEnd != null && (t >= capEnd || outcome != null) -> capEnd to false
            else -> return AuraFrame(AuraPhase.SWIRL, swirlProgress(t - swirlStart), null) // still waiting
        }
        if (t < swirlEnd) return AuraFrame(AuraPhase.SWIRL, swirlProgress(t - swirlStart), null)

        val after = t - swirlEnd
        val tail = if (success) listOf(
            AuraPhase.BLOOM to AuraDockMotion.AuraBloom.toLong(),
            AuraPhase.COLLAPSE to AuraDockMotion.AuraCollapse.toLong(),
            AuraPhase.RESULT to AuraDockMotion.AuraResultHold.toLong(),
            AuraPhase.EXIT to AuraDockMotion.AuraExit.toLong()
        ) else listOf(AuraPhase.EXIT to AuraDockMotion.AuraExit.toLong())
        return walk(tail, after, success)
    }

    /** The swirl has no end of its own; its progress is the share of the minimum swirl that has played (capped at 1). */
    private fun swirlProgress(t: Long): Float = (t.toFloat() / AuraDockMotion.AuraSwirlMin).coerceIn(0f, 1f)

    private fun walk(steps: List<Pair<AuraPhase, Long>>, t: Long, success: Boolean?): AuraFrame {
        var start = 0L
        for ((phase, length) in steps) {
            if (t < start + length) return AuraFrame(phase, ((t - start).toFloat() / length).coerceIn(0f, 1f), success)
            start += length
        }
        return AuraFrame(AuraPhase.DONE, 1f, success)
    }
}

/**
 * When the aura may play at all, and the two timing rules around it. Pure, so the rules are tested on their own.
 */
object AuraGate {
    /** On entering the dock the aura waits up to this long for the first light reading, so it never plays in a dark room. */
    const val LIGHT_WAIT_MS = 300L

    /** Never in red night mode, and never when Android's "Remove animations" is on (the end state shows straight away instead). */
    fun allowed(reducedMotion: Boolean, nightRed: Boolean): Boolean = !reducedMotion && !nightRed

    /** A wait shows the aura only once it has gone on longer than [AuraDockMotion.AuraWaitThreshold]. */
    fun waitShows(elapsedMs: Long): Boolean = elapsedMs >= AuraDockMotion.AuraWaitThreshold

    /** The dock entry plays unless the dock was left less than five minutes ago ([lastLeftAtMs] null: never left in this run). */
    fun dockEntryPlays(lastLeftAtMs: Long?, nowMs: Long): Boolean =
        lastLeftAtMs == null || nowMs - lastLeftAtMs >= AuraDockMotion.AuraDockRepeatGapMs || nowMs < lastLeftAtMs
}

/**
 * When the dock was last left in this process (the screensaver and the app dock share it), for the five-minute rule. A dock that was up for
 * less than [MIN_STAY_MS] does not count as left: the dock is composed twice while it opens (the morph, a rotation), and the first of those
 * must not stop the aura for the second.
 */
object AuraDockEntry {
    const val MIN_STAY_MS = 3_000L

    @Volatile var lastLeftAtMs: Long? = null
        private set
    @Volatile private var enteredAtMs: Long? = null

    fun entered(nowMs: Long) { enteredAtMs = nowMs }

    fun left(nowMs: Long) {
        val entered = enteredAtMs
        if (entered == null || nowMs - entered >= MIN_STAY_MS) lastLeftAtMs = nowMs
    }
}
