package com.auradock.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Space between and around things. Nothing outside the theme writes a `.dp` literal for spacing (see docs/design/DESIGN.md). */
object AuraDockSpacing {
    val hairline: Dp = 1.dp
    val xxs: Dp = 2.dp
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val smd: Dp = 12.dp
    val md: Dp = 16.dp
    /** The margin at the left and right of every screen: 20 dp. */
    val mdl: Dp = 20.dp
    val lg: Dp = 24.dp
    val xl: Dp = 32.dp
    val xxl: Dp = 48.dp
    val huge: Dp = 64.dp

    /** Internal padding of a widget card. */
    val CardPadding: Dp = 20.dp

    /** Gap between the two widget cards in the bottom row. */
    val WidgetGap: Dp = 16.dp
}

/** Rounded corners. */
object AuraDockRadii {
    val control: Dp = 12.dp
    /** Cards: 24 dp. */
    val card: Dp = 24.dp
    val cardLarge: Dp = 24.dp
    val widget: Dp = 28.dp
    /** StandBy shared rule: cards and widgets on the dock (edit mode's face card) round to 28 dp. Moving pages use [AuraDockMotion.PageCornerMax]. */
    val dockCard: Dp = 28.dp
    /** The top corners of a bottom sheet: 28 dp. */
    val sheet: Dp = 28.dp
    /** An app icon's rounded tile: 28 dp across, with this corner. */
    val tile: Dp = 8.dp
    /** The tick box of the app picker. */
    val checkbox: Dp = 7.dp
    /** The outlined "Default" / "In use" badge. */
    val badge: Dp = 10.dp
    /** Handoff v1: rows inside a screen (permission rows, task-free list cards, nav tiles) use 20 dp, not the style guide's 24. */
    val row: Dp = 20.dp
    /** The 40 dp tile behind an icon on a row. */
    val iconTile: Dp = 12.dp
    /** The letter tile on an app chip: 9 dp corners. */
    val chipTile: Dp = 9.dp
    /** The text field and the time row in a sheet: 16 dp corners. */
    val field: Dp = 16.dp
    /** The dock thumbnail on the dashboard, and the 44 dp calendar tile. */
    val thumbnail: Dp = 16.dp
    val calendarTile: Dp = 14.dp
    /** A template card in the carousel. */
    val templateCard: Dp = 22.dp
    /** The device frame on the welcome step. */
    val device: Dp = 26.dp
    val pill: Dp = 999.dp
}

