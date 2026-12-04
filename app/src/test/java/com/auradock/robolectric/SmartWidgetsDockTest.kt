package com.auradock.robolectric

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.auradock.data.CalendarEvent
import com.auradock.dock.DockActions
import com.auradock.dock.DockContent
import com.auradock.dock.DockTemplate
import com.auradock.dock.DockUiState
import com.auradock.dock.SplitUiState
import com.auradock.dock.split.LaunchActions
import com.auradock.dock.split.LaunchPill
import com.auradock.dock.split.LaunchTarget
import com.auradock.dock.split.SplitActions
import com.auradock.dock.split.SplitSide
import com.auradock.dock.split.SplitStacks
import com.auradock.dock.split.WidgetKind
import com.auradock.ui.theme.AuraDockSplit
import com.auradock.ui.theme.AuraDockTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Smart Rotate and the launch confirm on the Split dock (Build 5), driven with a manual clock. xhdpi, so 2 px per dp.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w915dp-h412dp-land-xhdpi")
class SmartWidgetsDockTest {
    @get:Rule val rule = createComposeRule()

    private val zone = ZoneId.systemDefault()
    private fun at(hour: Int, minute: Int = 0): Long = LocalDateTime.of(2026, 12, 5, hour, minute).atZone(zone).toInstant().toEpochMilli()
    private val min = 60_000L

