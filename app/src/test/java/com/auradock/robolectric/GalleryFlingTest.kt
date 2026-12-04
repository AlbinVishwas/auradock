package com.auradock.robolectric

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import com.auradock.ui.theme.AuraDockGallery
import com.auradock.ui.theme.AuraDockMotion
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The gallery's pager settles on [AuraDockMotion.pageSpring] with the fling velocity: a quick short flick still moves to the next card, a slow short drag springs back. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w412dp-h915dp-xhdpi")
class GalleryFlingTest {
    @get:Rule val rule = createComposeRule()

    private lateinit var state: PagerState

    private fun host() {
        rule.setContent {
            state = rememberPagerState { 3 }
            HorizontalPager(
                state = state,
                pageSize = PageSize.Fixed(AuraDockGallery.cardWidth),
                contentPadding = PaddingValues(start = AuraDockGallery.textInset, end = AuraDockGallery.textInset),
                pageSpacing = AuraDockGallery.cardGap,
                flingBehavior = PagerDefaults.flingBehavior(state = state, snapAnimationSpec = AuraDockMotion.pageSpring()),
                modifier = Modifier.fillMaxWidth()
            ) { Box(Modifier.size(AuraDockGallery.cardWidth, AuraDockGallery.cardHeight).fillMaxSize()) }
        }
        rule.waitForIdle()
    }

    @Test
    fun `a fast short flick settles on the next card`() {
        host()
        assertEquals(0, state.currentPage)
        // About a fifth of a card, in 40 ms: far short of half a card, but fast.
        rule.onRoot().performTouchInput { swipeLeft(startX = centerX + 40f, endX = centerX - 40f, durationMillis = 40) }
        rule.waitForIdle()
        assertEquals(1, state.currentPage)
        assertEquals(0f, state.currentPageOffsetFraction, 0.001f)
    }

    @Test
    fun `a slow short drag springs back to the same card`() {
        host()
        rule.onRoot().performTouchInput { swipeLeft(startX = centerX + 40f, endX = centerX - 40f, durationMillis = 2000) }
        rule.waitForIdle()
        assertEquals(0, state.currentPage)
        assertEquals(0f, state.currentPageOffsetFraction, 0.001f)
    }
}
