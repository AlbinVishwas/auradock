package com.auradock.dock

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import com.auradock.ui.preview.PreviewData
import com.auradock.ui.preview.PreviewLandscape
import com.auradock.ui.preview.PreviewPortrait
import com.auradock.ui.theme.AuraDockTheme

// The dock is landscape-only, so every template has landscape previews. A portrait one is added too, to see how a template
// holds up if the window is ever the wrong way round (the dock normally rotates its content, see RotatedContent).

@PreviewLandscape @Composable private fun BoldFull() = AuraDockTheme { DockContent(DockTemplate.BOLD, PreviewData.dockFull) }
@PreviewLandscape @Composable private fun BoldEmpty() = AuraDockTheme { DockContent(DockTemplate.BOLD, PreviewData.dockEmpty) }
@PreviewPortrait @Composable private fun BoldPortrait() = AuraDockTheme { DockContent(DockTemplate.BOLD, PreviewData.dockFull) }

// StandBy Build 2 faces. "Full" has weather and an alarm 8 hours on; "Empty" has neither (no temperature, no alarm line).
private val withAlarm = PreviewData.dockFull.copy(nextAlarmMillis = PreviewData.dockFull.timeMillis + 8 * 3_600_000L)
@PreviewLandscape @Composable private fun DigitalFull() = AuraDockTheme { DockContent(DockTemplate.DIGITAL, withAlarm) }
@PreviewLandscape @Composable private fun DigitalEmpty() = AuraDockTheme { DockContent(DockTemplate.DIGITAL, PreviewData.dockEmpty) }
@PreviewLandscape @Composable private fun DigitalMint() =
    AuraDockTheme { DockContent(DockTemplate.DIGITAL, withAlarm.copy(accents = FaceAccents.all(com.auradock.ui.theme.BoldPalette.Mint))) }
@PreviewLandscape @Composable private fun AnalogFull() = AuraDockTheme { DockContent(DockTemplate.ANALOG, withAlarm) }
@PreviewLandscape @Composable private fun AnalogEmpty() = AuraDockTheme { DockContent(DockTemplate.ANALOG, PreviewData.dockEmpty) }
@PreviewLandscape @Composable private fun SolarFull() = AuraDockTheme { DockContent(DockTemplate.SOLAR, withAlarm) }
@PreviewLandscape @Composable private fun SolarEmpty() = AuraDockTheme { DockContent(DockTemplate.SOLAR, PreviewData.dockEmpty) }

@PreviewLandscape @Composable private fun ClassicFull() = AuraDockTheme { DockContent(DockTemplate.CLASSIC, PreviewData.dockFull) }
@PreviewLandscape @Composable private fun ClassicEmpty() = AuraDockTheme { DockContent(DockTemplate.CLASSIC, PreviewData.dockEmpty) }

@PreviewLandscape @Composable private fun FocusFull() = AuraDockTheme { DockContent(DockTemplate.FOCUS, PreviewData.dockFull) }
@PreviewLandscape @Composable private fun FocusEmpty() = AuraDockTheme { DockContent(DockTemplate.FOCUS, PreviewData.dockEmpty) }

/** The Split dock with the Tasks widget on one side, and one task just ticked. */
@PreviewLandscape
@Composable
private fun SplitTasks() = AuraDockTheme {
    DockContent(
        DockTemplate.SPLIT,
        PreviewData.dockFull.copy(
            tasks = PreviewData.tasks.map { if (it.id == 2L) it.copy(done = true, completedAt = PreviewData.dockFull.timeMillis) else it },
            split = SplitUiState(stacks = com.auradock.dock.split.SplitStacks(left = listOf(com.auradock.dock.split.WidgetKind.TASKS), right = listOf(com.auradock.dock.split.WidgetKind.DIGITAL)))
        ),
        settlingOverride = setOf(2L)
    )
}

@PreviewPortrait @Composable private fun ClassicPortrait() = AuraDockTheme { DockContent(DockTemplate.CLASSIC, PreviewData.dockFull) }

// The focus session line: a session 25 minutes in, on the templates that carry it, and a fresh one (nothing filled yet).
private val inSession = PreviewData.dockFull.copy(session = SessionSnapshot(startedAt = PreviewData.dockFull.timeMillis - 25 * 60_000L))
@PreviewLandscape @Composable private fun BoldSession() = AuraDockTheme { DockContent(DockTemplate.BOLD, inSession) }
@PreviewLandscape @Composable private fun ClassicSession() = AuraDockTheme { DockContent(DockTemplate.CLASSIC, inSession) }
@PreviewLandscape @Composable private fun BoldSessionJustStarted() = AuraDockTheme {
    DockContent(DockTemplate.BOLD, PreviewData.dockFull.copy(session = SessionSnapshot(startedAt = PreviewData.dockFull.timeMillis)))
}

