package com.auradock.dock.menu

import com.auradock.dock.DockTemplate
import com.auradock.dock.split.SplitSide

/** What the long-press menu on the dock offers. */
enum class DockMenuAction { EXIT, START_FOCUS, UNDO_FOCUS, EDIT_WIDGETS }

/**
 * The pills, in order, for a menu opening now: Exit dock always first; End focus only while Focus is on; Start focus only while it is
 * off and the choice is "Ask" ([canStartFocus]); Edit widgets only on the Split
 * dock and only when its edit mode is not already open.
 */
fun dockMenuActions(focusOn: Boolean, template: DockTemplate, splitEditing: Boolean, canStartFocus: Boolean = false): List<DockMenuAction> = buildList {
    add(DockMenuAction.EXIT)
    if (!focusOn && canStartFocus) add(DockMenuAction.START_FOCUS)
    if (focusOn) add(DockMenuAction.UNDO_FOCUS)
    if (template == DockTemplate.SPLIT && !splitEditing) add(DockMenuAction.EDIT_WIDGETS)
}

/** The half a long press at [x] in a dock [width] wide is on (the dock's own landscape coordinates). */
fun sideAt(x: Float, width: Float): SplitSide = if (x < width / 2f) SplitSide.LEFT else SplitSide.RIGHT

/** The one-time "Touch and hold for options." hint may count down only when nothing else is on screen and it was never shown. */
fun hintMayStart(alreadyShown: Boolean, dockShowing: Boolean, promptShowing: Boolean, stripShowing: Boolean, menuOpen: Boolean): Boolean =
    !alreadyShown && dockShowing && !promptShowing && !stripShowing && !menuOpen

/** Whether the first-dock hint was already shown (a preferences flag in the app; a fake in tests). */
interface HintFlag {
    fun shown(): Boolean
    fun markShown()
}
