package com.auradock.dock.split

/**
 * What Split's smart widgets (Build 5) need from the dock's owner, kept together so [com.auradock.dock.DockActions] gains one field.
 * Everything defaults to "does nothing", so previews and tests need none of it.
 */
data class SplitActions(
    /** "Done" in the edit panel: saves one stack (widgets, its app widget id, Smart Rotate). A replaced app widget's id is freed by the saver. */
    val onStackEdit: (SplitSide, StackEdit) -> Unit = { _, _ -> },
    /** A manual swipe on a stack: Smart Rotate waits on it for 30 minutes from this time. */
    val onSmartPause: (SplitSide, Long) -> Unit = { _, _ -> },
    val launch: LaunchActions = LaunchActions(),
    val appWidgets: AppWidgetActions = AppWidgetActions()
)

/**
 * Other apps' widgets, as the dock sees them. [controller] lists and draws them; [live] says whether this dock can run them (the app dock;
 * the screensaver shows a placeholder); [adder] runs the bind and configure steps and is null where adding is not offered (the screensaver).
 */
data class AppWidgetActions(
    val controller: AppWidgetController? = null,
    val live: Boolean = false,
    val adder: AppWidgetAdder? = null,
    /** Frees an id the host holds (an add that was not saved). */
    val release: (Int) -> Unit = {}
) {
    val canAdd: Boolean get() = adder != null && controller != null
}
