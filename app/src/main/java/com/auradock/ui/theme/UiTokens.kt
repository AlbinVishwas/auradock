package com.auradock.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Text on the app's own screens (0.4.4). Not used by the dock. */
object AuraDockUiType {
    /** Greeting and screen titles. */
    val Title = TextStyle(fontFamily = MonaSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp)
    val CardTitle = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 22.sp)
    /** The one line under a template card's name: small enough that "Next event and task" fits a half-width card on one line. */
    val CardLine = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp)
    val Body = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp)
    val Button = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp)
    /** Captions; write them in capitals where the design shows capitals. */
    val Caption = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 1.sp)
    /** The time inside the Focus ring, and the larger one of a running session. */
    val Ring = TextStyle(fontFamily = MonaSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 40.sp, lineHeight = 46.sp)
    val SessionTime = TextStyle(fontFamily = MonaSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 52.sp, lineHeight = 60.sp)
    val NavLabel = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
}

/** Measures and glass values of the app's own screens (0.4.4). */
object AuraDockUiDims {
    val Margin = 20.dp
    val CardPadding = 16.dp
    val SectionGap = 24.dp
    val Icon = 22.dp
    val NavHeight = 64.dp
    val NavBottom = 16.dp
    val ButtonHeight = 48.dp
    val ChipHeight = 36.dp
    val RowHeight = 52.dp
    const val BlurSampleWidth = 40
    /** The dark patch under onboarding's dock grid, so its labels stand clear of the sweep's light. */
    const val GridScrim = 0.6f
    val ButtonGlow = 10.dp

    /** Home: the dock preview's shape and where it starts to fade into its card; the event bar and the task circle. */
    const val DockPreviewRatio = 2f
    const val DockPreviewFadeStart = 0.7f
    val EventBarWidth = 3.dp
    val EventBarHeight = 34.dp
    val TaskCircle = 22.dp
    val TaskCircleLine = 1.5.dp

    /** Onboarding and the permission sheets: the logo, a line icon's glass circle, the bell's, and the chosen dock's edge. */
    val Logo = 88.dp
    val IconCircle = 48.dp
    val HeroCircle = 168.dp
    val HeroIcon = 64.dp
    val SelectedLine = 2.dp

    /** Focus: the ring when choosing a length and while a session runs, a person's circle and the session's round buttons. */
    val FocusRing = 184.dp
    val SessionRing = 280.dp
    val RingStroke = 8.dp
    val PersonCircle = 44.dp

    /** Tasks: the plan's progress bar, the timeline's line and the floating add button. */
    val ProgressBar = 6.dp
    val TimelineLine = 1.dp
    val AddButton = 56.dp

    /** The glass fill, top and bottom, and the edge from its bright top left to its faint bottom right. */
    val FillTop = AuraDockPalette.White.copy(alpha = 0.08f)
    val FillBottom = AuraDockPalette.White.copy(alpha = 0.03f)
    val EdgeBright = AuraDockUi.Blue100.copy(alpha = 0.35f)
    val EdgeFaint = AuraDockUi.Blue100.copy(alpha = 0.04f)
    val RowLine = AuraDockPalette.White.copy(alpha = 0.08f)
    /** Behind the floating nav and sheets, which sit over sharp content: opaque, so nothing reads through. */
    val OverContent = AuraDockUi.SurfaceRaised
    /** How far down the nav's own area the fade behind it has become solid. */
    const val NavFadeSolidAt = 0.6f

    /** How much of [AuraDockUi.SurfaceBase] lies over a background image, top and bottom: enough for text, little enough to see the image. */
    const val DotsDimTop = 0.65f
    const val DotsDimBottom = 0.78f
    const val HeroDimTop = 0.64f
    const val HeroDimBottom = 0.74f
    const val SweepDimTop = 0.66f
    const val SweepDimBottom = 0.70f
    /** The blurred copy the cards show through is darkened more than the screen (0.4.6), so text on glass keeps 4.5:1. */
    const val HeroCardDimTop = 0.70f
    const val HeroCardDimBottom = 0.78f
    const val SweepCardDimTop = 0.70f
    const val SweepCardDimBottom = 0.75f

    /** Behind text that has no card (0.4.6): how dark it is under the words, and how far and in how many steps it fades out. */
    const val TextScrimAlpha = 0.45f
    val TextScrimSpread = 20.dp
    const val TextScrimSteps = 8
}
