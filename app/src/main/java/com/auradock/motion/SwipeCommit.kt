package com.auradock.motion

import com.auradock.ui.theme.AuraDockMotion
import kotlin.math.abs
import kotlin.math.sign

/**
 * The one commit rule for every swipe in AuraDock (dock pages, clock faces, the Split stacks, the gallery): where a released drag goes.
 *
 * [offset] is how far the content was dragged, as a share of one page, positive toward the next page. [velocityDp] is the release speed
 * in dp per second, in the same sign convention. A flick at least [AuraDockMotion.FlickVelocityDp] fast goes the way it was flicked, even
 * below the distance threshold (and even against the drag); otherwise a drag past [AuraDockMotion.CommitShare] goes on and anything
 * shorter goes back. There is no page beyond the ends: [canPrev] and [canNext] turn a move off the end into "back".
 *
 * Returns -1 (previous page), 0 (back to where it started) or 1 (next page).
 */
fun swipeCommit(offset: Float, velocityDp: Float, canPrev: Boolean = true, canNext: Boolean = true): Int {
    val direction = when {
        abs(velocityDp) >= AuraDockMotion.FlickVelocityDp -> sign(velocityDp).toInt()
        abs(offset) >= AuraDockMotion.CommitShare -> sign(offset).toInt()
        else -> 0
    }
    return when {
        direction > 0 && !canNext -> 0
        direction < 0 && !canPrev -> 0
        else -> direction
    }
}
