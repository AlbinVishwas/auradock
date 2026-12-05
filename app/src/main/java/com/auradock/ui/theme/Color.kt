package com.auradock.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Every colour AuraDock uses. Nothing outside this file writes a colour literal (see docs/DESIGN.md).
 *
 * Two layers: the raw palette ([AuraDockPalette]: black, the grey scale, white, coral and its tint), and the meaning each colour
 * is given in the app ([AuraDockColors]). Screens use the meaning, so a redesign can re-point a meaning at another palette entry.
 */
object AuraDockPalette {
    val Black = Color(0xFF000000)

    // The grey scale, darkest to lightest. The number is roughly how far it is from white.
    val Grey950 = Color(0xFF0D0D0D)
    val Grey900 = Color(0xFF141414)
    val Grey850 = Color(0xFF2A2A2A)
    val Grey800 = Color(0xFF3F3F3F)
    val Grey750 = Color(0xFF444444)
    val Grey700 = Color(0xFF5E5E5E)
    val Grey650 = Color(0xFF666666)
    val Grey600 = Color(0xFF6E6E6E)
    val Grey550 = Color(0xFF727272)
    val Grey500 = Color(0xFF8A8A8A)
    val Grey400 = Color(0xFFAAAAAA)
    val Grey200 = Color(0xFFD2D2D2)
    val White = Color(0xFFFFFFFF)

    /** The voice orb's calm multi-colour set (Build 8): blue, violet, pink and teal, soft enough not to glare on black. */
    val OrbBlue = Color(0xFF5AA9FF)
    val OrbViolet = Color(0xFFA78BFA)
    val OrbPink = Color(0xFFFF8FB8)
    val OrbTeal = Color(0xFF4FD1C5)

    // The style guide's scale (docs/design/STYLE_GUIDE.md), darkest to lightest.
    val Card = Color(0xFF161616)
    val Sheet = Color(0xFF1C1C1E)
    val Field = Color(0xFF262626)
    /** StandBy edit mode: the lifted ground behind the face card (#121212, STANDBY_BUILDS Build 1). */
    val Lifted = Color(0xFF121212)
    val QuietPill = Color(0xFF2E2E2E)
    val Inactive = Color(0xFF3A3A3A)
    /** The World dock's lit land dots (a new value from the World frames: #D9D9D9). */
    val WorldDay = Color(0xFFD9D9D9)
    /** The Split dock's card (Now playing, the edit panel and Add widget sheet): #1C1C1E, new in the Split frames. */
    val SplitCard = Color(0xFF1C1C1E)
    /** Behind the Now playing art when the track has none (#0A0A0A, from the frame). */
    val SplitArt = Color(0xFF0A0A0A)
    val Outline = Color(0xFF5C5C5C)
    val Tertiary = Color(0xFF8A8A8A)
    val Secondary = Color(0xFFA3A3A3)

    /** Handoff v1: the tile behind an icon on a row, the hairline between rows, the border of a "Default" badge. */
    val Tile = Color(0xFF222222)
    val Hairline = Color(0xFF242424)
    val BadgeBorder = Color(0xFF3A3A33)
    /** The filled circle of a done task. */
    val DoneCircle = Color(0xFF333333)
    /** The outline of a navigation tile on the dashboard. */
    val TileOutline = Color(0xFF222222)
    /** The grab handle of a sheet, and the dimmed rows of a time wheel. */
    val Handle = Color(0xFF4A4A4A)
    val WheelDim = Color(0xFF6B6B6B)

    /** The app's accent: a pale cream. The one filled action, toggles, selected states, overdue items, badges. */
    val Cream = Color(0xFFFEFFED)

    /** Dock templates only (the Bold clock's two tones, and the brand mark): the aura in the logo. */
    val Coral = Color(0xFFFF5A4E)

    /** The lighter coral of the Bold clock. */
    val CoralLight = Color(0xFFFF8F86)

    /** Red night mode: the one deep red the whole dock is drawn in (#FF2D1A). */
    val NightRed = Color(0xFFFF2D1A)

    /** The aura's warm amber (0.4.2). */
    val AuraAmber = Color(0xFFFFB067)

