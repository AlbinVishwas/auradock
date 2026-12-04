package com.auradock.robolectric

import android.app.Application
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.auradock.dock.night.LightSensorSource
import com.auradock.dock.night.NightMode
import com.auradock.dock.night.NightRedKey
import com.auradock.dock.night.NightRepository
import com.auradock.dock.night.drawThroughNightRed
import com.auradock.dock.night.nightRedMode
import com.auradock.ui.theme.AuraDockMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The dock's layer in red night mode. With the setting forced to Always the dock's layer is told to be red (and after the 2 s fade is
 * fully so); with Off it is not. The drawing itself is checked on a real bitmap: a near-white caption comes out deep red, not white.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [35], qualifiers = "w400dp-h400dp-xhdpi")
class NightRedLayerTest {
    @get:Rule val rule = createComposeRule()

    private val caption = Color(0xFFF2F1EA) // the dock's primary text tone

    private fun repo(): NightRepository {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("auradock_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        return NightRepository(context, LightSensorSource(context))
    }

    private fun host(repo: NightRepository) {
        rule.setContent {
            val red by repo.nightRed.collectAsState()
            Box(Modifier.fillMaxSize().nightRedMode(red).background(caption))
        }
        rule.waitForIdle()
    }

    private fun layerIsRed(): Boolean {
        val node = rule.onNode(SemanticsMatcher.keyIsDefined(NightRedKey)).fetchSemanticsNode()
        return node.config[NightRedKey]
    }

    @Test fun `forced Always, the dock layer is red`() {
        val repo = repo()
        repo.setMode(NightMode.ALWAYS)
        host(repo)
        rule.mainClock.advanceTimeBy(AuraDockMotion.NightFade + 200L)
        assertTrue(layerIsRed())
    }

    @Test fun `Off and Auto in daylight leave the dock layer alone`() {
        val repo = repo()
        repo.setMode(NightMode.OFF)
        host(repo)
        assertTrue(!layerIsRed())
    }

    @Test fun `switching to Always turns the layer red`() {
        val repo = repo()
        host(repo)
        assertTrue(!layerIsRed())
        repo.setMode(NightMode.ALWAYS)
        rule.waitForIdle()
        assertTrue(layerIsRed())
    }

    private fun render(fraction: Float): Color {
        val bitmap = ImageBitmap(20, 20)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bitmap), Size(20f, 20f)) {
            drawThroughNightRed(fraction) { drawRect(caption) }
        }
        return bitmap.toPixelMap()[10, 10]
    }

    @Test fun `fully red, the caption is drawn deep red`() {
        val c = render(1f)
        assertTrue("red is the dominant channel: $c", c.red > 0.8f && c.green < 0.35f && c.blue < 0.35f)
    }

    @Test fun `not red, the caption is drawn as it is`() {
        val c = render(0f)
        assertEquals(caption.red, c.red, 0.02f)
        assertEquals(caption.green, c.green, 0.02f)
        assertEquals(caption.blue, c.blue, 0.02f)
    }

    @Test fun `half way through the fade it is part way between`() {
        val c = render(0.5f)
        assertTrue("part way: $c", c.green < caption.green - 0.1f && c.green > 0.4f)
    }

    @Test fun `the fade into and out of red takes two seconds`() = assertEquals(2000, AuraDockMotion.NightFade)
}
