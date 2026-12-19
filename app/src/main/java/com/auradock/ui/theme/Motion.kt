package com.auradock.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** How things move. Screens use these and never write a duration or spring themselves (see docs/design/DESIGN.md). */
object AuraDockMotion {
    // Durations, milliseconds.
    const val Press = 110
    const val PressRelease = 180
    const val Fast = 150
    const val ScreenOut = 200
    const val ScreenIn = 260
    const val Check = 120
    const val Standard = 250
    const val Strike = 220

    /** The next-meeting line breathes: one slow fade out and back, in this many ms (opacity only, no movement). */
    const val MeetingPulse = 2400
    const val DockFade = 320
    const val Slow = 400
    const val ColonBlink = 500
    const val IllustrationFrame = 2200
    const val ClockDrift = 5200

    /** Blur to focus: how long new content takes to settle in. */
    const val BlurToFocus = 260

    /** Blur to focus in a list: the delay between one row and the next. */
    const val Stagger = 40

    /** A ticked task waits this long (so the tick is seen) before it eases down to the done rows: 600 ms. */
    const val TaskSink = 600

    /** How long the dock menu stays open with no touch on it: five seconds. */
    const val DockMenuIdle = 5000
    /** The quick timer sheet on the dock closes by itself after this long with no touch. */
    const val DockTimerSheetIdle = 10_000

    /** Build 8: the voice orb stays at most this long after the assistant was opened, if the dock has not resumed by then: 30 s. */
    const val VoiceListeningTimeout = 30_000

    /** Build 8: the voice orb's blob goes round its shape once in this long (slow), and its colours turn once in [VoiceOrbSpin]. */
    const val VoiceOrbMorph = 9000
    const val VoiceOrbSpin = 14000

    /** The first-dock hint: how long after the dock is showing (with nothing else up) it appears. */
    const val DockHintDelay = 1500

    /** The first-dock hint: how long it stays before it fades out. */
    const val DockHintShown = 6000

    /** After End focus: how long the dock's "Focus off for this session" caption stays before it fades out. */
    const val FocusOffNotice = 3000
    /** How long the dock's tap controls (Exit dock, Timer) stay before they fade out. */
    const val DockControlsShown = 4000
    /** The Ben sheet's avatar: one gentle pulse while listening. */
    const val BenPulse = 1600

    /** How long the first-run dock preview shows before it moves on: about five seconds. */
    const val OnboardingPreview = 5000

    /** How long the undock summary card stays: three seconds (a tap closes it sooner). */
    const val UndockCard = 3000

    /** How long the gallery's "Coming soon. Thanks, we've noted your interest." line stays: three seconds. */
    const val InterestMessage = 3000

    /** The Dock now morph (container transform from the pill into the dock). */
    const val DockMorph = 450

    /** The dock scales between this fraction of the screen (the size of its thumbnail) and full size when it opens and closes. */
    const val DockMorphScale = 0.35f

    /** Blur to focus: the blur radius content starts at, in dp. */
    const val BlurToFocusRadiusDp = 12

    /** Blur to focus: how far content rises while it settles, in dp. */
    const val BlurToFocusRiseDp = 4

    /** The scrim behind a sheet fades to this much black. */
    const val ScrimAlpha = 0.6f

    /** The scrim behind a sheet fades in and out over this long (the sheet itself moves on [pageSpring]). */
    const val ScrimFade = 260

    /** An app screen that is replaced recedes to this scale while it fades out (the dock's own morph is separate). */
    const val ScreenRecedeScale = 0.96f

    /** An app screen that arrives rises in from this far below, in dp, while it fades in. */
    const val ScreenRiseDp = 16

    /** A pressed button shrinks to this scale. */
    const val PressScale = 0.97f

    /** Burn-in protection: one full drift cycle takes ten minutes. */
    /** How far the dock drifts each way, in dp: the drifting layer is this much bigger than the screen on every side. */
    const val BurnInRangeDp = 4f
    const val BurnInPeriod = 600_000

    /** Burn-in protection: the vertical drift's cycle is this share of the horizontal one's, so the path never repeats exactly. */
    const val BurnInYShare = 0.75f

    val Easing = FastOutSlowInEasing
    val EasingLinear = LinearEasing
    val EasingEmphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** A quick, even tween. */
    fun <T> tween(durationMillis: Int = Standard, easing: androidx.compose.animation.core.Easing = Easing): TweenSpec<T> =
        androidx.compose.animation.core.tween(durationMillis = durationMillis, easing = easing)

    /** The style guide's spring for sheets, cards and things that slide in (the docking pill): damping 0.9, stiffness 380, about 320 ms. No overshoot. */
    fun <T> softSpring(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.9f, stiffness = 380f)

