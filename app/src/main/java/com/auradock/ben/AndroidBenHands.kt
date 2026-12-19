package com.auradock.ben

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.core.content.ContextCompat
import com.auradock.dock.DockTemplate
import com.auradock.dock.TemplateRepository
import com.auradock.dock.live.LiveActivities
import com.auradock.permissions.canScheduleExactAlarms
import com.auradock.tasks.TaskRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.util.Calendar
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Ben's hands on the real phone (0.5.0): the task list and its reminder alarms, the clock app, the dialer, the dock's template and the timer. Each
 * function is one small, checked step. Two safety lines are kept here and nowhere else weakens them:
 *  - a call is only ever `ACTION_DIAL` (the dialer with the number filled in), so AuraDock has no CALL_PHONE permission and the user presses call;
 *  - contacts are read on the phone to find a name and a number, and none of it is sent anywhere (Gemini only ever gets the words that were said).
 */
@Singleton
class AndroidBenHands @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tasks: TaskRepository,
    private val templates: TemplateRepository
) : BenHands {
    override val canReadContacts: Boolean
        get() = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    override suspend fun openTasksToday(): List<BenTask> =
        tasks.todayTasks.first().filter { !it.done }.map { BenTask(it.id, it.title) }

    override suspend fun setTaskDone(id: Long, done: Boolean) = tasks.setDone(id, done)

    override suspend fun addReminder(text: String, atMillis: Long): Long? =
        tasks.add(text, dueAt = atMillis, showFrom = startOfDay(atMillis))

    override suspend fun removeTask(id: Long) = tasks.delete(id)

    override val remindersExact: Boolean get() = canScheduleExactAlarms(context)

    override fun setAlarm(hour: Int, minute: Int, label: String?): Boolean {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_HOUR, hour)
            .putExtra(AlarmClock.EXTRA_MINUTES, minute)
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            .apply { if (label != null) putExtra(AlarmClock.EXTRA_MESSAGE, label) }
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return start(intent)
    }

    override suspend fun contactsNamed(query: String): List<BenContact> = withContext(Dispatchers.IO) {
        val found = LinkedHashMap<Long, BenContact>()
        val mobile = HashSet<Long>()
        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.TYPE
                ),
                null, null, null
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val name = c.getString(1).orEmpty()
                    val number = c.getString(2).orEmpty()
                    if (name.isBlank() || number.isBlank()) continue
                    val isMobile = c.getInt(3) == ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                    // The first number, unless a mobile one turns up: that is the one a person is reached on.
                    if (id !in found || (isMobile && id !in mobile)) {
                        found[id] = BenContact(id, name, number)
                        if (isMobile) mobile += id
                    }
                }
            }
        }
        found.values.toList()
    }

    override fun dial(number: String): Boolean =
        start(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    override fun currentTemplate(): DockTemplate = templates.selected.value
    override fun switchTemplate(template: DockTemplate) = templates.select(template)

    override fun startTimer(minutes: Int): Boolean = LiveActivities.timerEntry.start(minutes)
    override fun cancelTimer() = LiveActivities.hub.cancelTimer()

    override fun formatWhen(millis: Long): String {
        val time = DateFormat.getTimeFormat(context).format(Date(millis))
        if (DateUtils.isToday(millis)) return time
        val day = DateUtils.formatDateTime(context, millis, DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_ABBREV_WEEKDAY or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH)
        return "$day, $time"
    }

    override fun formatClock(hour: Int, minute: Int): String {
        val at = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute) }
        return DateFormat.getTimeFormat(context).format(at.time)
    }

    private fun start(intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    private fun startOfDay(millis: Long): Long =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
}