// "Held for you": counts with and without a notification line, and the quiet session that shows nothing.
private val heldSession = SessionSnapshot(startedAt = PreviewData.dockFull.timeMillis - 40 * 60_000L, held = 6, through = 2)
@PreviewLandscape @Composable private fun BoldHeld() = AuraDockTheme { DockContent(DockTemplate.BOLD, PreviewData.dockFull.copy(session = heldSession)) }
@PreviewLandscape @Composable private fun ClassicHeld() = AuraDockTheme { DockContent(DockTemplate.CLASSIC, PreviewData.dockFull.copy(session = heldSession)) }
@PreviewLandscape @Composable private fun BoldQuietSession() = AuraDockTheme {
    DockContent(DockTemplate.BOLD, PreviewData.dockFull.copy(session = heldSession.copy(held = 0, through = 0)))
}

// The quiet lines under the clock: the morning intention open and done, and the morning question.
private val withIntention = PreviewData.dockFull.copy(lines = com.auradock.dock.lines.DockLines(intention = com.auradock.intention.IntentionLine("Ship the invoice to Meera", done = false)))
private val withIntentionDone = PreviewData.dockFull.copy(lines = com.auradock.dock.lines.DockLines(intention = com.auradock.intention.IntentionLine("Ship the invoice to Meera", done = true)))
@PreviewLandscape @Composable private fun BoldIntention() = AuraDockTheme { DockContent(DockTemplate.BOLD, withIntention) }
@PreviewLandscape @Composable private fun BoldIntentionDone() = AuraDockTheme { DockContent(DockTemplate.BOLD, withIntentionDone) }
@PreviewLandscape @Composable private fun ClassicIntention() = AuraDockTheme { DockContent(DockTemplate.CLASSIC, withIntention) }
@PreviewLandscape @Composable private fun FocusIntention() = AuraDockTheme { DockContent(DockTemplate.FOCUS, withIntention) }
@PreviewLandscape @Composable private fun IntentionQuestion() = AuraDockTheme { DockContent(DockTemplate.BOLD, PreviewData.dockFull.copy(intentionPrompt = "")) }
@PreviewLandscape @Composable private fun IntentionQuestionSuggested() = AuraDockTheme { DockContent(DockTemplate.BOLD, PreviewData.dockFull.copy(intentionPrompt = "Draft the Q1 plan")) }

// The next-meeting line: counting down at 8 minutes, pulsing at 2, and stacked over the intention.
private fun withMeeting(minutes: Int, intention: Boolean = true) = PreviewData.dockFull.copy(
    lines = com.auradock.dock.lines.DockLines(
        meeting = com.auradock.data.MeetingCountdown("Design review with Meera", minutes),
        intention = if (intention) com.auradock.intention.IntentionLine("Ship the invoice to Meera", done = false) else null
    )
)
@PreviewLandscape @Composable private fun BoldMeeting() = AuraDockTheme { DockContent(DockTemplate.BOLD, withMeeting(8)) }
@PreviewLandscape @Composable private fun BoldMeetingPulsing() = AuraDockTheme { DockContent(DockTemplate.BOLD, withMeeting(2)) }
@PreviewLandscape @Composable private fun ClassicMeeting() = AuraDockTheme { DockContent(DockTemplate.CLASSIC, withMeeting(8)) }
@PreviewLandscape @Composable private fun FocusMeeting() = AuraDockTheme { DockContent(DockTemplate.FOCUS, withMeeting(8)) }

// "Resume: <task>" as the first line, with a meeting and the intention below it (the busiest the stack gets).
@PreviewLandscape @Composable private fun BoldPickUp() = AuraDockTheme {
    DockContent(DockTemplate.BOLD, PreviewData.dockFull.copy(lines = com.auradock.dock.lines.DockLines(resume = "Ship the invoice to Meera")))
}
@PreviewLandscape @Composable private fun ClassicPickUpStacked() = AuraDockTheme {
    DockContent(
        DockTemplate.CLASSIC,
        PreviewData.dockFull.copy(
            lines = com.auradock.dock.lines.DockLines(
                resume = "Ship the invoice to Meera",
                meeting = com.auradock.data.MeetingCountdown("Design review", 6),
                intention = com.auradock.intention.IntentionLine("Ship the invoice to Meera", false)
            )
        )
    )
}

// The first-dock hint, and edit mode over the dock. Edit mode is drawn settled (startSettled) so a static preview is not blank.
@PreviewLandscape @Composable private fun BoldHint() = AuraDockTheme { DockContent(DockTemplate.BOLD, PreviewData.dockFull.copy(hint = true)) }

