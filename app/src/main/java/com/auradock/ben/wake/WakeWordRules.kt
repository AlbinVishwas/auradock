package com.auradock.ben.wake

/** One screen that can show the dock: the app's own, or the screensaver. */
data class WakeHost(val dockShowing: Boolean, val benOpen: Boolean)

/**
 * When the phone may listen for "Hey Ben" (0.5.0). Every condition has to hold, and none is ever skipped:
 *  - the user turned it on (off by default),
 *  - the microphone is allowed and the speech files are there,
 *  - a dock is on screen (the app's or the screensaver), and
 *  - Ben's sheet is not open (he is listening or answering already, and the mic is his).
 * Anywhere else the mic is not touched at all.
 */
object WakeWordRules {
    fun shouldListen(setting: Boolean, micAllowed: Boolean, modelReady: Boolean, hosts: Collection<WakeHost>): Boolean =
        setting && micAllowed && modelReady && hosts.any { it.dockShowing && !it.benOpen } && hosts.none { it.benOpen }
}