/** Fixed sizes of things: icons, touch targets, line widths. */
object AuraDockSizes {
    /** App screens (not the dock) never grow wider than this, so they stay phone-shaped on tablets. */
    val pageMaxWidth: Dp = 600.dp
    val none: Dp = 0.dp
    val line: Dp = 1.dp
    val strikeLine: Dp = 1.5.dp
    val lineThick: Dp = 2.dp
    val iconSmall: Dp = 18.dp
    val icon: Dp = 24.dp
    val weatherIconSmall: Dp = 22.dp
    val weatherIcon: Dp = 32.dp
    val appIcon: Dp = 40.dp
    /** The smallest thing you can tap: 48 dp. */
    val touchTarget: Dp = 48.dp
    val button: Dp = 48.dp
    /** The primary pill: 56 dp high. One per screen. */
    val pill: Dp = 56.dp
    /** An app icon's tile: 28 dp. */
    val appTile: Dp = 28.dp
    /** Toggle: track and thumb. */
    val toggleWidth: Dp = 52.dp
    val toggleHeight: Dp = 32.dp
    val toggleThumb: Dp = 24.dp
    /** Checkbox. */
    val checkbox: Dp = 24.dp
    /** The quiet pill's visible height; its tap area is still [touchTarget]. */
    val quietPill: Dp = 40.dp
    /** A progress dot, and the wider dot of the current step. */
    val dot: Dp = 8.dp
    val dotCurrent: Dp = 24.dp
    /** The icon disc on a permission card. */
    val iconDisc: Dp = 40.dp
    /** Dashboard (handoff): the dock thumbnail is 157 dp high; a task row's tap area is 38 dp wide (circle + gap); the 44 dp calendar tile. */
    /** The frames draw the preview 157 high plus its 1 dp border on each side. */
    val thumbnailHeight: Dp = 159.dp
    val taskCircleTap: Dp = 38.dp
    val calendarTileSize: Dp = 44.dp
    val calendarAllow: Dp = 40.dp
    val timeColumn: Dp = 64.dp
    val navTileIcon: Dp = 22.dp
    val pillIcon: Dp = 22.dp
    /** Sheets (handoff): the grab handle is 32 x 4; a field is 56 high; the time wheel is 168 high with 48 dp rows. */
    val handleWidth: Dp = 32.dp
    val handleHeight: Dp = 4.dp
    val field: Dp = 56.dp
    val wheelHeight: Dp = 168.dp
    val wheelRow: Dp = 48.dp
    val wheelHighlightInset: Dp = 12.dp
    val rowChevron: Dp = 18.dp
    /** Focus (handoff): an app chip is 40 high with a 28 dp tile; the search bar is 48; an app row is 60 with a 40 dp tile. */
    val appChip: Dp = 40.dp
    val searchBar: Dp = 48.dp
    val appRow: Dp = 60.dp
    /** The seven-day mini bar on the dashboard: 6 dp wide bars 4 dp apart, 4 to 20 dp tall, a 3 dp dot for an empty day. */
    val weekBar: Dp = 6.dp
    val weekBarGap: Dp = 4.dp
    val weekBarMin: Dp = 4.dp
    val weekBarMax: Dp = 20.dp
    val weekBarEmpty: Dp = 3.dp
    /** The small pills on a row: Allow, Skip. 36 dp high. */
    val smallPill: Dp = 36.dp
    /** The dots under a carousel: 6 dp. */
    val pagerDot: Dp = 6.dp
    /** The check inside an "In use" badge. */
    val badgeIcon: Dp = 11.dp
    /** The round "allowed" check on a row, and the check inside it. */
    val allowedCheck: Dp = 28.dp
    val allowedCheckIcon: Dp = 14.dp
    /** The 20 dp icon inside an icon tile, and the 22 dp icon on a nav tile or fact row. */
    val tileIcon: Dp = 20.dp
    /** The check beside "Allowed" on the Setup page. */
    val statusIcon: Dp = 12.dp
    val factIcon: Dp = 22.dp
    val checkStroke: Dp = 2.dp
    /** The logo mark on the welcome step. */
    val wordmarkMark: Dp = 96.dp
    val blurGlow: Dp = 20.dp
    val elevationCard: Dp = 16.dp
    val elevationPill: Dp = 8.dp
    /** How far above the bottom edge of the screen the docking pill floats, in dp. */
    const val pillBottomOffsetDp = 72
}