    /** The app icon's warm peach highlight, sampled from the symbol (0.4.3): the colour of the frosted surfaces' hairline. */
    val IconPeach = Color(0xFFF0D0B0)

    /** The frosted surfaces' warm charcoal fill (0.4.3), a step lighter than the icon's background (#0E0D0C to #1C1A17). */
    val IconFrost = Color(0xFF26211D)

    /** A lighter, softer coral for text and fills that sit on black. */
    val Salmon = Color(0xFFFF9A90)

    // Translucent whites, for lines and glass on black.
    val White5 = Color(0x0AFFFFFF)
    val White8 = Color(0x14FFFFFF)
    val White9 = Color(0x17FFFFFF)
    val White12 = Color(0x1FFFFFFF)
    val White15 = Color(0x26FFFFFF)
    val White20 = Color(0x33FFFFFF)
    val White40 = Color(0x66FFFFFF)

    // Colours with a job of their own, kept from the first designs.
    val Blue = Color(0xFF2979FF)
    val Cyan = Color(0xFF4FC3F7)
    val Amber = Color(0xFFFFB300)
    val Green = Color(0xFF4CAF50)
    val DarkRed = Color(0xFF8E2A2A)
    val DimBlueGrey = Color(0xFF55616A)
    val OldGold = Color(0xFFB8892D)
    val AppBlue = Color(0xFF3A4A5A)
    val NightBlue = Color(0xFF151A20)

    // The Solar face's sky (StandBy Build 2): one soft top-to-bottom pair per time of day.
    val SolarPeach = Color(0xFFFFB48C)
    val SolarLilac = Color(0xFFA48BD6)
    val SolarLime = Color(0xFFA6D64B)
    val SolarCyan = Color(0xFF2EB3CF)
    val SolarCoral = Color(0xFFFF7A5C)
    val SolarViolet = Color(0xFF5B3FA8)
    val SolarDeepBlue = Color(0xFF0C1838)
}

object AuraDockColors {
    // Surfaces
    /** Pure ambient black: the stage everything sits on. */
    val Background = AuraDockPalette.Black
    /** Cards. */
    val Surface = AuraDockPalette.Card
    /** Raised surface: bottom sheets. */
    val SurfaceRaised = AuraDockPalette.Sheet
    /** Chips, text fields and other controls that sit on a card. */
    val Field = AuraDockPalette.Field
    /** The quiet pill: secondary buttons. */
    val QuietPill = AuraDockPalette.QuietPill
    /** Off states: a switched-off toggle track, an empty checkbox, an unavailable control. */
    val Inactive = AuraDockPalette.Inactive
    /** Outlines of empty checkboxes and rings. */
    val Outline = AuraDockPalette.Outline
    /** Text of done items. */
    val Tertiary = AuraDockPalette.Tertiary
    /** The rounded tile behind an icon on a row (permission rows, nav tiles). */
    val IconTile = AuraDockPalette.Tile
    /** The thin line between rows inside a card. */
    val RowDivider = AuraDockPalette.Hairline
    /** The outline of a "Default" badge. */
    val BadgeBorder = AuraDockPalette.BadgeBorder
    /** The current progress dot: white (the handoff), not the accent. */
    val DotCurrent = AuraDockPalette.White
    val DoneCircle = AuraDockPalette.DoneCircle
    /** The band that marks the chosen row of a time wheel. */
    val WheelHighlight = AuraDockPalette.DoneCircle
    val SheetHandle = AuraDockPalette.Handle
    val WheelDim = AuraDockPalette.WheelDim
    val TileOutline = AuraDockPalette.TileOutline
    val GlassCardTop = AuraDockPalette.White9
    val GlassCardBottom = AuraDockPalette.White5
    val GlassBorder = AuraDockPalette.White12
    val Divider = AuraDockPalette.White15

    // Text
    val OnBackground = AuraDockPalette.White
    val OnSurfaceVariant = AuraDockPalette.Secondary
    /** Text that is switched off (an unavailable row). */
    val OnDisabled = AuraDockPalette.Outline

    // The app's accent (cream) and the text that sits on it.
    val Accent = AuraDockPalette.Cream
    val OnAccent = AuraDockPalette.Black