    private fun host(state: DockUiState, actions: DockActions = DockActions()) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            AuraDockTheme { Box(Modifier.fillMaxSize()) { DockContent(DockTemplate.SPLIT, state, actions = actions) } }
        }
        rule.mainClock.advanceTimeBy(100)
    }

    private fun settle(ms: Long = 4_000) = rule.mainClock.advanceTimeBy(ms)

    private fun stacks(kinds: List<WidgetKind>, smart: Boolean = true) =
        SplitStacks(left = kinds, right = listOf(WidgetKind.MONTH), smartLeft = smart)

    private fun showing(label: String) = rule.onAllNodes(hasText(label)).fetchSemanticsNodes().isNotEmpty()

    // ── Smart Rotate ────────────────────────────────────────────────────────────────────────────────────────────────

    @Test fun `with Smart Rotate on, the morning brings Weather and the stack animates to it`() {
        host(DockUiState(timeMillis = at(8), split = SplitUiState(stacks = stacks(listOf(WidgetKind.DIAL, WidgetKind.WEATHER)))))
        // Part way through the spring both widgets are on screen: the rotate is the card motion of a swipe, not a cut.
        rule.mainClock.advanceTimeBy(150)
        assertTrue(showing("Weather"))
        settle()
        assertTrue(showing("Weather"))
    }

    @Test fun `with Smart Rotate off, the stack stays where it is`() {
        host(DockUiState(timeMillis = at(8), split = SplitUiState(stacks = stacks(listOf(WidgetKind.DIAL, WidgetKind.WEATHER), smart = false))))
        settle()
        assertFalse(showing("Weather"))
    }

    @Test fun `when no rule applies the stack stays where it is`() {
        host(DockUiState(timeMillis = at(13), split = SplitUiState(stacks = stacks(listOf(WidgetKind.DIAL, WidgetKind.WEATHER)))))
        settle()
        assertFalse(showing("Weather"))
    }

    @Test fun `a swipe in the last half hour holds rotation back, and it resumes after`() {
        val paused = DockUiState(timeMillis = at(8), split = SplitUiState(stacks = stacks(listOf(WidgetKind.DIAL, WidgetKind.WEATHER)), smartPausedAt = mapOf(SplitSide.LEFT to at(8) - 10 * min)))
        host(paused)
        settle()
        assertFalse(showing("Weather"))
    }

    @Test fun `a pause older than thirty minutes no longer holds`() {
        host(DockUiState(timeMillis = at(8), split = SplitUiState(stacks = stacks(listOf(WidgetKind.DIAL, WidgetKind.WEATHER)), smartPausedAt = mapOf(SplitSide.LEFT to at(8) - 31 * min))))
        settle()
        assertTrue(showing("Weather"))
    }

    @Test fun `the other stack's pause does not hold this one`() {
        host(DockUiState(timeMillis = at(8), split = SplitUiState(stacks = stacks(listOf(WidgetKind.DIAL, WidgetKind.WEATHER)), smartPausedAt = mapOf(SplitSide.RIGHT to at(8)))))
        settle()
        assertTrue(showing("Weather"))
    }

    @Test fun `a manual swipe moves on, tells the owner, and rotation leaves the stack alone`() {
        val now = at(13)
        val pauses = mutableListOf<Pair<SplitSide, Long>>()
        val state = DockUiState(
            timeMillis = now, events = listOf(CalendarEvent("Standup", now + 5 * min)),
            split = SplitUiState(stacks = stacks(listOf(WidgetKind.DIAL, WidgetKind.UP_NEXT, WidgetKind.FOCUS)))
        )
        host(state, DockActions(split = SplitActions(onSmartPause = { side, at -> pauses += side to at })))
        settle()
        assertTrue(showing("UP NEXT")) // an event in five minutes: Up next came forward
        rule.mainClock.autoAdvance = true
        rule.onRoot().performTouchInput {
            val x = width * 0.25f
            val y = height * 0.8f
            swipe(start = Offset(x, y), end = Offset(x, y - AuraDockSplit.Pitch.value * 2f * 0.6f), durationMillis = 300)
        }
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        settle()
        assertFalse(showing("UP NEXT")) // the swipe went on to the next widget, and rotation did not pull it back
        assertEquals(listOf(SplitSide.LEFT), pauses.map { it.first })
        assertEquals(now, pauses.single().second)
    }

    // ── launch confirm ──────────────────────────────────────────────────────────────────────────────────────────────

    private val calendar = LaunchTarget("com.example.calendar")

    private fun launchDock(kinds: List<WidgetKind>, resolved: MutableList<WidgetKind>, opened: MutableList<LaunchTarget>) {
        val now = at(13)
        val state = DockUiState(timeMillis = now, events = listOf(CalendarEvent("Standup", now + 40 * min)), split = SplitUiState(stacks = stacks(kinds, smart = false)))
        host(state, DockActions(split = SplitActions(launch = LaunchActions(resolve = { kind, _ -> resolved += kind; calendar }, open = { opened += it }))))
    }

    @Test fun `tapping Up next shows the Open pill, which goes after three seconds`() {
        val resolved = mutableListOf<WidgetKind>()
        launchDock(listOf(WidgetKind.UP_NEXT, WidgetKind.DIAL), resolved, mutableListOf())
        assertFalse(showing("Open"))
        rule.onNodeWithText("UP NEXT").performClick()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(300)
        assertTrue(showing("Open"))
        assertEquals(listOf(WidgetKind.UP_NEXT), resolved)
        rule.mainClock.advanceTimeBy(2_500) // 2.8 s in: still there
        assertTrue(showing("Open"))
        rule.mainClock.advanceTimeBy(700) // 3.5 s in: faded out
        assertFalse(showing("Open"))
    }

    @Test fun `tapping the pill opens the app`() {
        val opened = mutableListOf<LaunchTarget>()
        launchDock(listOf(WidgetKind.UP_NEXT, WidgetKind.DIAL), mutableListOf(), opened)
        rule.onNodeWithText("UP NEXT").performClick()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(300)
        assertTrue(opened.isEmpty()) // the first tap only asks
        rule.onNodeWithText("Open").performClick()
        rule.waitForIdle()
        assertEquals(listOf(calendar), opened)
        rule.mainClock.advanceTimeBy(300)
        assertFalse(showing("Open")) // and the pill is gone
    }

    @Test fun `a widget that opens nothing shows no pill`() {
        val resolved = mutableListOf<WidgetKind>()
        launchDock(listOf(WidgetKind.WEATHER, WidgetKind.DIAL), resolved, mutableListOf())
        rule.onNodeWithText("Weather").performClick()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(300)
        assertFalse(showing("Open"))
        assertTrue(resolved.isEmpty())
    }

    @Test fun `when there is no app to open, there is no pill`() {
        val now = at(13)
        val state = DockUiState(timeMillis = now, events = listOf(CalendarEvent("Standup", now + 40 * min)), split = SplitUiState(stacks = stacks(listOf(WidgetKind.UP_NEXT, WidgetKind.DIAL), smart = false)))
        host(state) // the default launch actions resolve nothing
        rule.onNodeWithText("UP NEXT").performClick()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(300)
        assertFalse(showing("Open"))
    }

    @Test fun `the pill on its own scales in, stays, fades out and reports it is gone`() {
        var gone = false
        var opened = 0
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val shown = remember { mutableStateOf(true) }
            AuraDockTheme {
                if (shown.value) LaunchPill(calendar, onOpen = { opened++ }, onGone = { gone = true; shown.value = false })
            }
        }
        rule.mainClock.advanceTimeBy(200)
        assertTrue(showing("Open"))
        rule.mainClock.advanceTimeBy(2_700) // 2.9 s
        assertTrue(showing("Open"))
        assertFalse(gone)
        rule.mainClock.advanceTimeBy(400) // 3.3 s: the 200 ms fade has finished
        assertTrue(gone)
        assertFalse(showing("Open"))
        assertEquals(0, opened)
    }
}