/** Layout numbers that belong to the dock templates (landscape, seen from a distance). */
object AuraDockDockLayout {
    val contentMaxWidth: Dp = 560.dp
    /** The dock menu sheet's maximum width; it is as wide as its pills otherwise. */
    val menuMaxWidth: Dp = 560.dp
    val timeColumn: Dp = 104.dp
    val labelColumn: Dp = 92.dp
    /** The safe zone of every dock template: 40 dp at the sides and 24 dp at the top and bottom (the burn-in drift is on top of that). */
    val screenPadding: Dp = 40.dp
    val safeVertical: Dp = 24.dp
    /** The Focus digits: a digit is this fraction of the font size tall, and the two lines are this far apart. */
    const val FocusCapEm = 0.83f
    const val FocusGapEm = 0.10f
    /** The Classic day number's line height as a fraction of its size. */
    const val DayLineEm = 0.78f
    /** The height of the weekday and month line above Classic's day number (one 70 sp line, and the gap under it). */
    val classicHeading: Dp = 64.dp
    /** A Host Grotesk digit is this fraction of the font size tall; and the gap between Classic's heading and its day number (and city and temperature). */
    const val ClassicCapEm = 0.71f
    /** The height (dp) at which Classic's right column draws at full size, and the smallest it is scaled to when less is free. */
    const val ClassicRefHeight = 400f
    const val ClassicMinScale = 0.5f
    val classicHeadingGap: Dp = 16.dp
    /** Classic: the left margin as a share of the width (StandBy's date sits further in than other faces), and the left column's weight against the right's. */
    const val ClassicStartShare = 0.07f
    const val ClassicLeftWeight = 1.08f
    /** Classic's location arrow, the cloud icon, and the gap between an icon and its text. */
    val classicArrow: Dp = 28.dp
    val classicCloud: Dp = 44.dp
    val classicIconGap: Dp = 8.dp
    const val FocusLeftShare = 0.46f
    val columnGap: Dp = 28.dp
    val sectionGap: Dp = 36.dp
    val listGap: Dp = 18.dp
    val cardPadding: Dp = 32.dp
    val cardGap: Dp = 20.dp
    val stripPadding: Dp = 48.dp
    val weatherIcon: Dp = 36.dp
    val weatherIconLarge: Dp = 44.dp
    val taskRing: Dp = 14.dp
    /** The check inside the dock's small task ring. */
    val taskRingCheck: Dp = 10.dp
    val taskRingGap: Dp = 14.dp
    val strokeRing: Dp = 1.5.dp
    val weatherGap: Dp = 10.dp
    val stripBase: Dp = 24.dp
    val stripLine: Dp = 20.dp
    val stripVertical: Dp = 20.dp

    /** Space between the last notification line and the held-for-you counts beside it. */
    val captionGap: Dp = 16.dp

    /** The focus session line: 160 x 2 dp, 12 dp above the bottom edge (inside the burn-in drift), one lap an hour. */
    val sessionLineWidth: Dp = 160.dp
    val sessionLineHeight: Dp = 2.dp
    val sessionLineBottom: Dp = 12.dp
    const val SessionLapMinutes = 60

    /** The quiet lines under the clock: one row each, the circle 16 dp, at most 560 dp wide. */
    val lineRow: Dp = 36.dp
    val lineCircle: Dp = 16.dp
    val lineGap: Dp = 12.dp
    val lineMaxWidth: Dp = 560.dp

    /** The lowest opacity of the pulsing meeting line. */
    const val MeetingPulseLow = 0.45f

    /** The morning prompt: a column 600 dp wide. */
    val promptWidth: Dp = 600.dp
    val promptGap: Dp = 20.dp
}

/** The onboarding animation's drawing sizes. */
object AuraDockIllustration {
    /** The screensaver step's scene is drawn on a 320 x 210 canvas; its clock is coral at 90%. */
    val sceneWidth: Dp = 320.dp
    val sceneHeight: Dp = 210.dp
    const val ClockAlpha = 0.9f
    val height: Dp = 150.dp
    val phoneWidth: Dp = 200.dp
    val phoneHeight: Dp = 96.dp
    val top: Dp = 18.dp
    val ring: Dp = 40.dp
    val ringStroke: Dp = 3.dp
    val phoneRadius: Dp = 14.dp
    val screenRadius: Dp = 10.dp
    val bezel: Dp = 4.dp
    val standGap: Dp = 4.dp
    val standHeight: Dp = 8.dp
    val standCorner: Dp = 4.dp
    val appLineInset: Dp = 14.dp
    val appLineStep: Dp = 18.dp
    val appLineHeight: Dp = 8.dp
    val appLineWidth: Dp = 110.dp
    val appLineShrink: Dp = 25.dp
}

