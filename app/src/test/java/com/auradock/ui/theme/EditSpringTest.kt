package com.auradock.ui.theme

import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.VectorConverter
import org.junit.Assert.assertTrue
import org.junit.Test

/** Entering edit mode is a critically damped spring that settles in about 270 ms (MOTION_STUDY §5, STANDBY_BUILDS Build 1). */
class EditSpringTest {
    @Test fun `editSpring settles 0 to 1 in about 270 ms`() {
        val spec = AuraDockMotion.editSpring<Float>().vectorize(Float.VectorConverter)
        val ms = spec.getDurationNanos(AnimationVector1D(0f), AnimationVector1D(1f), AnimationVector1D(0f)) / 1_000_000
        assertTrue("settles in $ms ms", ms in 240..300)
    }

    @Test fun `editSpring never overshoots`() {
        val spec = AuraDockMotion.editSpring<Float>().vectorize(Float.VectorConverter)
        val end = spec.getDurationNanos(AnimationVector1D(0f), AnimationVector1D(1f), AnimationVector1D(0f))
        var t = 0L
        while (t <= end) {
            val v = spec.getValueFromNanos(t, AnimationVector1D(0f), AnimationVector1D(1f), AnimationVector1D(0f)).value
            assertTrue("at ${t / 1_000_000} ms: $v", v <= 1f + 1e-4f)
            t += 4_000_000
        }
    }
}
