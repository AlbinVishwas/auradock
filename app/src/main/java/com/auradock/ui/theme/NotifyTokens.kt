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
    val Decline = Color(0xFFFF5A4E)
    val Answer = Color(0xFF30D158)
    val CallGlyph = AuraDockPalette.White

    /** The in-call glass buttons (0.5.0): their size, a glass circle that fills white with a dark glyph while on; End call is the red [Decline]. */
    val InCallButton: Dp = 64.dp
    val InCallButtonOn = AuraDockColors.DockTextPrimaryDay
    val InCallGlyph = AuraDockColors.DockTextPrimaryDay
    val InCallGlyphOn = AuraDockColors.Background

    /** The call screen is pure black; the name is primary text and "Mobile" or the number secondary. */
    val CallGround = AuraDockColors.Background
    val CallName = AuraDockColors.DockTextPrimaryDay
    val CallSubtitle = AuraDockColors.DockTextSecondaryDay

    /** A caller with no photo: the initial on a deep blue circle. */
    val CallInitialCircle = Color(0xFF16337A)

    /** The breathing ring around the caller's photo. */
    val CallRing = AuraDockColors.DockTextPrimaryDay.copy(alpha = 0.35f)

    /** The minimised call: a raised pill with a green dot and the caller's name. */
    val CallPillSurface = AuraDockColors.SurfaceRaised
    val CallPillText = AuraDockColors.DockTextPrimaryDay

    /** The notification capsule (0.4.9): no pill. A small glow in the app's blue burns up from the bottom edge, with the sender and message on it. */
    val CapsuleBurn = AuraDockUi.Accent
    const val CapsuleBurnAlpha = 0.34f
    val CapsuleName = AuraDockColors.DockTextPrimaryDay
    val CapsuleText = AuraDockColors.DockTextSecondaryDay
    val CapsuleTime = AuraDockColors.DockTextTertiaryDay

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
    const val MaxChips = 3
    val ChipOverflowPadding: Dp = 5.dp

    /** The capsule: its app icon, hairline, padding, the gap between its parts, its widest and how far it rises as it comes in. */
    val CapsuleIcon: Dp = 26.dp

    /** How tall the glow is: a small one, under a single line. */
    val CapsuleBurnHeight: Dp = 88.dp
    val CapsuleGap: Dp = 10.dp
    val CapsuleMaxWidth: Dp = 560.dp
    val CapsuleRise: Dp = 16.dp

    /** The call: the photo is this share of the screen height (a circle on the left); the screen's side padding and the gap between photo and text. */
    const val CallPhotoShare = 0.38f
    /** The top share of the call screen kept clear, so the phone app's own call banner (which other apps cannot hide) never covers the name. */
    const val CallTopClearShare = 0.28f
    val CallInset: Dp = 56.dp
    val CallGap: Dp = 48.dp
    val CallRingWidth: Dp = 3.dp
    val CallRingGap: Dp = 8.dp
    val CallTextGap: Dp = 6.dp
    val CallButtonsTop: Dp = 20.dp
    val CallButtonsBottom: Dp = 24.dp
    val CallButton: Dp = 72.dp
    val CallButtonGlyph: Dp = 32.dp
    val CallButtonGap: Dp = 28.dp

    /** Call buttons (0.5.0): how strongly Answer green and Decline red tint the glass, the label under each, and the touch room round the permission note's words. */
    const val CallTintAlpha = 0.45f
    val CallLabel = AuraDockColors.DockTextSecondaryDay
    val CallLabelGap: Dp = 8.dp
    val CallNoteTap: Dp = 10.dp

    /** The battery level in the corner of an idle dock on battery (0.5.0): clear of the rounded corner and of the burn-in drift. */
    val IdleBatteryInset: Dp = 28.dp
    val CallNoteBottom: Dp = 132.dp
    const val CallDeclineGlyphDegrees = 135f
    const val CallPressScale = 0.96f
    const val CallPressMs = 130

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

    /** The capsule slides up and fades in (and out) over 300 ms on the dock's ease-in-out, no bounce. */
    const val CapsuleMs = 300

    /** The call screen comes in over 300 ms: the gradient fades in and the photo scales from [CallPhotoFrom] to 1. */
    const val CallInMs = 300
    const val CallPhotoFrom = 0.9f

    /** Ringing: the ring around the photo breathes 1 → [RingScale] → 1 once every [RingCycleMs]. */
    const val RingCycleMs = 1_200
    const val RingScale = 1.06f

    /** A swipe up past this share of the screen height minimises the call to its pill; less springs back. */
    const val MinimiseShare = 0.2f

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

    /** The capsule, in the Bold clock's own face (Nunito): the sender ExtraBold 17, the message and the time SemiBold 15. */
    val CapsuleNameStyle = TextStyle(fontFamily = NunitoFamily, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, lineHeight = 22.sp)
    val CapsuleTextStyle = TextStyle(fontFamily = NunitoFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp)

    /** The minimised call pill's label. */
    val IdleBatteryStyle = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 20.sp)
    val CallNoteStyle = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 18.sp)
    val CallLabelStyle = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
    val CallPillStyle = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 16.sp)
}
