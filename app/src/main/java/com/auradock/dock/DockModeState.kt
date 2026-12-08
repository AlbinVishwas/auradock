package com.auradock.dock

/**
 * Whether the in-app dock is on screen. Only "Dock now" opens it ([manual]); the screensaver ([DockDreamService]) is a separate
 * window that Android starts by itself when the phone is charging and the screen times out. A touch (or Back) closes the dock.
 */
data class DockModeState(val manual: Boolean = false) {
    val visible: Boolean get() = manual

    fun enterManual(): DockModeState = copy(manual = true)

    fun dismiss(): DockModeState = copy(manual = false)
}
