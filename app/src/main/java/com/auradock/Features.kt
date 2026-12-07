package com.auradock

/** Switches built into the app (not remote). A `var` so tests can switch one on. */
object Features {
    /** Morning intention, evening shutdown, the resume prompt and session history (0.4.4): hidden, their code kept. */
    @Volatile var FEATURE_RITUALS: Boolean = false
}