    /** The scrim behind a sheet: black at 60%. */
    val Scrim = AuraDockPalette.Black.copy(alpha = AuraDockMotion.ScrimAlpha)
    val Overdue = Accent

    // Dock templates only. Never in the app's own UI.
    val Coral = AuraDockPalette.Coral
    val CoralLight = AuraDockPalette.CoralLight
    val CoralTint = AuraDockPalette.Salmon

    /** The two big dots of the Bold clock's colon: translucent grey. */
    /** The frosted wash at the top of each Bold digit: white at 2%. */
    /** World dock: land in daylight (new, #D9D9D9); land at night is [Inactive]; the day and night line is [Outline]. */
    val WorldDay = AuraDockPalette.WorldDay
    val SplitCard = AuraDockPalette.SplitCard
    val SplitArt = AuraDockPalette.SplitArt
    val WorldNight = AuraDockPalette.Inactive
    val WorldLine = AuraDockPalette.Outline
    val BoldFrost = Color.White.copy(alpha = AuraDockBold.FrostAlpha)
    val BoldColon = Color(0xFFEBEBEB).copy(alpha = 0.75f)

    // Dock text (B10): warm near-white, stepped down by day and by night. The aliases below point the dock's text at the day tones.
    /** Dock text, day: the main line (the clock's heading, the weekday, the title of a task). Warm off-white. */
    val DockTextPrimaryDay = Color(0xFFF2F1EA)
    /** Dock text, day: the second line (a date, a condition, a time column). */
    val DockTextSecondaryDay = Color(0xFFE4E3DC)
    /** Dock text, day: labels and captions. */
    val DockTextTertiaryDay = Color(0xFFD2D1CA)
    /** Dock text, night: the main line, one step down for OLED at night. */
    val DockTextPrimaryNight = Color(0xFFC4C3BC)
    /** Dock text, night: the second line. */
    val DockTextSecondaryNight = Color(0xFFAEADA6)
    /** Dock text, night: labels and captions. */
    val DockTextTertiaryNight = Color(0xFF9A9993)

    // The dock templates: pure black, warm near-white text and the greys, with coral the one loud colour.
    val DockText = DockTextPrimaryDay
    val DockSecondary = DockTextSecondaryDay
    val DockLabel = DockTextTertiaryDay
    val DockOverdue = AuraDockPalette.Coral
    /** The "6 held · 2 through" caption: one step quieter than the notification strip. */
    val HeldCaption = DockTextTertiaryDay // the "held · through" caption: dock text (0.3.6)
    val HeldCaptionDim = AuraDockPalette.Inactive

    /** The line that shows how long this focus session has gone on: quiet greys, never coral. */
    val SessionFill = AuraDockPalette.Tertiary
    val SessionTrack = AuraDockPalette.Outline.copy(alpha = 0.4f)

    /** The same line on Minimal, which is dimmed for OLED: one step darker. */
    val SessionFillDim = AuraDockPalette.Outline
    val SessionTrackDim = AuraDockPalette.Inactive.copy(alpha = 0.6f)
    val DockDivider = AuraDockPalette.Inactive

    /** The quiet lines under the clock (morning intention, next meeting, pick up): grey, with the ring and the done state a step quieter. */
    val DockLine = DockTextSecondaryDay
    val DockLineDone = AuraDockPalette.Outline
    val DockLineRing = AuraDockPalette.Outline
    val DockLineDim = AuraDockPalette.Outline
    val DockLineDoneDim = AuraDockPalette.Inactive
    val DockLineRingDim = AuraDockPalette.Inactive
    /** Minimal: OLED-dim grey digits. */
    val DimDigits = AuraDockPalette.Outline
    val DimColon = AuraDockPalette.Inactive
    val DimLabel = AuraDockPalette.Inactive
    /** Minimal's colon in a picked accent: the accent at this opacity, about as quiet as [DimColon]. */
    const val DimAccentAlpha = 0.3f
    /** Minimal's stretched digits in a picked or default accent: the accent at this opacity, and its date and temperature column in this grey. */
    const val DimStretchAlpha = 0.45f
    val DimStretchColumn = AuraDockPalette.Inactive
    /** The notification strip: grey, quieter than anything else. */
    val StripText = DockTextTertiaryDay
    val StripTextDim = AuraDockPalette.Inactive

