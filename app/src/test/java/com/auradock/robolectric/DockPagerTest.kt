package com.auradock.robolectric

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.auradock.analytics.AnalyticsEvents
import com.auradock.analytics.AnalyticsScrubber
import com.auradock.analytics.TemplateChangeSource
import com.auradock.analytics.templateChangeDetail
import com.auradock.dock.DockTemplate
import com.auradock.dock.RotatedContent
import com.auradock.dock.nav.DockNavState
import com.auradock.dock.nav.DockPage
import com.auradock.dock.nav.DockPager
import com.auradock.dock.nav.clockFaces
import com.auradock.dock.nav.pagesOnOffer
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import com.auradock.ui.theme.AuraDockTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The dock's StandBy navigation with real gestures: faces move with vertical swipes on the Clocks page, pages with horizontal swipes,
 * a fast short flick commits, a slow short drag goes back, vertical swipes on the Widgets page are left alone, nothing moves while
 * disabled, and "up" means up on screen at every rotation of RotatedContent.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w915dp-h412dp-land-xhdpi")
class DockPagerTest {
    @get:Rule val rule = createComposeRule()

    private val faces = clockFaces(DockTemplate.entries.toList())
    private var nav by mutableStateOf(DockNavState(DockPage.CLOCKS, DockTemplate.BOLD))
    private var enabled by mutableStateOf(true)
    private var rotation by mutableStateOf<Int?>(null)
    private var nightRed by mutableStateOf(false)
    private var albumCount by mutableStateOf(3)
    private var album by mutableStateOf(0)

    private fun host() {
        rule.setContent {
            AuraDockTheme {
                val pager = @androidx.compose.runtime.Composable {
                    DockPager(
                        nav = nav, faces = faces, enabled = { enabled },
                        onPage = { nav = nav.copy(page = it) },
                        onFace = { nav = DockNavState(DockPage.CLOCKS, it) },
                        pages = pagesOnOffer(nightRed),
                        albumCount = albumCount, albumIndex = album, onAlbum = { album = it },
                        photos = { i -> Box(Modifier.fillMaxSize()) { Text("album $i") } }
                    ) { t -> Box(Modifier.fillMaxSize()) { Text(t.label) } }
                }
                val deg = rotation
                if (deg == null) pager() else RotatedContent(deg) { pager() }
            }
        }
        rule.waitForIdle()
    }

    /** A swipe of [share] of the page, over [millis], in direction (dx, dy) in the root's coordinates. */
    private fun swipe(dx: Float, dy: Float, share: Float, millis: Long) = rule.onRoot().performTouchInput {
        val start = center
        val end = Offset(start.x + dx * width * share, start.y + dy * height * share)
        swipe(start, end, durationMillis = millis)
    }

    @Test fun `a slow swipe up past the threshold shows the next face`() {
        host()
        swipe(0f, -1f, 0.45f, 800)
        rule.waitForIdle()
        assertEquals(DockTemplate.DIGITAL, nav.face)
    }

    @Test fun `a swipe down from the first face stays on it`() {
        host()
        swipe(0f, 1f, 0.45f, 300)
        rule.waitForIdle()
        assertEquals(DockTemplate.BOLD, nav.face)
    }

    @Test fun `a fast short flick commits even below the distance threshold`() {
        host()
        swipe(0f, -1f, 0.15f, 40)
        rule.waitForIdle()
        assertEquals(DockTemplate.DIGITAL, nav.face)
    }

    @Test fun `a slow short drag goes back`() {
        host()
        swipe(0f, -1f, 0.15f, 1500)
        rule.waitForIdle()
        assertEquals(DockTemplate.BOLD, nav.face)
    }

    @Test fun `a swipe right from Clocks goes to Photos then Widgets, and left comes back`() {
        host()
        swipe(1f, 0f, 0.45f, 400)
        rule.waitForIdle()
        assertEquals(DockPage.PHOTOS, nav.page)
        swipe(1f, 0f, 0.45f, 400)
        rule.waitForIdle()
        assertEquals(DockPage.WIDGETS, nav.page)
        swipe(-1f, 0f, 0.45f, 400)
        rule.waitForIdle()
        assertEquals(DockPage.PHOTOS, nav.page)
        swipe(-1f, 0f, 0.45f, 400)
        rule.waitForIdle()
        assertEquals(DockPage.CLOCKS, nav.page)
    }

    @Test fun `the Photos page shows its album, and vertical swipes there change album`() {
        nav = DockNavState(DockPage.PHOTOS, DockTemplate.BOLD)
        host()
        rule.onNodeWithText("album 0").assertIsDisplayed()
        swipe(0f, -1f, 0.45f, 400)
        rule.waitForIdle()
        assertEquals(1, album)
        swipe(0f, 1f, 0.45f, 400)
        rule.waitForIdle()
        assertEquals(0, album)
        // The first album has nothing before it.
        swipe(0f, 1f, 0.45f, 400)
        rule.waitForIdle()
        assertEquals(0, album)
        // Vertical swipes never touch the clock face.
        assertEquals(DockTemplate.BOLD, nav.face)
    }

