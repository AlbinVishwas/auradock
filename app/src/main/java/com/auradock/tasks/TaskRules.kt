package com.auradock.tasks

import com.auradock.data.todayRange
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * The task rules as plain functions, so they can be tested without a database or a phone.
 *
 *  1. Unfinished tasks carry over from day to day until they are done.
 *  2. A finished task stays visible for the rest of the day it was finished, and is hidden from midnight.
 *  3. A task has a day (0.4.4): `showFrom` is the start of it. One dated ahead stays off today's list until that day.
 */

/** Midnight at the start of the local day containing [nowMillis]. */
fun startOfToday(nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long = todayRange(nowMillis, zone).first

fun isVisibleToday(task: TaskEntity, startOfToday: Long, endOfToday: Long = Long.MAX_VALUE): Boolean =
    task.showFrom < endOfToday && (!task.done || (task.completedAt ?: 0L) >= startOfToday)

/** Not done, has a due time, and that time has arrived. */
fun isOverdue(task: TaskEntity, nowMillis: Long): Boolean =
    !task.done && task.dueAt != null && task.dueAt <= nowMillis

/**
 * What the dashboard shows: unfinished tasks first, the ones with a due time in time order (those without a
 * time after them, oldest first); finished tasks at the bottom in the order they were finished.
 */
fun visibleTasks(all: List<TaskEntity>, startOfToday: Long, endOfToday: Long = Long.MAX_VALUE): List<TaskEntity> =
    all.filter { isVisibleToday(it, startOfToday, endOfToday) }.sortedWith(listOrder)

private val listOrder = compareBy<TaskEntity> { it.done }
    .thenBy { if (it.done) 0L else (it.dueAt ?: Long.MAX_VALUE) }
    .thenBy { if (it.done) (it.completedAt ?: 0L) else it.createdAt }
    .thenBy { it.id }

/** The day a task belongs to: the one it was dated for, or for an older task without one, its due day or the day it was made. */
fun taskDay(task: TaskEntity, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(if (task.showFrom > 0) task.showFrom else task.dueAt ?: task.createdAt).atZone(zone).toLocalDate()

/**
 * The list of [day] in the day strip. Today's is [visibleTasks] (its own tasks and the unfinished earlier ones); any other day lists the
 * tasks that belong to it.
 */
fun tasksOn(all: List<TaskEntity>, day: LocalDate, nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): List<TaskEntity> {
    val (start, end) = todayRange(nowMillis, zone)
    return if (day == Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()) visibleTasks(all, start, end)
    else all.filter { taskDay(it, zone) == day }.sortedWith(listOrder)
}

/** Midnight at the start of [day]: a dated task's `showFrom`. */
fun dayStart(day: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Long = day.atStartOfDay(zone).toInstant().toEpochMilli()

/** A time-picker choice on [day] as a moment: when the reminder goes off. */
fun dueTimeOn(day: LocalDate, hour: Int, minute: Int, zone: ZoneId = ZoneId.systemDefault()): Long =
    day.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()

/**
 * Turns a time-picker choice (hour and minute) into a moment *today* (the evening shutdown's question). A time that has already passed
 * still means earlier today (the task is simply overdue).
 */
fun dueTimeToday(hour: Int, minute: Int, nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
    return dueTimeOn(Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate(), hour, minute, zone)
}

/** Trimmed title, or null if there is nothing worth saving. */
fun cleanTitle(raw: String): String? = raw.trim().takeIf { it.isNotEmpty() }?.take(MAX_TITLE_LENGTH)

const val MAX_TITLE_LENGTH = 120

/**
 * Unfinished tasks in the order the dock shows them: overdue ones first (earliest time first), then the rest by
 * earliest due time, and tasks without a time last, oldest first.
 */
fun priorityOrder(tasks: List<TaskEntity>, nowMillis: Long): List<TaskEntity> =
    tasks.filter { !it.done }
        .sortedWith(
            compareBy<TaskEntity> { !isOverdue(it, nowMillis) }
                .thenBy { it.dueAt ?: Long.MAX_VALUE }
                .thenBy { it.createdAt }
                .thenBy { it.id }
        )

/** The dock's task order: unfinished tasks by [priorityOrder], with tasks in [settling] (ticked under 600 ms ago) kept where they were. */
fun dockTaskOrder(tasks: List<TaskEntity>, nowMillis: Long, settling: Set<Long>): List<TaskEntity> {
    val real = tasks.associateBy { it.id }
    return priorityOrder(tasks.map { if (it.id in settling) it.copy(done = false) else it }, nowMillis).map { real.getValue(it.id) }
}

/** The one task to show when there is room for just one. */
fun topTask(tasks: List<TaskEntity>, nowMillis: Long): TaskEntity? = priorityOrder(tasks, nowMillis).firstOrNull()

/**
 * The order a list shows: tasks still to do first, done ones at the bottom, each group in its own order. A task that has only just been
 * ticked is in [settling] and keeps its place for a moment (it moves down after the tick has been seen).
 */
fun displayOrder(tasks: List<TaskEntity>, settling: Set<Long> = emptySet()): List<TaskEntity> =
    tasks.sortedBy { it.done && it.id !in settling }

/** The tasks ticked since [before]: the ones that should settle before they sink. */
fun newlyDone(before: Set<Long>, doneNow: Set<Long>): Set<Long> = doneNow - before