    // StandBy edit mode and page dots (STANDBY_BUILDS shared rules and Build 1). After the dock text tones, which they use.
    /** Edit mode: the ground lifts from black to this behind the face card. */
    val EditSurface = AuraDockPalette.Lifted
    /** Edit mode: the fill of the Cancel and Done pills (#2A2A2A). */
    val EditPill = AuraDockPalette.Grey850
    /** Edit mode: the text on the pills, the face name and the actions; the ring around the picked colour dot. Near-white. */
    val EditText = DockTextPrimaryDay
    val EditRing = DockTextPrimaryDay
    /** Edit mode: the small text buttons under the dots (Exit dock, Undo focus, Edit widgets), one step quieter. */
    val EditAction = DockTextSecondaryDay
    /** The voice orb (Build 8): its sweep gradient, in this order round the blob, and the soft highlight over it. */
    val VoiceOrb: List<Color> = listOf(AuraDockPalette.OrbBlue, AuraDockPalette.OrbViolet, AuraDockPalette.OrbPink, AuraDockPalette.OrbTeal, AuraDockPalette.OrbBlue)
    val VoiceOrbHighlight = DockTextPrimaryDay.copy(alpha = 0.35f)
    /** Page dots: the current one near-white, the others the same at [AuraDockStackDots.OtherAlpha]. */
    val PageDotCurrent = DockTextPrimaryDay
    val PageDotOther = DockTextPrimaryDay.copy(alpha = AuraDockStackDots.OtherAlpha)

    // StandBy Build 2 faces. Each face's accent comes from [BoldPalette] (the edit-mode dots); these are the rest.
    /** Analog: the hour and minute hands, the hour ticks and the numerals; by day and at night. */
    val AnalogHand = DockTextPrimaryDay
    val AnalogHandNight = DockTextPrimaryNight
    val AnalogNumeral = DockTextSecondaryDay
    val AnalogNumeralNight = DockTextSecondaryNight
    val AnalogTick = DockTextTertiaryDay
    val AnalogTickNight = DockTextTertiaryNight
    /** Solar: the sky's top and bottom colour at dawn, by day, at dusk and at night (blended by the sun's height in between). */
    val SolarDawnTop = AuraDockPalette.SolarPeach
    val SolarDawnBottom = AuraDockPalette.SolarLilac
    val SolarDayTop = AuraDockPalette.SolarLime
    val SolarDayBottom = AuraDockPalette.SolarCyan
    val SolarDuskTop = AuraDockPalette.SolarCoral
    val SolarDuskBottom = AuraDockPalette.SolarViolet
    val SolarNightTop = AuraDockPalette.SolarDeepBlue
    val SolarNightBottom = AuraDockPalette.Black
    /** Solar: the time and the sun or moon glyph, near-white at [AuraDockSolar.TimeAlpha]. */
    val SolarTime = DockTextPrimaryDay
    /** Solar: the black the sky fades in from when the face opens. */
    val SolarFadeFrom = AuraDockPalette.Black

    // The docking pill and the onboarding animation
    val PillBackground = AuraDockPalette.Black
    val PillText = AuraDockPalette.White
    val PillBorder = AuraDockPalette.White20
    val IllustrationStand = AuraDockPalette.Grey750
    val IllustrationPhone = AuraDockPalette.Grey850
    val IllustrationApp = AuraDockPalette.AppBlue
    val IllustrationAppLine = AuraDockPalette.White40
    val IllustrationDimScreen = AuraDockPalette.NightBlue
    val IllustrationRingTrack = AuraDockPalette.White20
}

/** The tones a Split dock widget draws with, by day and by night (the Night frame steps every grey down one). */
class SplitTones(
    val primary: androidx.compose.ui.graphics.Color,
    val secondary: androidx.compose.ui.graphics.Color,
    val tertiary: androidx.compose.ui.graphics.Color,
    val ring: androidx.compose.ui.graphics.Color,
    /** Alpha of the coral accents (today, the dial's hub): 70% at night. */
    val accentAlpha: Float,
    val night: Boolean
) {
    val accent: androidx.compose.ui.graphics.Color get() = AuraDockColors.Coral.copy(alpha = accentAlpha)
}

