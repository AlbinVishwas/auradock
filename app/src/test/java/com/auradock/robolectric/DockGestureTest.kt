package com.auradock.robolectric

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.auradock.dock.DockActions
import com.auradock.dock.DockContent
import com.auradock.dock.DockTemplate
import com.auradock.dock.DockTouch
import com.auradock.dock.DockUiState
import com.auradock.dock.SplitUiState
import com.auradock.dock.menu.DockMenuController
import com.auradock.dock.menu.DockMenuLayer
import com.auradock.dock.menu.HintFlag
import com.auradock.dock.split.SplitStacks
import com.auradock.dock.split.WidgetKind
import com.auradock.ui.preview.PreviewData
import com.auradock.ui.theme.AuraDockTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Where a touch on the live dock goes: a tap does nothing, a long press opens the menu, a tap on a task circle only ticks it, and a vertical
 * swipe on a Split half changes that half without a menu. The real dock, menu controller and sheet, hosted in a landscape window.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w915dp-h412dp-land-xhdpi")
class DockGestureTest {
    @get:Rule val rule = createComposeRule()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val hints = object : HintFlag { override fun shown() = true; override fun markShown() = Unit }
    private val menu = DockMenuController(scope, MutableStateFlow(false), hints) { }
    private val toggled = mutableListOf<Pair<Long, Boolean>>()

    @After fun tearDown() = scope.cancel()

    private fun host(template: DockTemplate, state: DockUiState) {
        rule.setContent {
            AuraDockTheme {
                Box(Modifier.fillMaxSize()) {
                    DockContent(
                        template, state,
                        actions = DockActions(
                            touch = DockTouch { pos: Offset, width: Float -> menu.onLongPress(pos.x, width, template) },
                            onTaskToggle = { id, done -> toggled += id to done }
                        )
                    )
                    DockMenuLayer(menu)
                }
            }
        }
    }

    private val splitTasksThenFocus = PreviewData.dockFull.copy(
        split = SplitUiState(stacks = SplitStacks(left = listOf(WidgetKind.TASKS, WidgetKind.FOCUS), right = listOf(WidgetKind.MONTH)))
    )

    @Test
    fun `a tap on the dock opens nothing`() {
        host(DockTemplate.BOLD, PreviewData.dockFull)
        rule.onRoot().performTouchInput { click(center) }
        rule.waitForIdle()
        assertFalse(menu.menu.value.open)
        rule.onNodeWithText("Exit dock").assertDoesNotExist()
    }

    @Test
    fun `a long press opens the menu`() {
        host(DockTemplate.BOLD, PreviewData.dockFull)
        rule.onRoot().performTouchInput { longClick(center, durationMillis = 800) }
        rule.waitForIdle()
        assertTrue(menu.menu.value.open)
        rule.onNodeWithText("Exit dock").assertExists()
    }

    @Test
    fun `a tap on a task checkbox only ticks`() {
        host(DockTemplate.SPLIT, splitTasksThenFocus)
        rule.onNodeWithContentDescription("Mark Send the invoice as done").performClick()
        rule.waitForIdle()
        assertEquals(listOf(1L to true), toggled)
        assertFalse(menu.menu.value.open)
    }

    @Test
    fun `a long press on a task circle opens the menu and does not tick`() {
        host(DockTemplate.SPLIT, splitTasksThenFocus)
        rule.onNodeWithContentDescription("Mark Send the invoice as done").performTouchInput { longClick(center, durationMillis = 800) }
        rule.waitForIdle()
        assertTrue(toggled.isEmpty())
        assertTrue(menu.menu.value.open)
    }

    @Test
    fun `a long press on a Productivity task row opens the menu and does not tick`() {
        host(DockTemplate.PRODUCTIVITY, PreviewData.dockFull)
        rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.expectValue(
            androidx.compose.ui.semantics.SemanticsProperties.Role, androidx.compose.ui.semantics.Role.Checkbox
        ))[0].performTouchInput { longClick(center, durationMillis = 800) }
        rule.waitForIdle()
        assertTrue(toggled.isEmpty())
        assertTrue(menu.menu.value.open)
    }

    @Test
    fun `a tap on a Productivity task row ticks it and opens no menu`() {
        host(DockTemplate.PRODUCTIVITY, PreviewData.dockFull)
        rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.expectValue(
            androidx.compose.ui.semantics.SemanticsProperties.Role, androidx.compose.ui.semantics.Role.Checkbox
        ))[0].performClick()
        rule.waitForIdle()
        assertEquals(1, toggled.size)
        assertFalse(menu.menu.value.open)
    }

    @Test
    fun `a vertical swipe on Split changes the half and opens no menu`() {
        host(DockTemplate.SPLIT, splitTasksThenFocus)
        rule.onNodeWithText("Today").assertExists()
        rule.onRoot().performTouchInput {
            swipe(start = Offset(width * 0.25f, height * 0.75f), end = Offset(width * 0.25f, height * 0.2f), durationMillis = 300)
        }
        rule.waitForIdle()
        rule.onNodeWithText("Today").assertDoesNotExist()
        rule.onNodeWithText("Focus").assertExists()
        assertFalse(menu.menu.value.open)
        assertTrue(toggled.isEmpty())
    }

    @Test
    fun `the first-dock hint shows only while the state says so`() {
        val hint = MutableStateFlow(false)
        rule.setContent {
            AuraDockTheme {
                val shown by hint.collectAsState()
                DockContent(DockTemplate.BOLD, PreviewData.dockFull.copy(hint = shown))
            }
        }
        rule.onNodeWithText("Press and hold for options.").assertDoesNotExist()
        hint.value = true
        rule.waitForIdle()
        rule.onNodeWithText("Press and hold for options.").assertExists()
        hint.value = false
        rule.waitUntil(timeoutMillis = 3_000) {
            rule.onAllNodesWithText("Press and hold for options.").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun `the Undo focus confirmation shows in place of the session line and fades`() {
        val notice = MutableStateFlow(true)
        rule.setContent {
            AuraDockTheme {
                val shown by notice.collectAsState()
                DockContent(DockTemplate.BOLD, PreviewData.dockFull.copy(focusOffNotice = shown))
            }
        }
        rule.onNodeWithText("Focus off for this session").assertExists()
        notice.value = false
        rule.waitUntil(timeoutMillis = 3_000) {
            rule.onAllNodesWithText("Focus off for this session").fetchSemanticsNodes().isEmpty()
        }
    }
}
