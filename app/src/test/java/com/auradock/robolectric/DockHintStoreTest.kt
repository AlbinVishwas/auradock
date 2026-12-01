package com.auradock.robolectric

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.auradock.dock.menu.DockHintStore
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The first-dock hint flag: absent on a fresh install (and on an upgrade from 0.3.3), then kept. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class DockHintStoreTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `the flag starts false and stays true once marked`() {
        val store = DockHintStore(context)
        assertFalse(store.shown())
        store.markShown()
        assertTrue(store.shown())
        // A new store on the same file (the screensaver and the app share it, and a restart reads it back).
        assertTrue(DockHintStore(context).shown())
    }
}