object AuraDockSplitTones {
    /** Day: the warm near-white dock text and its two steps down; the dial's ring dots #3A3A3A. */
    val Day = SplitTones(AuraDockColors.DockTextPrimaryDay, AuraDockColors.DockTextSecondaryDay, AuraDockColors.DockTextTertiaryDay, AuraDockColors.Inactive, 1f, false)

    /** Night: the night dock text (#C4C3BC, #AEADA6, #9A9993), ring dots #262626, coral at 70%. */
    val Night = SplitTones(AuraDockColors.DockTextPrimaryNight, AuraDockColors.DockTextSecondaryNight, AuraDockColors.DockTextTertiaryNight, AuraDockColors.Field, 0.7f, true)

    fun of(night: Boolean) = if (night) Night else Day
}

/**
 * Red night mode (Build 7). The dock is drawn normally, then its layer is passed through a colour matrix that turns each pixel's brightness
 * into [Red] at that brightness: out = clamp([ContrastGain] x brightness + [ContrastOffset]), where brightness weighs the channels by
 * [WeightRed], [WeightGreen] and [WeightBlue]. Red counts for most of it (not the usual 21% of luminance), so red and coral accents, such as
 * Bold's digits, stay readable instead of dropping to near black. The curve is a little steeper than 1, so the text tiers stay apart and
 * hairlines darker than a mid grey fade out.
 */
object AuraDockNight {
    /** The red itself. */
    val Red = AuraDockPalette.NightRed

    /** How much each channel counts toward a pixel's brightness (they add up to 1, so white stays full). */
    const val WeightRed = 0.7f
    const val WeightGreen = 0.25f
    const val WeightBlue = 0.05f

    /** The brightness curve fed to the red: gain and offset (offset is a share of full brightness). */
    const val ContrastGain = 1.3f
    const val ContrastOffset = -0.3f
}

/**
 * The app's own screens (not the dock) in the app icon's colours (0.4.3): warm charcoal, frosted surfaces, a cream-white text scale and coral
 * used sparingly. The dock stays pure black. Rules and contrast ratios: docs/specs/0.4.3/UI_RULES.md.
 */
object AuraDockUi {
    /** Screen background: the icon's warm charcoal, never a neutral grey. */
    val SurfaceBase = Color(0xFF0E0D0C)
    /** A raised plane (a sheet, a pinned bar) where the frosted fill is not used. */
    val SurfaceRaised = Color(0xFF1C1A17)

    /** The frosted fill: translucent warm charcoal over the blurred background layer (API 31+). */
    val FrostedFill = AuraDockPalette.IconFrost.copy(alpha = 0.62f)
    /** On API 26 to 30 there is no blur, so the same fill is a little more opaque to stay legible. */
    val FrostedFillNoBlur = AuraDockPalette.IconFrost.copy(alpha = 0.82f)
    /** The 1 dp edge of a frosted surface: the icon's peach at low alpha. */
    val Hairline = AuraDockPalette.IconPeach.copy(alpha = 0.16f)

    /** Text, the same tones as the dock's text. */
    val TextPrimary = AuraDockColors.DockTextPrimaryDay
    val TextSecondary = AuraDockColors.DockTextSecondaryDay
    val TextTertiary = AuraDockColors.DockTextTertiaryDay

    /** Coral: the primary action, an active toggle, a selection or a focus ring. Nothing else. */
    val AccentCoral = AuraDockPalette.Coral
    val AccentCoralLight = AuraDockPalette.CoralLight
    /** Text and icons on a coral fill. */
    val OnAccent = SurfaceBase

    /** The glow behind a header or hero: light coral at low alpha, and the strength it is drawn at ([AuraGlow] intensity). */
    val AuraTint = AuraDockPalette.CoralLight.copy(alpha = 0.14f)
    const val AuraIntensity = 0.35f

    /** Corner radius of a frosted surface, and the hairline's width. */
    val FrostedRadius = 28.dp
    val HairlineWidth = 1.dp
}
