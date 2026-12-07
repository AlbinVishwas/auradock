package com.auradock.dock

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * True where many small docks are drawn at once (the Templates grid): faces draw one still picture, with no per-frame work (Analog's sweeping
 * second hand) and no opening fade (Solar's sky). The dock itself never sets it.
 */
val LocalStillDock = staticCompositionLocalOf { false }

/** True inside any picture of the dock in the app (Home, Templates, the detail page, onboarding). The dock itself never sets it. */
val LocalDockPreview = staticCompositionLocalOf { false }
