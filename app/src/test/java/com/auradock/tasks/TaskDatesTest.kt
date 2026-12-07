package com.auradock.tasks

import com.auradock.data.todayRange
import com.auradock.tasks.reminders.AlarmPlan
import com.auradock.tasks.reminders.alarmPlan
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/** Task dates (0.4.4): which day lists a task, and when its reminder goes off. */
class TaskDatesTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val today = LocalDate.of(2026, 12, 7)
    private val tomorrow = today.plusDays(1)
    private val now = dueTimeOn(today, 12, 0, zone)

    private fun task(id: Long, day: LocalDate? = null, dueAt: Long? = null, done: Boolean = false, made: LocalDate = today, completedAt: Long? = null) =
        TaskEntity(id = id, title = "t$id", dueAt = dueAt, done = done, createdAt = dueTimeOn(made, 8, 0, zone), completedAt = completedAt, showFrom = day?.let { dayStart(it, zone) } ?: 0)

    private fun ids(all: List<TaskEntity>, day: LocalDate, at: Long = now) = tasksOn(all, day, at, zone).map { it.id }

    @Test fun `a task dated today is listed today only`() {
        val all = listOf(task(1, day = today))
        assertEquals(listOf(1L), ids(all, today))
        assertEquals(emptyList<Long>(), ids(all, tomorrow))
    }

    @Test fun `a future task is listed on its day and not today, until its day comes`() {
        val all = listOf(task(1, day = tomorrow, dueAt = dueTimeOn(tomorrow, 9, 0, zone)))
        assertEquals(emptyList<Long>(), ids(all, today))
        assertEquals(listOf(1L), ids(all, tomorrow))
        val (start, end) = todayRange(now, zone)
        assertEquals(emptyList<TaskEntity>(), visibleTasks(all, start, end)) // Home and the dock
        assertEquals(listOf(1L), ids(all, tomorrow, at = dueTimeOn(tomorrow, 0, 1, zone)))
    }

    @Test fun `an unfinished earlier task carries over to today and stays under its own day`() {
        val yesterday = today.minusDays(1)
        val all = listOf(
            task(1, day = yesterday, made = yesterday),
            task(2, made = yesterday), // from before tasks had dates
            task(3, day = yesterday, made = yesterday, done = true, completedAt = dueTimeOn(yesterday, 20, 0, zone))
        )
        assertEquals(listOf(1L, 2L), ids(all, today))
        assertEquals(listOf(1L, 2L, 3L), ids(all, yesterday))
    }

    @Test fun `the reminder goes off on the chosen day at the chosen time`() {
        val at = dueTimeOn(tomorrow, 9, 30, zone)
        assertEquals(dayStart(tomorrow, zone) + 9 * 3_600_000L + 30 * 60_000L, at)
        assertEquals(AlarmPlan.Exact(at), alarmPlan(task(1, day = tomorrow, dueAt = at), now, canScheduleExact = true))
    }
}