// The confirmation after End focus.
@PreviewLandscape @Composable private fun BoldFocusOff() = AuraDockTheme { DockContent(DockTemplate.BOLD, PreviewData.dockFull.copy(focusOffNotice = true)) }

private val splitFocusMenu = com.auradock.dock.menu.DockMenuState(
    open = true,
    actions = com.auradock.dock.menu.dockMenuActions(focusOn = true, template = DockTemplate.SPLIT, splitEditing = false),
    template = DockTemplate.SPLIT
)
private val boldMenu = com.auradock.dock.menu.DockMenuState(
    open = true,
    actions = com.auradock.dock.menu.dockMenuActions(focusOn = false, template = DockTemplate.BOLD, splitEditing = false),
    template = DockTemplate.BOLD
)

@Composable
private fun MenuOver(template: DockTemplate, menu: com.auradock.dock.menu.DockMenuState) {
    androidx.compose.foundation.layout.Box {
        com.auradock.dock.menu.DockEditFrame(open = { true }, startSettled = true) { DockContent(template, PreviewData.dockFull) }
        com.auradock.dock.menu.DockEditOverlay(
            state = menu, onAction = {}, onDone = {}, onTouched = {}, onGone = {},
            startSettled = true, onVoice = {}
        )
    }
}

/** Edit mode on the Widgets page with Focus on: Cancel and Done above, "SPLIT", and the actions End Focus and Edit widgets. */
@PreviewLandscape @Composable private fun DockMenuThreeActions() = AuraDockTheme { MenuOver(DockTemplate.SPLIT, splitFocusMenu) }

/** Edit mode on Bold with Focus off: Cancel and Done, "BOLD" and nothing under the card (no colour dots since 0.5.0). */
@PreviewLandscape @Composable private fun DockMenuExitOnly() = AuraDockTheme { MenuOver(DockTemplate.BOLD, boldMenu) }

/** Edit mode with the phone's assistant available (Build 8): the round mic button just left of Done. */
@PreviewLandscape @Composable private fun DockMenuWithMic() = AuraDockTheme { MenuOver(DockTemplate.BOLD, boldMenu.copy(voice = true)) }

/** The orb shown while the assistant listens (Build 8): 64 dp at the bottom centre of the dock. */
@PreviewLandscape @Composable private fun DockVoiceOrb() = AuraDockTheme {
    androidx.compose.foundation.layout.Box {
        DockContent(DockTemplate.BOLD, PreviewData.dockFull)
        com.auradock.dock.menu.VoiceOrb(visible = true)
    }
}

/** Edit mode on Analog (StandBy Build 2): the same eleven dots, here for Analog's own accent (its second hand). */
@PreviewLandscape @Composable private fun DockMenuAnalog() = AuraDockTheme {
    MenuOver(DockTemplate.ANALOG, boldMenu.copy(actions = com.auradock.dock.menu.dockMenuActions(focusOn = false, template = DockTemplate.ANALOG, splitEditing = false), template = DockTemplate.ANALOG))
}

/** Edit mode in the screensaver when the phone is held upright: the whole dock and its controls turned together. */
@PreviewPortrait @Composable private fun DockMenuRotated() = AuraDockTheme {
    RotatedContent(90) { MenuOver(DockTemplate.SPLIT, splitFocusMenu) }
}

/** The control group a tap on the dock shows (0.5.0): Exit dock and Timer, clear of the bottom edge. With a timer on, "Show timer". */
@PreviewLandscape @Composable private fun DockControlsShown() = AuraDockTheme {
    androidx.compose.foundation.layout.Box {
        DockContent(DockTemplate.BOLD, PreviewData.dockFull)
        com.auradock.dock.menu.DockControls(visible = true, timerRunning = false, onExit = {}, onTimer = {}, onTouched = {})
    }
}

@PreviewLandscape @Composable private fun DockControlsTimerOn() = AuraDockTheme {
    androidx.compose.foundation.layout.Box {
        DockContent(DockTemplate.BOLD, PreviewData.dockFull)
        com.auradock.dock.menu.DockControls(visible = true, timerRunning = true, onExit = {}, onTimer = {}, onTouched = {})
    }
}

/** The quick timer sheet on the dock: 25 min was used last, so it is first. */
@PreviewLandscape @Composable private fun DockQuickTimer() = AuraDockTheme {
    androidx.compose.foundation.layout.Box {
        DockContent(DockTemplate.BOLD, PreviewData.dockFull)
        com.auradock.ui.screens.dashboard.QuickTimerSheet(last = 25, inexact = false, onStart = {}, onDismiss = {}, maxWidth = com.auradock.ui.theme.AuraDockSizes.pageMaxWidth)
    }
}
