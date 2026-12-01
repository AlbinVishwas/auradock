package com.auradock.robolectric

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.auradock.analytics.EventLog
import com.auradock.data.AuraDockDatabase
import com.auradock.data.LocalDatabase
import com.auradock.dock.TaskTicker
import com.auradock.tasks.TaskEntity
import com.auradock.tasks.TaskRepository
import com.auradock.tasks.reminders.TaskAlarmScheduler
import com.auradock.tasks.reminders.TaskNotifier
import com.auradock.time.MinuteClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Ticking a task from the dock: what is saved, the alarm, the reminder in the shade, the session count, and the write surviving the dock. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class DockTickTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext<Application>()
    private lateinit var db: AuraDockDatabase
    private lateinit var localDb: LocalDatabase
    private lateinit var repository: TaskRepository
    private lateinit var notifier: TaskNotifier
    private val alarmManager get() = context.getSystemService(AlarmManager::class.java)
    private val shadowAlarms get() = shadowOf(alarmManager)

    private var now = 1_800_000_000_000L
    private val clock = MinuteClock { now }

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, AuraDockDatabase::class.java).allowMainThreadQueries().build()
        localDb = Room.inMemoryDatabaseBuilder(context, LocalDatabase::class.java).allowMainThreadQueries().build()
        notifier = TaskNotifier(context)
        // The scheduler reads System.currentTimeMillis, so the tasks below are timed against it.
        repository = TaskRepository(db.taskDao(), clock, TaskAlarmScheduler(context, db.taskDao()), notifier, EventLog(context, localDb.appEventDao()))
        now = System.currentTimeMillis()
    }

    @After fun tearDown() { db.close(); localDb.close() }

    private fun add(title: String, dueAt: Long?): Long = runBlocking { repository.add(title, dueAt)!! }
    private fun get(id: Long): TaskEntity = runBlocking { db.taskDao().get(id)!! }
    private val inTwoHours get() = now + 2 * 3_600_000L

    @Test fun `ticking from the dock saves done and completedAt`() {
        val id = add("Test task", null)

        runBlocking { repository.setDone(id, true) }

        val saved = get(id)
        assertTrue(saved.done)
        assertEquals(now, saved.completedAt)
    }

    @Test fun `ticking cancels the pending alarm`() {
        val id = add("Timed task", inTwoHours)
        assertEquals(1, shadowAlarms.scheduledAlarms.size)

        runBlocking { repository.setDone(id, true) }

        assertEquals(0, shadowAlarms.scheduledAlarms.size)
    }

    @Test fun `un-ticking clears completedAt and sets the alarm again when the time is ahead`() {
        val id = add("Timed task", inTwoHours)
        runBlocking { repository.setDone(id, true) }
        assertEquals(0, shadowAlarms.scheduledAlarms.size)

        runBlocking { repository.setDone(id, false) }

        val saved = get(id)
        assertEquals(false, saved.done)
        assertNull(saved.completedAt)
        assertEquals(1, shadowAlarms.scheduledAlarms.size)
    }

    @Test fun `a tick inside the session is counted by countCompletedBetween`() {
        val id = add("Test task", null)
        val start = now - 60_000L

        runBlocking { repository.setDone(id, true) }
        assertEquals(1, runBlocking { db.taskDao().countCompletedBetween(start, now + 60_000L) })

        runBlocking { repository.setDone(id, false) }
        assertEquals(0, runBlocking { db.taskDao().countCompletedBetween(start, now + 60_000L) })
    }

    @Test fun `ticking removes the posted reminder`() {
        val id = add("Timed task", inTwoHours)
        val task = get(id)
        notifier.show(task) // the reminder has fired and sits in the shade
        val manager = context.getSystemService(NotificationManager::class.java)
        assertEquals(1, shadowOf(manager).allNotifications.size)

        runBlocking { repository.setDone(id, true) }

        assertEquals(0, shadowOf(manager).allNotifications.size)
    }

    @Test fun `setTaskDone completes after the caller's scope is cancelled`() {
        val id = add("Test task", null)
        val ownScope = CoroutineScope(SupervisorJob() + Dispatchers.IO) // what DockData owns
        val screenScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            // The screen asks for the tick and goes away in the same breath.
            TaskTicker(ownScope, repository).setDone(id, true)
            screenScope.cancel()

            runBlocking { withTimeout(5_000) { while (!get(id).done) delay(20) } }
            assertNotNull(get(id).completedAt)
        } finally {
            ownScope.cancel()
        }
    }
}
