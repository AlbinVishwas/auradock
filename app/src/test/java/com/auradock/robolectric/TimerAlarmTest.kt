package com.auradock.robolectric

import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.auradock.dock.live.Ringer
import com.auradock.dock.live.StoredTimerState
import com.auradock.dock.live.TimerController
import com.auradock.dock.live.TimerNotifier
import com.auradock.dock.live.TimerPhase
import com.auradock.dock.live.TimerReceiver
import com.auradock.dock.live.TimerStore
import com.auradock.ui.theme.AuraDockLive
import org.junit.After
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
import org.robolectric.shadows.ShadowAlarmManager

/**
 * The timer that survives the app being killed: its end is an alarm on the task reminders' path (exact when allowed, inexact otherwise), its
 * state is in SharedPreferences, and the notification and the alarm's receiver work from that state alone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class TimerAlarmTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext<Application>()
    private val alarms get() = shadowOf(context.getSystemService(AlarmManager::class.java))
    private val notifications get() = context.getSystemService(NotificationManager::class.java)
    private val minute = 60_000L

    /** Wall-clock time, moved by hand. */
    private var now = System.currentTimeMillis()
    private lateinit var controller: TimerController

    @Before fun setUp() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        controller = TimerController(context, wall = { now })
    }

    @After fun tearDown() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    private fun stored(): StoredTimerState? = TimerStore(context).read()
    private fun active(id: Int): Notification? = notifications.activeNotifications.firstOrNull { it.id == id }?.notification
    private fun title(n: Notification) = n.extras.getString(Notification.EXTRA_TITLE)
    private fun actionTitles(n: Notification) = n.actions.orEmpty().map { it.title.toString() }
    private fun alarmIntent(): Intent = shadowOf(alarms.scheduledAlarms.single().operation).savedIntent

    // ── Schedule ──────────────────────────────────────────────────────────────────────────────────────────────────────

    @Test fun `starting schedules one alarm at the end and saves the timer`() {
        controller.started(5 * minute)

        val alarm = alarms.scheduledAlarms.single()
        assertEquals(now + 5 * minute, alarm.triggerAtMs)
        assertEquals(TimerReceiver.ACTION_END, alarmIntent().action)
        assertEquals(now + 5 * minute, alarmIntent().getLongExtra(TimerReceiver.EXTRA_END_AT, 0L))
        assertEquals(StoredTimerState(TimerPhase.RUNNING, 5 * minute, endAt = now + 5 * minute, exact = true), stored())
    }

    @Test fun `with exact alarms allowed the alarm is exact and the controller says so`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        controller.started(minute)
        assertTrue(alarmIntent().getBooleanExtra(TimerReceiver.EXTRA_EXACT, false))
        assertTrue(stored()!!.exact)
        assertFalse(controller.inexactOnly)
    }

    @Test fun `without the exact alarm permission the alarm is the inexact fallback and the controller says so`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        controller.started(minute)
        assertEquals(1, alarms.scheduledAlarms.size)
        assertFalse(alarmIntent().getBooleanExtra(TimerReceiver.EXTRA_EXACT, true))
        assertFalse(stored()!!.exact)
        assertTrue(controller.inexactOnly)
    }

    @Test fun `the alarm intent carries no text`() {
        controller.started(minute)
        assertEquals(setOf(TimerReceiver.EXTRA_END_AT, TimerReceiver.EXTRA_EXACT), alarmIntent().extras!!.keySet())
    }

    // ── The ongoing notification ──────────────────────────────────────────────────────────────────────────────────────

    @Test fun `a running timer shows a silent countdown on the status bar icon with Pause and Cancel`() {
        controller.started(5 * minute)

        val n = active(TimerNotifier.ONGOING_ID)!!
        assertEquals(TimerNotifier.RUNNING_CHANNEL, n.channelId)
        assertEquals("5-minute timer", title(n))
        assertTrue(n.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
        assertTrue(n.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN))
        assertEquals(now + 5 * minute, n.`when`)
        assertEquals(listOf("Pause", "Cancel"), actionTitles(n))
        assertNotNull(n.contentIntent) // tapping it opens the app
        assertTrue(n.flags and Notification.FLAG_ONGOING_EVENT != 0)
        assertEquals(com.auradock.R.drawable.ic_stat_auradock, n.smallIcon.resId)
    }

    @Test fun `the channels are a silent one for the countdown and an alarm-sound one for done`() {
        TimerNotifier(context).ensureChannels()
        val running = notifications.getNotificationChannel(TimerNotifier.RUNNING_CHANNEL)
        val done = notifications.getNotificationChannel(TimerNotifier.DONE_CHANNEL)
        assertEquals(NotificationManager.IMPORTANCE_LOW, running.importance)
        assertNull(running.sound)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, done.importance)
        assertEquals(android.media.AudioAttributes.USAGE_ALARM, done.audioAttributes.usage)
    }

    // ── Pause, resume, cancel ─────────────────────────────────────────────────────────────────────────────────────────

    @Test fun `pause removes the alarm and keeps what is left`() {
        controller.started(5 * minute)
        now += 2 * minute
        controller.pause()

        assertTrue(alarms.scheduledAlarms.isEmpty())
        assertEquals(StoredTimerState(TimerPhase.PAUSED, 5 * minute, pausedLeft = 3 * minute, exact = true), stored())
        val n = active(TimerNotifier.ONGOING_ID)!!
        assertEquals(listOf("Resume", "Cancel"), actionTitles(n))
        assertFalse(n.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
    }

    @Test fun `resume sets the alarm again for the time that was left`() {
        controller.started(5 * minute)
        now += 2 * minute
        controller.pause()
        now += 10 * minute // paused for a long while
        controller.resume()

        assertEquals(now + 3 * minute, alarms.scheduledAlarms.single().triggerAtMs)
        assertEquals(StoredTimerState(TimerPhase.RUNNING, 5 * minute, endAt = now + 3 * minute, exact = true), stored())
        assertEquals(listOf("Pause", "Cancel"), actionTitles(active(TimerNotifier.ONGOING_ID)!!))
    }

    @Test fun `cancel removes the alarm, the saved timer and the notification`() {
        controller.started(5 * minute)
        controller.cancelled()

        assertTrue(alarms.scheduledAlarms.isEmpty())
        assertNull(stored())
        assertNull(active(TimerNotifier.ONGOING_ID))
    }

    @Test fun `the notification's buttons work with no app running`() {
        controller.started(5 * minute)
        val receiver = TimerReceiver()

        receiver.onReceive(context, Intent(TimerReceiver.ACTION_PAUSE))
        assertEquals(TimerPhase.PAUSED, stored()!!.phase)
        assertTrue(alarms.scheduledAlarms.isEmpty())

        receiver.onReceive(context, Intent(TimerReceiver.ACTION_RESUME))
        assertEquals(TimerPhase.RUNNING, stored()!!.phase)
        assertEquals(1, alarms.scheduledAlarms.size)

        receiver.onReceive(context, Intent(TimerReceiver.ACTION_CANCEL))
        assertNull(stored())
        assertTrue(alarms.scheduledAlarms.isEmpty())
        assertNull(active(TimerNotifier.ONGOING_ID))
    }

    // ── The alarm fires ───────────────────────────────────────────────────────────────────────────────────────────────

    @Test fun `after the process dies a fresh receiver rings Timer done from the saved state alone`() {
        controller.started(5 * minute)
        val delivered = Intent(alarmIntent()) // what AlarmManager hands the app
        // The process dies: nothing but SharedPreferences and the system's alarm and notification remain. A new receiver and a new controller are built.
        TimerReceiver().onReceive(context, delivered)

        val done = active(TimerNotifier.DONE_ID)!!
        assertEquals("Timer done", title(done))
        assertEquals(TimerNotifier.DONE_CHANNEL, done.channelId)
        assertTrue(done.flags and Notification.FLAG_INSISTENT != 0)
        assertTrue(actionTitles(done).contains("Dismiss"))
        assertNotNull(done.contentIntent)
        assertNull(active(TimerNotifier.ONGOING_ID)) // the countdown is gone
        assertEquals(Ringer.NOTIFICATION, stored()!!.ringer)
        assertEquals(TimerPhase.FINISHED, stored()!!.phase)
    }

    @Test fun `Dismiss clears the done notification and the saved timer`() {
        controller.started(minute)
        TimerReceiver().onReceive(context, Intent(alarmIntent()))
        assertNotNull(active(TimerNotifier.DONE_ID))

        TimerReceiver().onReceive(context, Intent(TimerReceiver.ACTION_DISMISS))
        assertNull(active(TimerNotifier.DONE_ID))
        assertNull(stored())
    }

    @Test fun `with the dock on screen the dock rings and the notification is a silent note`() {
        controller.started(minute)
        val ringer = controller.alarmFired(now + minute, appAlive = true, onScreen = true)

        assertEquals(Ringer.APP, ringer)
        val note = active(TimerNotifier.DONE_ID)!!
        assertEquals("Timer done", title(note))
        assertEquals(TimerNotifier.RUNNING_CHANNEL, note.channelId) // the silent channel
        assertTrue(note.flags and Notification.FLAG_INSISTENT == 0)
        assertEquals(Ringer.APP, stored()!!.ringer)
    }

    @Test fun `the app alive but the dock not showing leaves the ringing to the notification`() {
        controller.started(minute)
        assertEquals(Ringer.NOTIFICATION, controller.alarmFired(now + minute, appAlive = true, onScreen = false))
        assertEquals(TimerNotifier.DONE_CHANNEL, active(TimerNotifier.DONE_ID)!!.channelId)
    }

    @Test fun `the first to notice the end decides and the second changes nothing`() {
        controller.started(minute)
        assertEquals(Ringer.NOTIFICATION, controller.alarmFired(now + minute, appAlive = false, onScreen = false))
        // The dock's own end (a moment later, now on screen) asks again: it gets the answer already given, and posts nothing new.
        notifications.cancelAll()
        assertEquals(Ringer.NOTIFICATION, controller.finished(onScreen = true))
        assertNull(active(TimerNotifier.DONE_ID))
    }

    @Test fun `an alarm for a timer that was paused, cancelled or replaced is ignored`() {
        controller.started(5 * minute)
        val old = alarmIntent().getLongExtra(TimerReceiver.EXTRA_END_AT, 0L)

        controller.cancelled()
        assertEquals(Ringer.NONE, controller.alarmFired(old, appAlive = false, onScreen = false))
        assertNull(active(TimerNotifier.DONE_ID))

        controller.started(10 * minute) // a newer timer
        assertEquals(Ringer.NONE, controller.alarmFired(old, appAlive = false, onScreen = false))
        assertEquals(TimerPhase.RUNNING, stored()!!.phase)
    }

    // ── Reboot and restart ────────────────────────────────────────────────────────────────────────────────────────────

    @Test fun `after a restart a running timer gets its alarm and notification again`() {
        controller.started(5 * minute)
        alarms.scheduledAlarms.clear() // a restart forgets every alarm
        notifications.cancelAll()
        now += minute

        TimerController(context, wall = { now }).reconcile(boot = true)

        assertEquals(now + 4 * minute, alarms.scheduledAlarms.single().triggerAtMs)
        assertNotNull(active(TimerNotifier.ONGOING_ID))
    }

    @Test fun `after a restart a timer that has already ended is cleared without a sound`() {
        controller.started(minute)
        alarms.scheduledAlarms.clear()
        notifications.cancelAll()
        now += 2 * minute

        TimerController(context, wall = { now }).reconcile(boot = true)

        assertNull(stored())
        assertTrue(alarms.scheduledAlarms.isEmpty())
        assertNull(active(TimerNotifier.DONE_ID))
        assertNull(active(TimerNotifier.ONGOING_ID))
    }

    @Test fun `after a restart a paused timer gets its notification back`() {
        controller.started(5 * minute)
        controller.pause()
        notifications.cancelAll()

        TimerController(context, wall = { now }).reconcile(boot = true)

        assertEquals(listOf("Resume", "Cancel"), actionTitles(active(TimerNotifier.ONGOING_ID)!!))
    }

    @Test fun `when the app starts and the alarm was lost, a timer that just ended ends now, and an old one is cleared`() {
        controller.started(minute)
        alarms.scheduledAlarms.clear() // for instance a force stop
        now += minute + AuraDockLive.AlarmMaxMs / 2
        TimerController(context, wall = { now }).reconcile(boot = false)
        assertEquals(TimerPhase.FINISHED, stored()!!.phase)
        assertNotNull(active(TimerNotifier.DONE_ID))

        controller.cancelled()
        controller.started(minute)
        now += minute + AuraDockLive.AlarmMaxMs * 2
        TimerController(context, wall = { now }).reconcile(boot = false)
        assertNull(stored())
    }

    @Test fun `a saved timer is read back as the hub needs it`() {
        controller.started(5 * minute)
        now += minute
        val running = TimerController(context, wall = { now }).load()!!
        assertEquals(TimerPhase.RUNNING, running.phase)
        assertEquals(4 * minute, running.leftMs)
        assertEquals(5 * minute, running.totalMs)

        controller.pause()
        assertEquals(TimerPhase.PAUSED, TimerController(context, wall = { now }).load()!!.phase)
    }
}
