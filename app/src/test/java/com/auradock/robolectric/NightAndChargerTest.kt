package com.auradock.robolectric

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.auradock.dock.ChargerType
import com.auradock.dock.DockTemplate
import com.auradock.dock.TemplateRepository
import com.auradock.dock.nav.DockPage
import com.auradock.dock.night.LightSensorSource
import com.auradock.dock.night.NightMode
import com.auradock.dock.night.NightRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

/** Build 7 with real SharedPreferences: the dock's memory per charger (and its migration), and the saved Red night mode setting. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class NightAndChargerTest {
    private lateinit var context: Context

    @Before fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("auradock_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun prefs() = context.getSharedPreferences("auradock_prefs", Context.MODE_PRIVATE)

    // ── per-charger memory ────────────────────────────────────────────────────

    @Test fun `wired and wireless remember their own page and face`() {
        val repo = TemplateRepository(context)
        repo.setChargerType(ChargerType.WIRED)
        repo.setFace(DockTemplate.CLASSIC)
        repo.setChargerType(ChargerType.WIRELESS)
        repo.setFace(DockTemplate.MINIMAL)
        repo.setPage(DockPage.WIDGETS)

        repo.setChargerType(ChargerType.WIRED)
        assertEquals(DockPage.CLOCKS, repo.nav.value.page)
        assertEquals(DockTemplate.CLASSIC, repo.nav.value.face)
        assertEquals(DockTemplate.CLASSIC, repo.selected.value)

        repo.setChargerType(ChargerType.WIRELESS)
        assertEquals(DockPage.WIDGETS, repo.nav.value.page)
        assertEquals(DockTemplate.MINIMAL, repo.nav.value.face)
        assertEquals(DockTemplate.SPLIT, repo.selected.value)
    }

    @Test fun `the memories survive a restart`() {
        val first = TemplateRepository(context)
        first.setChargerType(ChargerType.WIRED); first.setFace(DockTemplate.FOCUS)
        first.setChargerType(ChargerType.WIRELESS); first.setFace(DockTemplate.WORLD)

        val second = TemplateRepository(context)
        assertEquals(DockTemplate.FOCUS, second.nav.value.face) // starts on wired
        second.setChargerType(ChargerType.WIRELESS)
        assertEquals(DockTemplate.WORLD, second.nav.value.face)
    }

    @Test fun `the keys are per charger`() {
        val repo = TemplateRepository(context)
        repo.setChargerType(ChargerType.WIRELESS)
        repo.setFace(DockTemplate.MINIMAL)
        assertEquals("MINIMAL", prefs().getString("dock_face_wireless", null))
        assertEquals("CLOCKS", prefs().getString("dock_page_wireless", null))
        assertEquals("BOLD", prefs().getString("dock_face_wired", null)) // the other memory is written with it, from the seed
    }

    @Test fun `the gallery choice goes to the charger in use`() {
        val repo = TemplateRepository(context)
        repo.setChargerType(ChargerType.WIRELESS)
        repo.select(DockTemplate.PRODUCTIVITY)
        repo.setChargerType(ChargerType.WIRED)
        assertEquals(DockTemplate.BOLD, repo.selected.value)
        repo.setChargerType(ChargerType.WIRELESS)
        assertEquals(DockTemplate.PRODUCTIVITY, repo.selected.value)
    }

    @Test fun `the 0_3_6 single place is the starting value for both chargers`() {
        prefs().edit().putString("dock_page", "WIDGETS").putString("dock_face", "WORLD").putString("dock_template", "SPLIT").commit()
        val repo = TemplateRepository(context)
        assertEquals(DockPage.WIDGETS, repo.nav.value.page)
        assertEquals(DockTemplate.WORLD, repo.nav.value.face)
        repo.setChargerType(ChargerType.WIRELESS)
        assertEquals(DockPage.WIDGETS, repo.nav.value.page)
        assertEquals(DockTemplate.WORLD, repo.nav.value.face)
    }

    @Test fun `the 0_3_5 single template is the starting value for both chargers`() {
        prefs().edit().putString("dock_template", "MINIMAL").commit()
        val repo = TemplateRepository(context)
        assertEquals(DockTemplate.MINIMAL, repo.selected.value)
        repo.setChargerType(ChargerType.WIRELESS)
        assertEquals(DockTemplate.MINIMAL, repo.selected.value)
    }

    @Test fun `a change on one charger does not move the other, even though the single keys follow it`() {
        prefs().edit().putString("dock_page", "CLOCKS").putString("dock_face", "CLASSIC").putString("dock_template", "CLASSIC").commit()
        val repo = TemplateRepository(context)
        repo.setFace(DockTemplate.FOCUS) // wired changes; the single keys now say FOCUS
        val restarted = TemplateRepository(context)
        restarted.setChargerType(ChargerType.WIRELESS)
        assertEquals(DockTemplate.CLASSIC, restarted.nav.value.face) // wireless keeps the migrated start, not the latest change
    }

    @Test fun `not charging uses the wired memory`() {
        val repo = TemplateRepository(context)
        assertEquals(ChargerType.WIRED, repo.chargerType)
        assertEquals(ChargerType.default, ChargerType.WIRED)
    }

    // ── the setting ───────────────────────────────────────────────────────────

    private class FakeSensor(override val available: Boolean = true) : LightSensorSource(ApplicationProvider.getApplicationContext()) {
        val lux = MutableSharedFlow<Float>(extraBufferCapacity = 16)
        override fun readings(): Flow<Float> = lux
    }

    @Test fun `the night mode defaults to Auto and is saved`() {
        val repo = NightRepository(context, FakeSensor())
        assertEquals(NightMode.AUTO, repo.mode.value)
        repo.setMode(NightMode.ALWAYS)
        assertEquals(NightMode.ALWAYS, repo.mode.value)
        assertEquals("always", prefs().getString("night_mode", null))
        assertEquals(NightMode.ALWAYS, NightRepository(context, FakeSensor()).mode.value) // restored
    }

    @Test fun `Always is red, Off is not, with no sensor reading at all`() {
        val repo = NightRepository(context, FakeSensor())
        repo.setMode(NightMode.ALWAYS)
        assertTrue(repo.nightRed.value)
        repo.setMode(NightMode.OFF)
        assertFalse(repo.nightRed.value)
    }

    @Test fun `with no light sensor, Auto stays off`() {
        val repo = NightRepository(context, FakeSensor(available = false))
        val release = repo.dockShown()
        shadowOf(android.os.Looper.getMainLooper()).idleFor(1, TimeUnit.MINUTES)
        assertFalse(repo.nightRed.value)
        release()
    }

    @Test fun `in Auto the dock goes red after ten dark seconds and back when the dock leaves`() {
        val sensor = FakeSensor()
        val repo = NightRepository(context, sensor)
        var now = 0L
        repo.clock = { now }
        val release = repo.dockShown()
        sensor.lux.tryEmit(1f)
        shadowOf(android.os.Looper.getMainLooper()).idle()
        assertFalse(repo.nightRed.value)
        now = 10_000
        shadowOf(android.os.Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS)
        assertTrue(repo.nightRed.value)
        release()
        assertFalse(repo.nightRed.value) // no dock, no sensor, no red
    }
}
