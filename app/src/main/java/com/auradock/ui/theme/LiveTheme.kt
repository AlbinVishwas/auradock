package com.auradock.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Live activities (docs/specs/STANDBY_BUILDS.md, Build 4): the full-screen timer, focus session and Now playing, and the pill that stands for
 * a running one. Every colour, size, duration and style they use is here; the code in `dock/live/` writes none of its own.
 */
object AuraDockLive {
    // ── Colour ────────────────────────────────────────────────────────────────────────────────────────────────────────
    /** The timer's fill: yellow, the default accent of the timer face. */
    val TimerFill = Color(0xFFFFD60A)

    /** The focus session's fill: a calm green, the session colour (the quiet greys of the ring are too dull for a full-height bar). */
    val FocusFill = Color(0xFF2FD39A)

    /** The dot of a playing track's pill. */
    val MusicDot = AuraDockColors.Coral

    /** Behind the fill and the right side of the timer: pure black. */
    val Stage = AuraDockColors.Background

    /** Pause/play and cancel: a 20% black circle on the fill, with a near-white icon. */
    val ButtonCircle = Color.Black.copy(alpha = 0.2f)
    val ButtonIcon = AuraDockColors.DockTextPrimaryDay

    /** The pill: a raised dark surface (so it shows on black) with a secondary-tone label. */
    val PillSurface = AuraDockColors.SurfaceRaised
    val PillLabel = AuraDockColors.DockTextSecondaryDay

    /** The small "Timer" / "Focus" label on the right of the bar, and the time under it. */
    val Label = AuraDockColors.DockTextSecondaryDay
    val Time = AuraDockColors.DockTextPrimaryDay

    /** Now playing: the title, the artist, the controls. */
    val NowTitle = AuraDockColors.DockTextPrimaryDay
    val NowArtist = AuraDockColors.DockTextSecondaryDay
    val NowControl = AuraDockColors.DockTextPrimaryDay

    /** Now playing: behind the art when the track has none, and the 40% darkening over the blurred art. */
    val ArtFallback = AuraDockColors.SplitArt
    val ArtScrim = Color.Black.copy(alpha = 0.4f)

    // ── Size ──────────────────────────────────────────────────────────────────────────────────────────────────────────
    /** The pill: 28dp tall, fully round, [PillTop] under the top edge of the dock. */
    val PillHeight: Dp = 28.dp
    val PillTop: Dp = 10.dp
    val PillDot: Dp = 8.dp
    val PillPadding: Dp = 12.dp
    val PillGap: Dp = 6.dp

    /** The one-line "May ring a little late" note under edit mode's timer presets (a Caption line). */
    val TimerNoteHeight: Dp = 18.dp

    /** The pill's width before it has been laid out (the opening starts from here). */
    val PillDefaultWidth: Dp = 88.dp

    /** The bar region: the fill covers this share of the width when full. */
    const val BarShare = 0.5f

    /** The round buttons inside the fill, and the gap between them. */
    val ButtonSize: Dp = 44.dp
    val ButtonIconSize: Dp = 22.dp
    val ButtonGap: Dp = 14.dp
    val BarInset: Dp = 28.dp

    /** The right side: padding, and the gap between the label and the time. */
    val RightInset: Dp = 28.dp
    val LabelGap: Dp = 4.dp

    /** Now playing: the art is this share of the height, a rounded square. */
    const val ArtHeightShare = 0.7f
    val ArtRadius: Dp = 28.dp
    val ArtGap: Dp = 36.dp
    val NowInset: Dp = 40.dp
    val NowBlur: Dp = 60.dp
    val TransportSide: Dp = 64.dp
    val TransportCentre: Dp = 88.dp
    val TransportIconSide: Dp = 40.dp
    val TransportIconCentre: Dp = 56.dp
    val TransportGap: Dp = 16.dp
    val NowGap: Dp = 6.dp
    val NowControlsTop: Dp = 28.dp

    // ── Motion ────────────────────────────────────────────────────────────────────────────────────────────────────────
    /** The last seconds: the bar pulses opacity 1 → [PulseMin] → 1 once a second. */
    const val PulseWindowMs = 10_000L
    const val PulsePeriodMs = 1_000L
    const val PulseMin = 0.85f

    /** Finishing: the bar flashes [FlashCount] times, [FlashPeriodMs] each, then the alarm starts. */
    const val FlashCount = 3
    const val FlashPeriodMs = 600L
    const val FlashTotalMs = FlashCount * FlashPeriodMs

    /** The alarm rings this long at most if nobody stops it. */
    const val AlarmMaxMs = 60_000L

    /** The focus bar covers one hour of the session, then starts over. */
    const val FocusCycleMs = 60 * 60_000L

    /** Now playing: the art changes with a crossfade of 300 ms, and the background colour follows it over 600 ms. */
    const val ArtCrossfade = 300
    const val BackgroundFollow = 600

    /** Music that is already playing when the dock appears is not "starting": a start counts only after the dock has been up this long. */
    const val AutoOpenArm = 1_500L

    /** Opening from the pill: the content of the grown container fades in from this point of the way. */
    const val ContentFadeFrom = 0.35f

    /** Swiping down: the container follows the finger over this share of the screen height, and closes if released past [CloseShare] of it. */
    const val DragRange = 0.5f
    const val CloseShare = 0.35f

    // ── Type ──────────────────────────────────────────────────────────────────────────────────────────────────────────
    /** The remaining time: Fredoka Bold, huge (it shrinks to fit when it has hours). */
    val TimeStyle = TextStyle(fontFamily = FredokaFamily, fontWeight = FontWeight.Bold, fontSize = 132.sp, lineHeight = 132.sp, fontFeatureSettings = "tnum")
    val TimeMin = 48.sp
    val TimeMax = 132.sp

    /** The small label ("TIMER"): small caps with wide tracking. */
    val LabelStyle = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 3.sp)

    /** The pill's tiny label. */
    val PillStyle = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 1.2.sp, fontFeatureSettings = "tnum")

    /** Now playing: the title in Host Grotesk Bold, the artist one step quieter. */
    val NowTitleStyle = TextStyle(fontFamily = DisplayGrotesk, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 38.sp)
    val NowArtistStyle = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 26.sp)
}
