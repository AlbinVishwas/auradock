package com.auradock.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Build 6 (docs/specs/STANDBY_BUILDS.md, "Notifications and calls"): the arrival pop-up, its details view, the redesigned strip and the incoming
 * call screen. Every colour, size, duration and style they use is here; the code in `dock/notify/` and the strip write none of their own.
 */
object AuraDockNotify {
    // ── Colour ────────────────────────────────────────────────────────────────────────────────────────────────────────
    /** Everything behind an arrival dims to 30%: a black scrim at 70%. */
    val Scrim = Color.Black.copy(alpha = 0.7f)

    /** The sender's name, the app name under it, and the message text in the details view. */
    val Name = AuraDockColors.DockTextPrimaryDay
    val App = AuraDockColors.DockTextSecondaryDay
    val Body = AuraDockColors.DockTextPrimaryDay

    /** The initial drawn on the accent circle when the sender has no photo. */
    val Initial = AuraDockColors.DockTextPrimaryDay

    /** The details view's ground: the dock's pure black. */
    val DetailsGround = AuraDockColors.Background

    /** The thin ring around the app badge and around each strip chip, so overlapping circles read apart on black. */
    val Ring = AuraDockColors.Background

    /** A strip chip or badge with no app icon: a raised dark circle with the app's initial. */
    val ChipFallback = AuraDockColors.SurfaceRaised
    val ChipInitial = AuraDockColors.DockTextSecondaryDay

    /** The call buttons: Decline red and Answer green (the spec's StandBy colours), with a white phone glyph. */
    val Decline = Color(0xFFFF453A)
    val Answer = Color(0xFF30D158)
    val CallGlyph = AuraDockPalette.White

    /** The call screen's text on its gradient. */
    val CallName = AuraDockColors.DockTextPrimaryDay
    val CallSubtitle = AuraDockColors.DockTextSecondaryDay

    /** A darkening over the gradient so the near-white name always reads, whatever the photo's colours. */
    val CallScrim = Color.Black.copy(alpha = 0.3f)

    /** The warm tone mixed into the photo's colours (and the accent) to make the gradient warm. */
    val Warm = Color(0xFFFF8A3D)

    /** The breathing ring around the caller's photo. */
    val CallRing = AuraDockColors.DockTextPrimaryDay.copy(alpha = 0.35f)

    /** The minimised call: a raised pill with a green dot and the caller's name. */
    val CallPillSurface = AuraDockColors.SurfaceRaised
    val CallPillText = AuraDockColors.DockTextPrimaryDay

    // ── Size ──────────────────────────────────────────────────────────────────────────────────────────────────────────
    /** The arrival: a 96dp avatar circle with a 28dp app badge at its bottom right. */
    val Avatar: Dp = 96.dp
    val Badge: Dp = 28.dp
    val BadgeRing: Dp = 2.dp

    /** The gaps under the avatar: to the name, and from the name to the app. */
    val NameTop: Dp = 16.dp
    val AppTop: Dp = 4.dp

    /** The name rises this far as it comes in. */
    val NameRise: Dp = 8.dp

    /** The details view: padding at the sides, the gap before the message, and before the Open pill. */
    val DetailsInset: Dp = 48.dp
    val DetailsTextTop: Dp = 24.dp
    val DetailsPillTop: Dp = 28.dp
    const val DetailsMaxLines = 5

    /** Landscape details: the gap between who (left) and what they said (right). */
    val DetailsGap: Dp = 48.dp

    /** The details view's content fades in from this point of its growth. */
    const val DetailsFadeFrom = 0.35f

    /** The strip: app-icon chips, how much each overlaps the one before it, and the gap before the text. */
    val Chip: Dp = 20.dp
    val ChipOverlap: Dp = 6.dp
    val ChipRing: Dp = 1.5.dp
    val ChipTextGap: Dp = 8.dp
    const val MaxChips = 4

    /** On the dimmed Minimal face the chips sit back as far as its grey text does. */
    const val DimChipAlpha = 0.4f

