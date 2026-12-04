package com.auradock.robolectric

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.auradock.dock.DockActions
import com.auradock.dock.DockContent
import com.auradock.dock.DockTemplate
import com.auradock.dock.DockUiState
import com.auradock.dock.SplitUiState
import com.auradock.dock.split.SplitStacks
import com.auradock.dock.split.WidgetKind
import com.auradock.ui.preview.PreviewData
import com.auradock.ui.theme.AuraDockSplit
import com.auradock.ui.theme.AuraDockTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Where a released drag on a Split stack goes (B4): the shared commit rule (a drag past 30% of the pitch, or a flick faster than the flick speed,
 * goes on; anything else goes back), then the page spring settles it. Robolectric's swipe duration sets the release speed. xhdpi, so 2 px per dp.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w915dp-h412dp-land-xhdpi")
class SplitStackReleaseTest {
    @get:Rule val rule = createComposeRule()

    private fun host(left: List<WidgetKind>) {
        val state: DockUiState = PreviewData.dockFull.copy(split = SplitUiState(stacks = SplitStacks(left = left, right = listOf(WidgetKind.MONTH))))
        rule.setContent {
            AuraDockTheme { Box(Modifier.fillMaxSize()) { DockContent(DockTemplate.SPLIT, state, actions = DockActions()) } }
        }
    }

    private val pitchPx get() = AuraDockSplit.Pitch.value * 2f

    /** Drags the left half up by [pitchShare] of one pitch over [millis]. */
    private fun dragUp(pitchShare: Float, millis: Long) {
        rule.onRoot().performTouchInput {
            val x = width * 0.25f
            val y = height * 0.8f
            swipe(start = Offset(x, y), end = Offset(x, y - pitchPx * pitchShare), durationMillis = millis)
        }
        rule.waitForIdle()
    }

    private val tasksThenFocus = listOf(WidgetKind.TASKS, WidgetKind.FOCUS)

    @Test
    fun `a short fast flick changes the widget`() {
        host(tasksThenFocus)
        rule.onNodeWithText("TODAY").assertExists()
        dragUp(pitchShare = 0.25f, millis = 60)
        rule.onNodeWithText("TODAY").assertDoesNotExist()
        rule.onNodeWithText("FOCUS").assertExists()
    }

    @Test
    fun `a slow short drag goes back`() {
        host(tasksThenFocus)
        dragUp(pitchShare = 0.25f, millis = 1500)
        rule.onNodeWithText("TODAY").assertExists()
        rule.onNodeWithText("FOCUS").assertDoesNotExist()
    }

    @Test
    fun `a slow long drag changes the widget`() {
        host(tasksThenFocus)
        dragUp(pitchShare = 0.5f, millis = 800)
        rule.onNodeWithText("TODAY").assertDoesNotExist()
        rule.onNodeWithText("FOCUS").assertExists()
    }

    @Test
    fun `a flick on a stack with one widget stays`() {
        host(listOf(WidgetKind.TASKS))
        dragUp(pitchShare = 0.8f, millis = 40)
        rule.onNodeWithText("TODAY").assertExists()
    }
}
