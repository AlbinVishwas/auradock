package com.auradock.ben

/** Debug builds only: a stand-in for Gemini that the debug receiver can set, to try Ben's sheet and cards on the emulator without a network or App Check. Never set in release (BuildConfig.DEBUG is checked where it is read). */
object BenDebug {
    @Volatile var brain: BenBrain? = null
}
