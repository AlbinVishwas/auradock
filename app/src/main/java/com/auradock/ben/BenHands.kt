package com.auradock.ben

import com.auradock.dock.DockTemplate

data class BenTask(val id: Long, val title: String)

/** A person from Contacts with the number Ben would dial: the first mobile one, else the first. [id] tells two people with the same name apart. */
data class BenContact(val id: Long, val name: String, val number: String)

/**
 * Everything Ben does to the phone and the app, one function each (0.5.0). [BenController] decides *what* to do; this does it. Kept apart so the
 * controller is tested with a fake and so every place Ben can reach into the app is in one short list: tasks, reminders, the clock app's alarm, the
 * dialer (never a direct call), the dock's template and the timer.
 */
interface BenHands {
    /** Whether Contacts may be read (the VIP list's permission). Without it Ben asks once, in words, before looking anyone up. */
    val canReadContacts: Boolean

    /** Today's tasks that are not done. */
    suspend fun openTasksToday(): List<BenTask>
    suspend fun setTaskDone(id: Long, done: Boolean)

    /** Adds a task with a time, so the app's own reminder and exact alarm code rings it. Returns its id, or null if it could not be added. */
    suspend fun addReminder(text: String, atMillis: Long): Long?
    suspend fun removeTask(id: Long)

    /** True if the reminder will ring at the minute; false if only an inexact alarm is allowed (Ben says it may be a little late). */
    val remindersExact: Boolean

    /** Hands an alarm to the phone's clock app without showing it. False if there is no clock app that takes it. */
    fun setAlarm(hour: Int, minute: Int, label: String?): Boolean

    suspend fun contactsNamed(query: String): List<BenContact>

    /** Opens the dialer with [number] filled in: the user presses call. Never places the call itself. */
    fun dial(number: String): Boolean

    fun currentTemplate(): DockTemplate
    fun switchTemplate(template: DockTemplate)

    /** Starts the dock's timer. False if it could not be started. */
    fun startTimer(minutes: Int): Boolean
    fun cancelTimer()

    /** A reminder's time as the phone shows it, e.g. "Tomorrow 9:00 AM". */
    fun formatWhen(millis: Long): String

    /** A time of day as the phone shows it, e.g. "7:30 AM". */
    fun formatClock(hour: Int, minute: Int): String
}

/** Turns what is said into text. [onFinal] gets the words once, or [onError] says why there are none. */
interface BenSpeech {
    /** True if the phone can turn speech into text at all. */
    val available: Boolean

    /** True if it does so on the phone, without sending the audio anywhere. */
    val onDevice: Boolean

    fun start(onFinal: (String) -> Unit, onError: (BenSpeechError) -> Unit)
    fun stop()
}

enum class BenSpeechError { NOTHING_HEARD, UNAVAILABLE, BUSY, OTHER }
