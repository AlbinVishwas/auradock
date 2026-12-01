package com.auradock.dock

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput

/**
 * What touching the dock itself does, the same in the app and in the screensaver: a long press opens the dock menu; a tap does nothing
 * (controls on the dock, such as task circles and Now playing, take their own taps). [onLongPress] gets where the press was and how wide
 * the dock is, in the dock's own coordinates.
 */
data class DockTouch(val onLongPress: (position: Offset, width: Float) -> Unit)

/**
 * Applies the dock's touch rule; with [touch] null (previews, thumbnails, the gallery) it does nothing and takes no touches. The detector is
 * started once and reads the latest callback, because the dock recomposes on every frame of its burn-in drift and a detector restarted that
 * often would never see a long press finish. There is no tap or double-tap handler, so a tap is never held back waiting for a second one.
 */
fun Modifier.dockTouch(touch: DockTouch?): Modifier =
    if (touch == null) this else composed {
        val latestTouch by rememberUpdatedState(touch)
        Modifier.pointerInput(Unit) {
            detectTapGestures(onLongPress = { latestTouch.onLongPress(it, size.width.toFloat()) })
        }
    }
