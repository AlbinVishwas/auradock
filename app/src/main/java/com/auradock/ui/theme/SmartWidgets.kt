package com.auradock.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Build 5 (smart widgets): Smart Rotate, the launch confirm pill and other apps' widgets. Kept in one file so the numbers sit together
 * (STANDBY_BUILDS, "Build 5"); the rest of the motion tokens are in [AuraDockMotion].
 */
object AuraDockSmart {
    /** A rotate is the manual swipe's card motion, slower: a spring, damping 1, stiffness 200 (the swipe's [AuraDockMotion.PageStiffness] is 400). */
    const val RotateStiffness = 200f
    fun <T> rotateSpring(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = RotateStiffness)

    /** An event this close (or closer) puts Up next first. */
    const val EventWithinMinutes = 15

    /** Before this hour (local, 24 h clock) Weather is the morning widget. */
    const val MorningUntilHour = 10

    /** From this hour unfinished tasks bring Tasks forward. */
    const val EveningFromHour = 18

    /** A manual swipe pauses rotation on that stack for this long: 30 minutes. */
    const val PauseMillis = 30 * 60_000L

    /** The "Smart" mark next to a stack's dots. */
    val MarkStyle = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 9.sp, letterSpacing = 1.2.sp)

    /** The Smart Rotate switch in Split's edit panel. */
    val SwitchWidth: Dp = 36.dp
    val SwitchHeight: Dp = 22.dp
    val SwitchKnob: Dp = 16.dp
    val SwitchPad: Dp = 3.dp
}

/** Launch confirm: the small "Open" pill over a widget that opens an app. */
object AuraDockLaunchPill {
    /** It stays this long (3 s) unless it is tapped. */
    const val Shown = 3000

    /** It scales from this to 1 while it fades in, over [AuraDockMotion.PickerIn]. */
    const val ScaleFrom = 0.9f

    /** It fades out in this long (ms). */
    const val FadeOut = 200

    val Height: Dp = 44.dp
    val Icon: Dp = 28.dp
    val IconGlyph: Dp = 18.dp
    val Inset: Dp = 18.dp
    val PaddingStart: Dp = 8.dp
    val PaddingEnd: Dp = 18.dp
    val IconGap: Dp = 10.dp
    val Label = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
}

/** Other apps' widgets on the dock: they sit in a card with the dock's 28 dp corner ([AuraDockRadii.dockCard]) on black. */
object AuraDockAppWidget {
    /** The placeholder text (screensaver, or a widget that is gone) sits this far in from the card's edge. */
    val PlaceholderInset: Dp = 28.dp
    val PlaceholderStyle = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 26.sp)
    val PlaceholderIcon: Dp = 40.dp

    /** The Add widget sheet's "Apps" row: a tile is as wide as a built-in widget's tile, with this gap between. */
    val TileGap: Dp = 8.dp
    val TileGlyph: Dp = 28.dp
    val NoteStyle = TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp)

    /** An app widget is asked to lay out in a card this size (the half: 405 x 364). */
    val CardWidth: Dp get() = AuraDockSplit.HalfWidth
    val CardHeight: Dp get() = AuraDockSplit.HalfHeight
}
