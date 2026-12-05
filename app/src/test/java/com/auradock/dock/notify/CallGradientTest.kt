package com.auradock.dock.notify

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CallGradientTest {
    private fun argb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

    @Test fun `the two tones are the averages of the upper and lower halves`() {
        // 2 x 2: red row over blue row.
        val pixels = intArrayOf(argb(255, 0, 0), argb(255, 0, 0), argb(0, 0, 255), argb(0, 0, 255))
        val (top, bottom) = halfAverages(pixels, 2, 2)
        assertEquals(Color(255, 0, 0), top)
        assertEquals(Color(0, 0, 255), bottom)
    }

    @Test fun `a one-row photo uses the same tone twice`() {
        val (top, bottom) = halfAverages(intArrayOf(argb(10, 20, 30)), 1, 1)
        assertEquals(top, bottom)
    }

    @Test fun `the gradient is warmer than the photo and darker at the bottom`() {
        val g = warmGradient(Color(0, 0, 255), Color(0, 0, 255))
        assertTrue("warmed toward red", g.top.red > 0f)
        assertTrue("lower end darker", g.bottom.blue < g.top.blue)
    }
}