/** Sizes in the template gallery. */
object AuraDockGallery {
    /** How long a template is drawn before its picture is taken for the grid. */
    const val snapshotSettleMs = 500L
    /** Handoff v1: the carousel card is 320 x 144, the next one peeks in after a 16 dp gap; neighbours sit at 88% and 40% opacity. */
    val cardWidth: Dp = 320.dp
    val cardHeight: Dp = 144.dp
    val cardGap: Dp = 16.dp
    val textInset: Dp = 46.dp
    val welcomeSubtitleWidth: Dp = 300.dp
    const val NeighbourScale = 0.88f
    const val NeighbourAlpha = 0.4f
    /** A row of the app picker that cannot be chosen (the limit is reached) fades to 35%. */
    const val DimmedAlpha = 0.35f
    val deviceWidth: Dp = 340.dp
    val deviceHeight: Dp = 160.dp
    val deviceBorder: Dp = 6.dp
    val deviceNeck: Dp = 14.dp
    val deviceNeckWidth: Dp = 120.dp
    val deviceBaseWidth: Dp = 200.dp
    val deviceBaseHeight: Dp = 8.dp
    val pageInset: Dp = 40.dp
    val previewDesignWidth: Dp = 914.dp
    val cardPadding: Dp = 18.dp
}

/**
 * The Bold template's clock (docs/design/STYLE_GUIDE.md). Numbers in "em" are a fraction of the font size and are measured on the
 * drawn glyphs (their ink), not on the font's advance widths.
 */
object AuraDockBold {
    /** Digits are drawn at 80% opacity, so overlapping ones screen into a lighter tone. */
    const val DigitAlpha = 0.8f

    /** Overall brightness of the clock (burn-in safe): the finished layer is drawn at this opacity. */
    const val Brightness = 0.85f

    /** The frosted feel: each glyph is a touch lighter at its top edge (white at this opacity, fading out over [FrostReach] of its height). */
    const val FrostAlpha = 0.02f
    const val FrostReach = 0.35f

    /** Each digit's ink overlaps the previous digit's ink by this much, for every pair. */
    const val OverlapEm = 0.06f

    /** The time's ink box is this share of the safe width, but never taller than [HeightShare] of the safe height. */
    const val WidthShare = 0.93f
    const val HeightShare = 0.93f

    /** Colon: two dots this wide (about a quarter of the digit height, as in the reference photos), centred at these shares of the digit height. */
    const val ColonDiameterEm = 0.165f
    const val ColonUpper = 0.33f
    const val ColonLower = 0.67f

    /** The colon's dots reach into the digit on each side by this share of a dot's diameter. */
    const val ColonOverlap = 0.3f

    /** Each digit leans a little, so the time looks set by hand (clockwise degrees): 1 -3, 2 +5, 3 -4, 0 +5; the others stay in the same 3 to 5 range. */
    fun tiltDegrees(digit: Char): Float = when (digit) {
        '0' -> 5f
        '1' -> -3f
        '2' -> 5f
        '3' -> -4f
        '4' -> 4f
        '5' -> -5f
        '6' -> 3f
        '7' -> -4f
        '8' -> -3f
        '9' -> 5f
        else -> 0f
    }

    /** The safe area (0.4.9): Bold keeps less than the other templates, 12 dp at the sides and 10 dp above and below, so the time covers most of the screen (the burn-in drift is on top of that). */
    val SafeSide = 12.dp
    val SafeVertical = 10.dp

    /**
     * The colour dots under the Bold card in the gallery: eleven 20 dp dots 8 dp apart, each in a 28 x 44 dp touch target (the row starts half
     * a gap in, so the dots line up with the text). Smaller than edit mode's so all eleven fit a portrait phone.
     */
    val PaletteDot = 20.dp
    val PaletteDotGap = 8.dp
    val PaletteHit = 44.dp
    val PaletteDotRoom = PaletteDotGap / 2

    /** The notification strip sits this far under the clock's area. */
    val StripGap = 22.dp
    val StripIcon = 18.dp
    val StripIconGap = 10.dp
    /** Space between the notification line and the held-for-you caption under it. */
    val StripLineGap = 6.dp
}

/**
 * StandBy edit mode (STANDBY_BUILDS Build 1): the face card, the Cancel and Done pills in the top corners, the face name above the card,
 * and under it the row of colour dots and the small text actions.
 */
