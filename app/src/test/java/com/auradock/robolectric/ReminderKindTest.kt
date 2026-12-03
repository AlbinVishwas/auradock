package com.auradock.robolectric

import android.app.AlarmManager
import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.auradock.data.AuraDockDatabase
import com.auradock.tasks.TaskEntity
import com.auradock.tasks.reminders.TaskAlarmScheduler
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
import org.robolectric.shadows.ShadowAlarmManager

/** A reminder's alarm carries how it was set, so `reminder_fired` can report `kind` = exact or inexact when it fires. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class ReminderKindTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext<Application>()
    private val alarms get() = shadowOf(context.getSystemService(AlarmManager::class.java))
    private lateinit var db: AuraDockDatabase
    private lateinit var scheduler: TaskAlarmScheduler
    private val now = System.currentTimeMillis()
    private val task = TaskEntity(id = 7, title = "Call the dentist", dueAt = now + 3_600_000L, createdAt = now)

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, AuraDockDatabase::class.java).allowMainThreadQueries().build()
        scheduler = TaskAlarmScheduler(context, db.taskDao())
    }

    @After fun tearDown() { ShadowAlarmManager.setCanScheduleExactAlarms(true); db.close() }

    private fun firedIntent() = shadowOf(alarms.scheduledAlarms.single().operation).savedIntent

    @Test fun `an exact alarm says exact`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        scheduler.schedule(task, now)
        assertTrue(firedIntent().getBooleanExtra(TaskAlarmScheduler.EXTRA_EXACT, false))
        assertEquals(7L, firedIntent().getLongExtra(TaskAlarmScheduler.EXTRA_TASK_ID, -1))
    }

    @Test fun `without the exact alarm permission it says inexact`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        scheduler.schedule(task, now)
        assertFalse(firedIntent().getBooleanExtra(TaskAlarmScheduler.EXTRA_EXACT, true))
    }

    @Test fun `the alarm intent carries no task text`() {
        scheduler.schedule(task, now)
        val extras = firedIntent().extras!!
        assertEquals(setOf(TaskAlarmScheduler.EXTRA_TASK_ID, TaskAlarmScheduler.EXTRA_EXACT), extras.keySet())
    }

    @Test fun `cancelling still finds the alarm`() {
        scheduler.schedule(task, now)
        scheduler.cancel(task.id)
        assertTrue(alarms.scheduledAlarms.isEmpty())
    }
}