    /** A calm spring without overshoot: things that settle into place. */
    fun <T> calmSpring(): FiniteAnimationSpec<T> = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)

    // ── StandBy motion (docs/design/MOTION_STUDY.md, "Tokens for Motion.kt") ─────────────────────────────────────────
    // Nothing bounces, 130–330 ms, depth not flat slides, opacity follows position, gestures 1:1 and settled with the release velocity.

    /** §1 The minute roll: the digits that change move up one slot, as one strip, clipped by the dock's edge. No fade or scale. */
    const val MinuteRoll = 320

    /** §1 The roll's curve: the standard ease-in-out, cubic-bezier(0.42, 0, 0.58, 1). */
    val EasingStandBy = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

    /** §2–4 Every page, face and stack settle after a drag: critically damped (no overshoot), started with the release velocity. Tune 300–500 on the A55. */
    const val PageStiffness = 400f
    fun <T> pageSpring(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = PageStiffness)

    /** §2–3 A page in motion is never dimmer than this; it is fully bright only at rest. */
    const val PageDimMin = 0.3f

    /** §2 A clock face in motion is never dimmer than this: the incoming face starts at 40% brightness (STANDBY_BUILDS Build 1). */
    const val FaceDimMin = 0.4f

    /** §3 The incoming page starts this share of the width away from its place and slides in underneath the outgoing one. */
    const val PageEnterOffset = 0.15f

    /** §3 The page that leaves shrinks to this scale. */
    const val PageScaleAway = 0.8f

    /** §2–3 The corners a moving page or face card rounds to. */
    val PageCornerMax: Dp = 24.dp

    /** §2 The dark gap between two faces in a vertical swipe, as a share of the screen height (the stack's §4 pitch). */
    const val FaceGap = 0.06f

    /** Commit rule for every swipe: a release past this share of the page switches; so does a flick faster than [FlickVelocityDp] dp/s. */
    const val CommitShare = 0.3f
    const val FlickVelocityDp = 600f

    /** §5 Edit mode: the face scales to this, into a centred rounded card. */
    const val EditScale = 0.72f

    /** §5 Entering edit mode (after the hold): ~8 frames. [editSpring] is tuned to settle in about this long. */
    const val EditEnter = 270

    /**
     * §5 Entering edit mode is a critically damped spring (no overshoot). A critically damped spring is within 1% of rest after
     * ωt ≈ 6.6, with ω = √stiffness: stiffness 600 gives ω ≈ 24.5, so about 270 ms ([EditEnter]).
     */
    const val EditStiffness = 600f
    fun <T> editSpring(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = EditStiffness)

    /** §5 Edit mode's labels (the name, the pills, the actions) fade in over the last 30% of the entry's travel. */
    const val EditLabelsFrom = 0.7f

    /** §5 Leaving edit mode: the reverse, faster. */
    const val EditExit = 130

    /** §6 The colour dots slide up with a fade. */
    const val PickerIn = 130

    /** §6 How far the colour dots rise while they fade in. */
    val PickerRise: Dp = 16.dp

    /** §6 The ring on the picked colour dot scales from this to 1 over [PickerIn]. */
    const val RingFrom = 0.8f

    /** §4 Page dots show while touching and fade out this long after the finger lifts (STANDBY_BUILDS shared rules). */
    const val PageDotsHold = 1000

    /** §6 Picking a colour swaps it almost at once. */
    const val ColourSwap = 80

    /** Red night mode: the whole screen fades through the red colour filter, in and out, over two seconds. Slow on purpose, so it never startles. */
    const val NightFade = 2000

    /** Analog (StandBy Build 2): the hour and minute hands step to the new minute over this, on [EasingStandBy]. The second hand sweeps. */
    const val AnalogStep = 200

    /** Solar (StandBy Build 2): on opening, the sky fades in from black over this, on [EasingStandBy]. */
    const val SolarFadeIn = 600

    // ── The aura (0.4.2): the glow that plays on entering the dock, starting Focus, and real waits. See docs/design/STYLE_GUIDE.md "Aura". ──

    /** Full sequence: the content behind blurs and dims to [AuraDimTo] (measured from the reference clip, 0–0.4 s). */
    const val AuraDim = 400
    /** Full sequence: the glow rises from the origin edge (0.4–0.75 s). */
    const val AuraRise = 350
    /** Full sequence: the swirl lasts at least this long, whatever the wait (the clip swirls 0.75–2.5 s). */
    const val AuraSwirlMin = 800
    /** Starting Focus: the swirl waits at most this long for Do Not Disturb; past it the glow fades out as on a failure. */
    const val AuraSwirlMaxFocus = 2000
    /** Full sequence, on success: the glow blooms upward to fill the screen (2.5–2.9 s). */
    const val AuraBloom = 400
    /** Full sequence: the bloom collapses to black, leaving a dot and the result line (2.9–3.3 s). */
    const val AuraCollapse = 400
    /** Full sequence: the dot and the result line stay this long before the whole layer fades away. */
    const val AuraResultHold = 1200
    /** Full sequence: the last fade (after the result, or the glow fading out after a failure). */
    const val AuraExit = 400

    /** Dock entry (about 1.5 s): the glow rises from the bottom edge, where the charging port is. */
    const val AuraEntryRise = 300
    /** Dock entry: the swirl. */
    const val AuraEntrySwirl = 400
    /** Dock entry: the bloom. */
    const val AuraEntryBloom = 350
    /** Dock entry: the glow fades out while the clock fades in; by its end the clock is fully readable. */
    const val AuraEntryFade = 450

    /** A wait shorter than this shows nothing; past it, the aura plays. */
    const val AuraWaitThreshold = 600L
    /** Coming back to the dock within this long of leaving it plays no entry aura (five minutes). */
    const val AuraDockRepeatGapMs = 5 * 60 * 1000L

    /** How dark the content behind gets during the full sequence (the clip dims it to about 30% brightness). */
    const val AuraDimTo = 0.7f
    /** The swirl's own clock: one second of animation per this many ms of time (lower is faster). Slow, like liquid light. */
    const val AuraSwirlTimeScale = 1000f
    /** The small spinner turns once in this long. */
    const val AuraSpinnerTurn = 1100
}