    /** The call: the photo is this share of the screen height; the screen's side padding and the gap between photo and text. */
    const val CallPhotoShare = 0.4f
    /** The top share of the call screen kept clear, so the phone app's own call banner (which other apps cannot hide) never covers the name. */
    const val CallTopClearShare = 0.42f
    val CallInset: Dp = 56.dp
    val CallGap: Dp = 48.dp
    val CallRingWidth: Dp = 3.dp
    val CallRingGap: Dp = 8.dp
    val CallTextGap: Dp = 6.dp
    val CallButtonsTop: Dp = 28.dp
    val CallButton: Dp = 72.dp
    val CallButtonGlyph: Dp = 32.dp
    val CallButtonGap: Dp = 28.dp

    /** The minimised call pill: under the live activity pills, so the two never overlap. */
    val CallPillTop: Dp = 44.dp
    val CallPillHeight: Dp = 32.dp
    val CallPillPadding: Dp = 14.dp
    val CallPillDot: Dp = 8.dp
    val CallPillGap: Dp = 8.dp
    val CallPillMaxText: Dp = 200.dp

    // ── Motion ────────────────────────────────────────────────────────────────────────────────────────────────────────
    /** The avatar pops from this scale (and from opacity 0) on `pageSpring`. */
    const val AvatarScaleFrom = 0.6f

    /** The name starts rising this long after the avatar. */
    const val NameDelayMs = 60L

    /** The arrival shows this long, then collapses into the strip. A newer arrival restarts it. */
    const val ShownMs = 4_000L

    /** The collapse into the strip: a container transform over `EditExit` × 2, down to this scale at the strip's place. */
    const val CollapseMs = AuraDockMotion.EditExit * 2
    const val CollapseScale = 0.15f

    /** A newer arrival crossfades over the one showing. */
    const val SwapMs = AuraDockMotion.PickerIn

    /** The details view closes by itself after this long. */
    const val DetailsShownMs = 10_000L

    /** The call screen comes in over 300 ms: the gradient fades in and the photo scales from [CallPhotoFrom] to 1. */
    const val CallInMs = 300
    const val CallPhotoFrom = 0.9f

    /** Ringing: the ring around the photo breathes 1 → [RingScale] → 1 once every [RingCycleMs]. */
    const val RingCycleMs = 1_200
    const val RingScale = 1.06f

    /** A swipe up past this share of the screen height minimises the call to its pill; less springs back. */
    const val MinimiseShare = 0.2f

    /** The gradient: how much of [Warm] goes into the photo's colours, and how dark its lower end is. */
    const val WarmMix = 0.3f
    const val GradientBottomDarken = 0.55f

    /** Gradient colours follow a late-loading photo over this long. */
    const val GradientFollowMs = 300

    // ── Type ──────────────────────────────────────────────────────────────────────────────────────────────────────────
    /** The sender under the avatar: Host Grotesk Bold; the app name in secondary under it. */
    val NameStyle = TextStyle(fontFamily = DisplayGrotesk, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 32.sp)
    val AppStyle = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 20.sp)

    /** The initial on the avatar circle. */
    val InitialStyle = TextStyle(fontFamily = DisplayGrotesk, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 40.sp)

    /** The details view: the message large. */
    val BodyStyle = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 26.sp, lineHeight = 34.sp)

    /** The initial in a strip chip with no icon. */
    val ChipInitialStyle = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, lineHeight = 10.sp)

    /** The call: the small subtitle, then the caller's name huge in Host Grotesk Bold. */
    val CallSubtitleStyle = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 24.sp)
    val CallNameStyle = TextStyle(fontFamily = DisplayGrotesk, fontWeight = FontWeight.Bold, fontSize = 64.sp, lineHeight = 68.sp)
    val CallInitialStyle = TextStyle(fontFamily = DisplayGrotesk, fontWeight = FontWeight.Bold, fontSize = 96.sp, lineHeight = 96.sp)

    /** The minimised call pill's label. */
    val CallPillStyle = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 16.sp)
}
