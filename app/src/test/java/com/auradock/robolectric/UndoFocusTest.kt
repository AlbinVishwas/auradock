package com.auradock.robolectric

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.auradock.analytics.EventLog
import com.auradock.data.AuraDockDatabase
import com.auradock.data.LocalDatabase
import com.auradock.dock.DockTemplate
import com.auradock.dock.menu.DockMenuAction
import com.auradock.dock.menu.DockMenuController
import com.auradock.dock.menu.HintFlag
import com.auradock.focus.DndController
import com.auradock.focus.DockFocusController
import com.auradock.focus.DockSource
import com.auradock.focus.FocusSettings
import com.auradock.focus.vip.VipContacts
import com.auradock.sessions.SessionTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Undo focus end to end, against the real [DockFocusController] and Android's (Robolectric) NotificationManager: it puts Do Not Disturb
 * back to what the user had, the dock's focus state goes off, and the menu built on that state stops offering Undo focus.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class UndoFocusTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext<Application>()
    private val manager get() = context.getSystemService(NotificationManager::class.java)
    private lateinit var db: AuraDockDatabase
    private lateinit var localDb: LocalDatabase
    private lateinit var focus: DockFocusController
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, AuraDockDatabase::class.java).allowMainThreadQueries().build()
        localDb = Room.inMemoryDatabaseBuilder(context, LocalDatabase::class.java).allowMainThreadQueries().build()
        shadowOf(manager).setNotificationPolicyAccessGranted(true)
        // The user's own state: DND off, with a policy (a real phone always has one; Robolectric starts with none).
        manager.notificationPolicy = NotificationManager.Policy(NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS, 0, 0)
        manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
        val settings = FocusSettings(context).apply { setWhenIDock(com.auradock.focus.WhenIDock.ALWAYS_FOCUS) }
        val events = EventLog(context, localDb.appEventDao())
        focus = DockFocusController(
            context, settings, DndController(context),
            SessionTracker(context, localDb.focusSessionDao(), db.taskDao(), events),
            VipContacts(context, settings),
            com.auradock.focus.FocusSessionStore(context)
        )
    }

    @After fun tearDown() { scope.cancel(); db.close(); localDb.close() }

    @Test fun `Undo focus restores Do Not Disturb and turns the focus state off`() {
        focus.setActive(DockSource.APP, true)
        assertEquals(NotificationManager.INTERRUPTION_FILTER_PRIORITY, manager.currentInterruptionFilter)
        assertTrue(focus.focusOn.value)

        focus.undoFocus()

        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, manager.currentInterruptionFilter)
        assertFalse(focus.focusOn.value)
        // Nothing is left saved to restore later: the restore path ran to the end.
        assertFalse(context.getSharedPreferences("auradock_focus_state", Context.MODE_PRIVATE).getBoolean("changed", false))
    }

    @Test fun `Focus stays off for the rest of the dock session`() {
        focus.setActive(DockSource.APP, true)
        focus.undoFocus()

        focus.refresh() // anything that re-checks (the screen coming back, a setting changing) must not turn it back on
        focus.setActive(DockSource.DREAM, true) // nor the screensaver joining the same session

        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, manager.currentInterruptionFilter)
        assertFalse(focus.focusOn.value)
    }

    @Test fun `the menu reads the restored state and no longer offers Undo focus`() {
        val hints = object : HintFlag { override fun shown() = true; override fun markShown() = Unit }
        val menu = DockMenuController(scope, focus.focusOn, hints) { if (it == DockMenuAction.UNDO_FOCUS) focus.undoFocus() }
        focus.setActive(DockSource.APP, true)

        menu.onLongPress(0f, 1000f, DockTemplate.BOLD)
        assertEquals(listOf(DockMenuAction.EXIT, DockMenuAction.UNDO_FOCUS), menu.menu.value.actions)
        menu.choose(DockMenuAction.UNDO_FOCUS)
        menu.onSheetGone()

        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, manager.currentInterruptionFilter)
        assertTrue(menu.focusOffNotice.value)
        menu.onLongPress(0f, 1000f, DockTemplate.BOLD)
        assertEquals(listOf(DockMenuAction.EXIT), menu.menu.value.actions)
    }
}
