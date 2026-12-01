package com.auradock.dock

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/**
 * What touching the dock itself does, the same in the app and in the screensaver: a long press anywhere opens the dock menu; a tap does
 * nothing (controls on the dock, such as task circles and Now playing, take their own taps). [onLongPress] gets where the press was and how
 * wide the dock is, in the dock's own coordinates.
 */
data class DockTouch(val onLongPress: (position: Offset, width: Float) -> Unit)

/**
 * Applies the dock's touch rule; with [touch] null (previews, thumbnails, the gallery) it does nothing and takes no touches.
 *
 * The dock watches every press before the controls under it do (the Initial pass), without taking anything from them:
 * - a finger lifted before the long-press time, a second finger, or a move past touch slop (a swipe, Now playing's drag) leaves the gesture
 *   to whatever is under it;
 * - a finger held still for the long-press time opens the menu, and the rest of that press is swallowed, so the control under it (a task
 *   row, a play button) never sees a release and does not act. A finger resting on a task on the stand opens the menu; it never ticks it.
 *
 * Started once and reads the latest callback, because the dock recomposes on every frame of its burn-in drift and a detector restarted that
 * often would never see a long press finish.
 */
fun Modifier.dockTouch(touch: DockTouch?): Modifier =
    if (touch == null) this else composed {
        val latestTouch by rememberUpdatedState(touch)
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val slop = viewConfiguration.touchSlop
                // Null when the long-press time ran out with the finger still down and still; true when the gesture went elsewhere.
                val leftAlone = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    var other = false
                    while (!other) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        other = event.changes.size > 1 || change == null || !change.pressed ||
                            (change.position - down.position).getDistance() > slop
                    }
                    true
                }
                if (leftAlone == null) {
                    latestTouch.onLongPress(down.position, size.width.toFloat())
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                }
            }
        }
    }