object AuraDockEdit {
    /** The face card's corners on screen. */
    val CardCorner: Dp = AuraDockRadii.dockCard
    /** The pills sit this far in from the left and right edges, centred in the band above the card. */
    val CornerInset: Dp = AuraDockSpacing.lg
    /** Colour dots: 22 dp, 14 dp apart; the picked one has a 2 dp ring with a 3 dp gap. */
    val Dot: Dp = 22.dp
    val DotGap: Dp = 14.dp
    val RingStroke: Dp = 2.dp
    val RingGap: Dp = 3.dp
    /** The ring's outer size, which is also the dots row's height (and each dot's touch height). */
    val RingSize: Dp = Dot + (RingGap + RingStroke) * 2
    /** The small text actions under the dots: their row's height (each action is a touch target this high). */
    val ActionHeight: Dp = 24.dp
    /** Space between the actions. */
    val ActionGap: Dp = AuraDockSpacing.lg
    /** Space between the timer's preset pills (they replace the actions row). */
    val PresetGap: Dp = AuraDockSpacing.smd
    /** The rows under the card start this far below it (or higher, so they always fit on the screen). */
    val RowsGap: Dp = AuraDockSpacing.xxs
}

/** The voice button in edit mode and the orb shown while the assistant listens (STANDBY_BUILDS Build 8). */
object AuraDockVoice {
    /** The orb: 64 dp across, at the bottom centre of the dock. */
    val Orb: Dp = 64.dp
    /** The orb sits this far above the bottom edge. */
    val OrbInset: Dp = AuraDockSpacing.lg
    /** The mic glyph inside the round edit-mode button (which is [AuraDockSizes.smallPill] across, in a 48 dp touch target). */
    val MicIcon: Dp = 20.dp
    /** How far the blob's radius swings: the sum of its three sine terms, as a share of the radius. */
    const val Wobble = 0.12f
}

/** Page dots (STANDBY_BUILDS shared rules): vertical on the outer edge, 5 dp; the current one near-white, the others at 35%. */
object AuraDockStackDots {
    val Dot: Dp = 5.dp
    const val OtherAlpha = 0.35f
}

/** The Split dock (frames SplitDock-*): each half is 405 x 364, laid out in the frames' 915 x 412. */
object AuraDockSplit {
    val HalfWidth = 405.dp
    val HalfHeight = 364.dp
    val SideInset = 40.dp
    val TopInset = 24.dp
    val Gap = 25.dp

    /** The distance one swipe moves a widget: the frame's mid-swipe has the old one 78 up and the new one 118 down at 40%, so 196. */
    val Pitch = 196.dp
    const val OutgoingSlope = 1.8f
    const val IncomingSlope = 1.5f
    val BlurMax = 10.dp

    /** The dots that show where you are in a stack: [AuraDockStackDots.Dot], 8 apart, 16 from the screen edge (the outer edge of each half). */
    val IndicatorGap = 8.dp
    val IndicatorInset = 16.dp

    /** With a notification the halves scale to 85% and rise 14 dp. */
    const val NotificationScale = 0.85f
    val NotificationRise = 14.dp

    /** The small corner time (when neither half shows the time) sits in the top margin. */
    val CornerTimeTop = 2.dp

    // The Dial (330 dp square): all in dp, from its centre.
    val DialSize = 330.dp
    const val DialRingRadius = 151.2f
    const val DialDotRadius = 1.8f
    const val DialTickInner = 140f
    const val DialTickOuter = 156f
    const val DialTickStroke = 4f
    const val DialNumeralRadius = 112f
    const val DialHourLength = 82f
    const val DialHourStroke = 11f
    const val DialMinuteLength = 128f
    const val DialMinuteStroke = 6f
    const val DialSecondLength = 140f
    const val DialSecondTail = 24f
    const val DialSecondStroke = 2.5f
    const val DialHubRadius = 7f
    const val DialHubHole = 2.5f

    // Now playing: a 405 x 364 card, 36 radius; art 228 at (20, 20); app badge 50; play button 86; progress 8.
    val CardRadius = 36.dp
    val ArtSize = 228.dp
    val ArtInset = 20.dp
    val ArtRadius = 16.dp
    val AppBadge = 50.dp
    val PlayButton = 86.dp
    val TitleInset = 24.dp
    val TitleBottom = 32.dp
    val TitleMaxWidth = 250.dp
    val ProgressHeight = 8.dp
    /** Dragging the card sideways further than this skips to the next or previous track. */
    val SkipDistance = 80.dp

