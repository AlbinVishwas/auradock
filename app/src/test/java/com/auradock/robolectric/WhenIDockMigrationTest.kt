package com.auradock.robolectric

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.auradock.focus.FocusSettings
import com.auradock.focus.WhenIDock
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** "When I dock" after an update (0.4.7), from what each earlier version left on disk. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class WhenIDockMigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefs = context.getSharedPreferences("auradock_focus_settings", Context.MODE_PRIVATE)

    @Before fun clean() {
        prefs.edit().clear().commit()
        context.getSharedPreferences("auradock_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun upgradedInstall() = context.getSharedPreferences("auradock_prefs", Context.MODE_PRIVATE).edit().putBoolean("onboarding_done", true).commit()
    private fun choice() = FocusSettings(context).whenIDock.value

    @Test fun `a new install asks`() {
        assertEquals(WhenIDock.ASK, choice())
    }

    @Test fun `an install that never touched the switch asks`() {
        upgradedInstall()
        assertEquals(WhenIDock.ASK, choice())
    }

    @Test fun `a switch actively turned on keeps always focus, on every later start`() {
        upgradedInstall()
        prefs.edit().putBoolean("focus_while_docked", true).commit()
        assertEquals(WhenIDock.ALWAYS_FOCUS, choice())
        assertEquals(WhenIDock.ALWAYS_FOCUS, choice())
    }

    @Test fun `a switch actively turned off asks`() {
        upgradedInstall()
        prefs.edit().putBoolean("focus_while_docked", false).commit()
        assertEquals(WhenIDock.ASK, choice())
    }

    @Test fun `always focus left by the 0_4_5 merge goes back to ask once, and a later choice stays`() {
        prefs.edit().putBoolean("when_i_dock_merged", true).putString("when_i_dock", "ALWAYS_FOCUS").commit()
        assertEquals(WhenIDock.ASK, choice())
        FocusSettings(context).setWhenIDock(WhenIDock.ALWAYS_FOCUS)
        assertEquals(WhenIDock.ALWAYS_FOCUS, choice())
    }

    @Test fun `just dock after the 0_4_5 merge is kept`() {
        prefs.edit().putBoolean("when_i_dock_merged", true).putString("when_i_dock", "JUST_DOCK").commit()
        assertEquals(WhenIDock.JUST_DOCK, choice())
    }
}
