package com.auradock.ui.screens.dashboard

import com.auradock.data.CalendarEvent
import com.auradock.tasks.TaskEntity
import com.auradock.ui.tasks.PlanProgress
import com.auradock.ui.tasks.planProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayCardRulesTest {
    private val now = 1_000_000L
    private fun task(done: Boolean) = TaskEntity(title = "t", done = done, createdAt = 0)

    @Test fun `task line is the top task, all done, or nothing`() {
        assertEquals(TaskLine.TOP, taskLine(listOf(task(true), task(false))))
        assertEquals(TaskLine.ALL_DONE, taskLine(listOf(task(true))))
        assertEquals(TaskLine.NONE, taskLine(emptyList()))
    }

    @Test fun `nothing planned only with no events and no tasks`() {
        assertTrue(nothingPlanned(true, emptyList(), emptyList(), now))
        assertFalse(nothingPlanned(true, emptyList(), listOf(task(true)), now))
        assertFalse(nothingPlanned(true, listOf(CalendarEvent("e", now + 10, endTime = now + 20)), emptyList(), now))
        assertFalse(nothingPlanned(false, emptyList(), emptyList(), now))
        assertFalse(nothingPlanned(true, null, emptyList(), now))
        assertFalse(nothingPlanned(true, emptyList(), null, now))
    }

    @Test fun `an event that is on now still shows, one that ended does not`() {
        val ongoing = CalendarEvent("on", now - 100, endTime = now + 100)
        val over = CalendarEvent("over", now - 200, endTime = now - 100)
        assertEquals(listOf("on"), upcomingEvents(listOf(over, ongoing), now).map { it.title })
    }

    @Test fun `plan progress shows from three tasks with one done, all done always`() {
        assertEquals(PlanProgress.NONE, planProgress(2, 1))
        assertEquals(PlanProgress.NONE, planProgress(3, 0))
        assertEquals(PlanProgress.COUNT, planProgress(3, 1))
        assertEquals(PlanProgress.ALL_DONE, planProgress(1, 1))
        assertEquals(PlanProgress.ALL_DONE, planProgress(4, 4))
        assertEquals(PlanProgress.NONE, planProgress(0, 0))
    }
}