    @Test fun `with one album a vertical swipe on Photos does nothing`() {
        nav = DockNavState(DockPage.PHOTOS, DockTemplate.BOLD)
        albumCount = 1
        host()
        swipe(0f, -1f, 0.45f, 400)
        rule.waitForIdle()
        assertEquals(0, album)
        assertEquals(DockPage.PHOTOS, nav.page)
    }

    @Test fun `in red night mode the pager skips Photos`() {
        nightRed = true
        host()
        swipe(1f, 0f, 0.45f, 400)
        rule.waitForIdle()
        assertEquals(DockPage.WIDGETS, nav.page)
        swipe(-1f, 0f, 0.45f, 400)
        rule.waitForIdle()
        assertEquals(DockPage.CLOCKS, nav.page)
    }

    @Test fun `a dock saved on Photos shows Clocks in red night mode and keeps the saved page, then Photos comes back`() {
        nav = DockNavState(DockPage.PHOTOS, DockTemplate.BOLD)
        nightRed = true
        host()
        rule.onNodeWithText(DockTemplate.BOLD.label).assertIsDisplayed()
        rule.onNodeWithText("album 0").assertDoesNotExist()
        assertEquals(DockPage.PHOTOS, nav.page)
        nightRed = false
        rule.waitForIdle()
        rule.onNodeWithText("album 0").assertIsDisplayed()
        assertEquals(DockPage.PHOTOS, nav.page)
    }

    @Test fun `vertical swipes on the Widgets page do not change the face`() {
        nav = DockNavState(DockPage.WIDGETS, DockTemplate.BOLD)
        host()
        swipe(0f, -1f, 0.45f, 300)
        rule.waitForIdle()
        assertEquals(DockNavState(DockPage.WIDGETS, DockTemplate.BOLD), nav)
    }

    @Test fun `nothing moves while disabled (edit mode, Split's editor)`() {
        enabled = false
        host()
        swipe(0f, -1f, 0.45f, 300)
        swipe(1f, 0f, 0.45f, 300)
        rule.waitForIdle()
        assertEquals(DockNavState(DockPage.CLOCKS, DockTemplate.BOLD), nav)
    }

    @Test fun `up on screen is the next face at every rotation`() {
        // How "up" (as the user sees the turned dock) looks in the window's own coordinates.
        val screenUp = mapOf(0 to (0f to -1f), 90 to (1f to 0f), 180 to (0f to 1f), 270 to (-1f to 0f))
        rotation = 0
        host()
        for ((deg, up) in screenUp) {
            nav = DockNavState(DockPage.CLOCKS, DockTemplate.BOLD)
            rotation = deg
            rule.waitForIdle()
            swipe(up.first, up.second, 0.45f, 400)
            rule.waitForIdle()
            assertEquals("at $deg degrees", DockTemplate.DIGITAL, nav.face)
        }
    }

    @Test fun `template_changed carries where the change came from`() {
        assertEquals(
            mapOf("template" to "classic", "source" to "dock_swipe"),
            AnalyticsScrubber.clean(
                AnalyticsEvents.TEMPLATE_CHANGED,
                AnalyticsScrubber.fromLocalEvent(AnalyticsEvents.TEMPLATE_CHANGED, templateChangeDetail(DockTemplate.CLASSIC, TemplateChangeSource.DOCK_SWIPE))
            )
        )
        assertEquals(
            mapOf("template" to "split", "source" to "gallery"),
            AnalyticsScrubber.clean(AnalyticsEvents.TEMPLATE_CHANGED, mapOf("template" to "split", "source" to "gallery"))
        )
        // An old row without a source, a session source, and free text are not a template_changed source.
        assertEquals(mapOf("template" to "bold"), AnalyticsScrubber.clean(AnalyticsEvents.TEMPLATE_CHANGED, AnalyticsScrubber.fromLocalEvent(AnalyticsEvents.TEMPLATE_CHANGED, "BOLD")))
        assertEquals(mapOf("template" to "bold"), AnalyticsScrubber.clean(AnalyticsEvents.TEMPLATE_CHANGED, mapOf("template" to "bold", "source" to "screensaver")))
        assertEquals(mapOf("template" to "bold"), AnalyticsScrubber.clean(AnalyticsEvents.TEMPLATE_CHANGED, mapOf("template" to "bold", "source" to "Call the dentist")))
        // dock_swipe is only a template_changed source.
        assertEquals(emptyMap<String, Any>(), AnalyticsScrubber.clean(AnalyticsEvents.SESSION_START, mapOf("source" to "dock_swipe")))
    }
}