    // Tasks.
    val CheckSize = 28.dp
    val CheckStroke = 2.5.dp
    /** The check inside the Split Tasks ring. */
    val CheckIcon = 18.dp
    val TaskRowPad = 16.dp
    const val TaskRows = 4

    // Focus ring: 300 square, ring radius 132, stroke 10, one lap an hour.
    val FocusSize = 300.dp
    const val FocusRingRadius = 132f
    const val FocusRingStroke = 10f
    const val FocusLapMillis = 60 * 60_000L

    // Month.
    val MonthRow = 44.dp
    val MonthTodayDisc = 38.dp
    val MonthEventDot = 4.dp
    val MonthSidePad = 6.dp
    val MonthTitleInset = 14.dp

    // Edit mode: the panel covers the half being edited; the other half drops to 25%.
    val EditPanelWidth = 425.dp
    val EditPanelHeight = 372.dp
    val EditPanelRadius = 28.dp
    const val EditOtherAlpha = 0.25f
    val EditRow = 56.dp
    val EditThumbWidth = 57.dp
    val EditThumbHeight = 51.dp
    const val EditThumbScale = 0.14f
    val EditBadge = 24.dp
    val EditButton = 44.dp

    // Add widget sheet.
    val SheetWidth = 776.dp
    val SheetHeight = 348.dp
    const val SheetScrim = 0.6f
    val SheetTileWidth = 81.dp
    val SheetTileHeight = 73.dp
    const val SheetTileScale = 0.2f
    const val DimAddOpacity = 0.35f
}

/** The World dock (frames Dock-World*): sizes in the design frame's units, drawn at the frame's scale (see WorldProjection). */
object AuraDockWorld {
    /** Land dots 3, the home dot 8, a city dot 4, all with a 2 stroke in the stage's black; the day and night line 2. */
    const val LandDotRadius = 3f
    const val HomeDotRadius = 8f
    const val CityDotRadius = 4f
    const val DotStroke = 2f
    const val LineStroke = 2f

    /** The line fades out toward the poles' ends: full strength down to this height in the frame, 10% at [LineFadeEnd], not drawn below [LineClip]. */
    const val LineFadeStart = 110f
    const val LineFadeEnd = 345f
    const val LineClip = 347f
    const val LineMinAlpha = 0.10f

    /** The map is recalculated this often: the day and night line barely moves in five minutes. */
    const val RefreshMillis = 5 * 60_000L

    /** A city's label pill: 6 radius, 7 x 3 padding, 5 between its two words, 9 to the right of its dot. */
    val PillRadius = 6.dp
    val PillPadH = 7.dp
    val PillPadV = 3.dp
    val PillGap = 5.dp
    const val PillDotOffset = 9f

    /** The home label sits 40 from the left and 24 from the bottom (70 with a notification), 18 between the city and the time. */
    val SideInset = 40.dp
    val BottomInset = 24.dp
    val BottomInsetNotification = 70.dp
    val LabelGap = 18.dp
    val LabelGapNotification = 15.dp

    /** The time's line box is 0.8 em high with its baseline 0.072 em above the bottom (Nunito's metrics in the frame's CSS, kept for Host Grotesk). */
    const val TimeLineEm = 0.8f
    const val TimeBaselineEm = 0.072f

    /** At night the home city is dimmed to 70% and the time goes grey. */
    const val NightCityAlpha = 0.7f

    /** The most extra cities the founder variant takes. */
    const val MaxExtraCities = 2
}

/**
 * The few offsets that make the dashboard match the handoff's empty-day frame (Dashboard-Empty), measured against it on the emulator:
 * Compose places the same text a little differently from the browser, so the header is nudged to bring the cards to the frame's positions.
 */
object AuraDockEmptyDay {
    /** The greeting sits this much higher than the standard top padding puts it. */
    val TopTrim = 7.dp

    /** More space between the greeting and the date line. */
    val DateGapExtra = 3.5.dp

