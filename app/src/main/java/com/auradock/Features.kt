package com.auradock

/** Switches built into the app (not remote). A `var` so tests can switch one on. */
object Features {
    /** Morning intention, evening shutdown, the resume prompt and session history (0.4.4): hidden, their code kept. */
    @Volatile var FEATURE_RITUALS: Boolean = false

    /** The screensaver line under Home's date (off since 0.4.5): its status is in Settings, Dock, as "Screensaver test" with "Fix". */
    @Volatile var FEATURE_HOME_SCREENSAVER_NOTE: Boolean = false
}
