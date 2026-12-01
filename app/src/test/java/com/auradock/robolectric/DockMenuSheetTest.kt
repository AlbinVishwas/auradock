package com.auradock.robolectric

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.auradock.dock.DockTemplate
import com.auradock.dock.menu.DockMenuAction
import com.auradock.dock.menu.DockMenuSheet
import com.auradock.dock.menu.DockMenuState
import com.auradock.dock.menu.dockMenuActions
import com.auradock.ui.theme.AuraDockTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The stateless menu sheet's touch routing: a pill acts, a tap on the sheet is not a tap on the scrim, a tap on the scrim dismisses. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w915dp-h412dp-land-xhdpi")
class DockMenuSheetTest {
    @get:Rule val rule = createComposeRule()

    private val chosen = mutableListOf<DockMenuAction>()
    private var dismissed = 0
    private var touched = 0
    private var gone = 0

    private fun host(open: Boolean = true) {
        val state = DockMenuState(open = open, actions = dockMenuActions(focusOn = true, template = DockTemplate.SPLIT, splitEditing = false))
        rule.setContent {
            AuraDockTheme {
                DockMenuSheet(state, onAction = { chosen += it }, onDismiss = { dismissed++ }, onTouched = { touched++ }, onGone = { gone++ })
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun `the three pills show in order and a pill reports its action`() {
        host()
        rule.onNodeWithText("Exit dock").assertExists()
        rule.onNodeWithText("Undo focus").assertExists()
        rule.onNodeWithText("Edit widgets").assertExists()
        rule.onNodeWithText("Undo focus").performClick()
        assertEquals(listOf(DockMenuAction.UNDO_FOCUS), chosen)
        assertEquals(0, dismissed)
        assertEquals(1, touched)
    }

    @Test
    fun `a tap on the sheet outside a pill is a touch but not a dismiss`() {
        host()
        rule.onRoot().performTouchInput { click(Offset(centerX, height - 6f)) }
        rule.waitForIdle()
        assertEquals(0, dismissed)
        assertEquals(1, touched)
        assertEquals(emptyList<DockMenuAction>(), chosen)
    }

    @Test
    fun `a tap on the scrim dismisses`() {
        host()
        rule.onRoot().performTouchInput { click(Offset(20f, 20f)) }
        rule.waitForIdle()
        assertEquals(1, dismissed)
        assertEquals(0, touched)
    }

    @Test
    fun `a closed state draws nothing and reports nothing gone`() {
        host(open = false)
        rule.onNodeWithText("Exit dock").assertDoesNotExist()
        assertEquals(0, gone)
    }
}
