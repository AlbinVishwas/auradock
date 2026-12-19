package com.auradock.dock.menu

import com.auradock.dock.DockTemplate
import com.auradock.dock.menu.DockMenuAction.EDIT_WIDGETS
import com.auradock.dock.menu.DockMenuAction.EXIT
import com.auradock.dock.menu.DockMenuAction.UNDO_FOCUS
import com.auradock.dock.split.SplitSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DockMenuRulesTest {
    @Test fun `exit is not in the menu any more, it moved to the control group a tap shows`() {
        for (template in DockTemplate.entries) for (focus in listOf(true, false)) for (editing in listOf(true, false)) {
            assertFalse(EXIT in dockMenuActions(focus, template, editing))
        }
    }

    @Test fun `undo focus only while focus is on`() {
        assertEquals(listOf(UNDO_FOCUS), dockMenuActions(focusOn = true, template = DockTemplate.BOLD, splitEditing = false))
        assertEquals(emptyList<DockMenuAction>(), dockMenuActions(focusOn = false, template = DockTemplate.BOLD, splitEditing = false))
    }

    @Test fun `edit widgets only on Split and not while editing`() {
        assertEquals(listOf(UNDO_FOCUS, EDIT_WIDGETS), dockMenuActions(true, DockTemplate.SPLIT, splitEditing = false))
        assertEquals(listOf(UNDO_FOCUS), dockMenuActions(true, DockTemplate.SPLIT, splitEditing = true))
        for (template in DockTemplate.entries - DockTemplate.SPLIT) assertFalse(EDIT_WIDGETS in dockMenuActions(true, template, false))
    }

    @Test fun `with nothing to offer the menu has no actions`() {
        assertEquals(emptyList<DockMenuAction>(), dockMenuActions(false, DockTemplate.FOCUS, false))
    }

    @Test fun `the half is chosen by the press position`() {
        assertEquals(SplitSide.LEFT, sideAt(0f, 1000f))
        assertEquals(SplitSide.LEFT, sideAt(499f, 1000f))
        assertEquals(SplitSide.RIGHT, sideAt(500f, 1000f))
        assertEquals(SplitSide.RIGHT, sideAt(999f, 1000f))
    }

    @Test fun `the hint may start only when nothing else is on screen and it was never shown`() {
        assertTrue(hintMayStart(alreadyShown = false, dockShowing = true, promptShowing = false, stripShowing = false, menuOpen = false))
        assertFalse(hintMayStart(true, true, false, false, false))
        assertFalse(hintMayStart(false, false, false, false, false))
        assertFalse(hintMayStart(false, true, true, false, false))
        assertFalse(hintMayStart(false, true, false, true, false))
        assertFalse(hintMayStart(false, true, false, false, true))
    }
}
