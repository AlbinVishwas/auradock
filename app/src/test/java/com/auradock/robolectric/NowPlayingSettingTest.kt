package com.auradock.robolectric

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.auradock.focus.FocusSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** "Open Now playing when music starts": off on a fresh install, and kept once switched on (the app and the screensaver read the same file). */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class NowPlayingSettingTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `it is off by default and stays on once switched on`() {
        val settings = FocusSettings(context)
        assertFalse(settings.nowPlayingAutoOpen.value)
        settings.setNowPlayingAutoOpen(true)
        assertTrue(settings.nowPlayingAutoOpen.value)
        assertTrue(FocusSettings(context).nowPlayingAutoOpen.value)
        settings.setNowPlayingAutoOpen(false)
        assertFalse(FocusSettings(context).nowPlayingAutoOpen.value)
    }
}