    /** More space between the date line and the Today card. */
    val HeaderBottomExtra = 1.dp

    /** The empty Today card has this much less under "Enjoy the quiet." than the standard spacing leaves. */
    val TodayBottomTrim = 2.5.dp

    /** The frame's calendar card is this much shorter underneath its one line. */
    val CalendarBottom = 11.5.dp
}

/** StandBy Build 2, Digital: tall thin condensed digits on the left, a column of date, temperature and next alarm on the right. */
object AuraDockDigital {
    /** The digits' ink is this share of the safe height (smaller when the time would not fit beside the right column). */
    const val DigitsHeightShare = 0.75f
    /** An Oswald digit is this fraction of the font size tall. */
    const val CapEm = 0.81f
    /** Space between the digits and the right column, and between the column's lines. */
    val ColumnGap: Dp = 40.dp
    val LineGap: Dp = 4.dp
    /** The alarm clock icon over the next alarm in the Digital column (and beside it in Float), and the gap after it. */
    val AlarmIcon: Dp = 30.dp
    val AlarmIconGap: Dp = 8.dp
    /** Float (Bold): the next alarm shows only when it rings within this (12 hours). */
    const val FloatAlarmWindowMillis: Long = 12L * 60 * 60 * 1000
    /** Float (Bold): the alarm line's icon, and how far it sits in from the bottom right of the safe area. */
    val FloatAlarmIcon: Dp = 18.dp
    val FloatAlarmInset: Dp = AuraDockSpacing.xs
}

/**
 * StandBy Build 2, Analog: a full-height dial. Every length is a share of the dial's radius, so it draws the same at any size, including
 * the gallery's thumbnail.
 */
object AuraDockAnalog {
    /** Minute ticks: from the rim in, this long and this thick; hour ticks longer and thicker. */
    const val MinuteTickLength = 0.035f
    const val MinuteTickStroke = 0.006f
    const val HourTickLength = 0.08f
    const val HourTickStroke = 0.014f
    /** The numerals' centres sit at this radius; their size. */
    const val NumeralRadius = 0.76f
    const val NumeralSize = 0.15f
    /** Hour hand and minute hand: length and width (rounded ends). */
    const val HourHandLength = 0.48f
    const val HourHandStroke = 0.045f
    const val MinuteHandLength = 0.74f
    const val MinuteHandStroke = 0.03f
    /** Second hand: thin, reaching nearly to the ticks, with a short tail and a small hub. */
    const val SecondHandLength = 0.86f
    const val SecondHandTail = 0.14f
    const val SecondHandStroke = 0.01f
    const val HubRadius = 0.035f
}

/** StandBy Build 2, Solar: the sky that follows the sun, the time and the sun or moon glyph. */
object AuraDockSolar {
    /** The time's near-white opacity. */
    const val TimeAlpha = 0.7f
    /** The time's ink is this share of the safe height, at most [TimeWidthShare] of the safe width. */
    const val TimeHeightShare = 0.5f
    const val TimeWidthShare = 0.8f
    /** A Host Grotesk digit is this fraction of the font size tall. */
    const val CapEm = 0.72f
    /** The sun or moon glyph at the top centre: its size and its distance from the top. */
    val Glyph: Dp = 28.dp
    val GlyphTop: Dp = AuraDockDockLayout.safeVertical
    /** The sun: a disc of this share of the glyph's radius, and eight rays from [RayFrom] of it out to the edge, [RayStroke] thick. */
    const val SunCore = 0.5f
    const val RayFrom = 0.7f
    val RayStroke: Dp = 2.dp
    /** The moon's crescent: the disc minus the same disc moved this share of its radius toward the top right. */
    const val MoonCut = 0.55f
    /**
     * The sky's stops by the sun's height (degrees): at or below [NightBelow] it is night; at [TwilightAt] dawn (sun rising) or dusk (sun
     * setting); at or above [DayAbove] day. In between, the two neighbouring stops blend, so the sky changes continuously.
     */
    const val NightBelow = -12.0
    const val TwilightAt = 0.0
    const val DayAbove = 15.0
}
