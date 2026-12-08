package com.auradock.robolectric

import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.auradock.analytics.EventLog
import com.auradock.data.AuraDockDatabase
import com.auradock.data.LocalDatabase
import com.auradock.dock.dockSessionShown
import com.auradock.focus.DndController
import com.auradock.focus.DockFocusController
import com.auradock.focus.DockSource
import com.auradock.focus.FocusNotification
import com.auradock.focus.FocusSession
import com.auradock.focus.FocusSessionStore
import com.auradock.focus.FocusSettings
import com.auradock.focus.WhenIDock
import com.auradock.focus.vip.VipContacts
import com.auradock.sessions.SessionTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** 0.4.6: focus never starts unasked, and End ends it for this docking: Do Not Disturb, the session, its alarm and the dock's timer. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class FocusEndTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext<Application>()
    private val manager get() = context.getSystemService(NotificationManager::class.java)
    private val alarms get() = shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms
    private lateinit var db: AuraDockDatabase
    private lateinit var localDb: LocalDatabase
    private lateinit var settings: FocusSettings
    private lateinit var store: FocusSessionStore
    private lateinit var tracker: SessionTracker
    private lateinit var focus: DockFocusController
    private lateinit var session: FocusSession

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, AuraDockDatabase::class.java).allowMainThreadQueries().build()
        localDb = Room.inMemoryDatabaseBuilder(context, LocalDatabase::class.java).allowMainThreadQueries().build()
        shadowOf(manager).setNotificationPolicyAccessGranted(true)
        manager.notificationPolicy = NotificationManager.Policy(NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS, 0, 0)
        manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
        settings = FocusSettings(context)
        store = FocusSessionStore(context)
        tracker = SessionTracker(context, localDb.focusSessionDao(), db.taskDao(), EventLog(context, localDb.appEventDao()))
        val dnd = DndController(context)
        focus = DockFocusController(context, settings, dnd, tracker, VipContacts(context, settings), store)
        session = FocusSession(context, store, focus, dnd)
    }

    // The databases are left open: the tracker writes checkpoints on its own thread, and closing under it fails a later test.

    private fun dock() = focus.setActive(DockSource.APP, true)
    private fun undockForGood() {
        focus.setActive(DockSource.APP, false)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(15))
    }
    private fun shown() = dockSessionShown(tracker.live.value, focus.focusOn.value)
    private fun notification() = shadowOf(manager).getNotification(FocusNotification.ID)
    private fun assertNoFocus() {
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, manager.currentInterruptionFilter)
        assertFalse(focus.focusOn.value)
        assertNull(store.endsAt.value)
        assertNull(shown())
        assertTrue(alarms.isEmpty())
        assertNull(notification())
    }

    @Test fun `docking with Ask or Just dock starts nothing`() {
        for (choice in listOf(WhenIDock.ASK, WhenIDock.JUST_DOCK)) {
            settings.setWhenIDock(choice)
            dock()
            assertNoFocus()
            undockForGood()
        }
    }

    @Test fun `Always focus starts once, End stops it, and it stays stopped while still docked`() {
        settings.setWhenIDock(WhenIDock.ALWAYS_FOCUS)
        session.start(50)
        dock()
        assertEquals(NotificationManager.INTERRUPTION_FILTER_PRIORITY, manager.currentInterruptionFilter)
        assertNotNull(shown())

        session.end()
        focus.refresh()
        focus.setActive(DockSource.DREAM, true) // the screensaver joining the same docking
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(2))
        focus.refresh()

        assertNoFocus()
    }

    @Test fun `End clears the countdown, its alarm and Do Not Disturb`() {
        settings.setWhenIDock(WhenIDock.ASK)
        session.start(25)
        dock()
        assertEquals(2, alarms.size) // the end, and the notification's next minute
        assertNotNull(notification())

        focus.endFocus() // the dock's own End focus goes the same way

        assertNoFocus()
        assertFalse(context.getSharedPreferences("auradock_focus_state", Context.MODE_PRIVATE).getBoolean("changed", false))
    }

    @Test fun `docking again with Always focus starts one new session`() {
        settings.setWhenIDock(WhenIDock.ALWAYS_FOCUS)
        dock()
        session.end()
        undockForGood()

        dock()

        assertEquals(NotificationManager.INTERRUPTION_FILTER_PRIORITY, manager.currentInterruptionFilter)
        assertTrue(focus.focusOn.value)
        assertNotNull(shown())
    }

    @Test fun `End in the app with no dock showing does not block the next docking`() {
        settings.setWhenIDock(WhenIDock.ALWAYS_FOCUS)
        session.start(50)
        session.end()

        dock()

        assertTrue(focus.focusOn.value)
    }

    @Test fun `a running session has a silent ongoing notification with End Focus, and the end alarm clears it`() {
        session.start(25)

        val shownNow = notification()
        assertEquals("Focus on · 25 min left", shownNow.extras.getString(Notification.EXTRA_TITLE))
        assertTrue(shownNow.flags and Notification.FLAG_ONGOING_EVENT != 0)
        assertEquals(listOf("End Focus"), shownNow.actions.map { it.title.toString() })
        assertEquals(FocusSession.ACTION_STOP, shadowOf(shownNow.actions[0].actionIntent).savedIntent.action)
        val channel = manager.getNotificationChannel(FocusNotification.CHANNEL)
        assertEquals(NotificationManager.IMPORTANCE_LOW, channel.importance)
        assertNull(channel.sound)
        assertFalse(channel.shouldVibrate())

        session.tick(store.endsAt.value!! - 10 * 60_000L)
        assertEquals("Focus on · 10 min left", notification().extras.getString(Notification.EXTRA_TITLE))

        session.tick(store.endsAt.value!! + 1)
        assertNoFocus()
    }

    @Test fun `Just dock on the sheet takes the notification away too`() {
        session.start(25)
        focus.undoFocus()
        assertNoFocus()
    }
}
