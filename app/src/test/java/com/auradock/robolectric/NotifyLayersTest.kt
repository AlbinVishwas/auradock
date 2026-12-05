package com.auradock.robolectric

import android.app.Application
import android.app.Notification
import android.app.PendingIntent
import android.app.Person
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.auradock.data.IncomingCall
import com.auradock.data.NotificationArrival
import com.auradock.dock.notify.ArrivalActions
import com.auradock.dock.notify.ArrivalController
import com.auradock.dock.notify.ArrivalLayer
import com.auradock.dock.notify.CallActions
import com.auradock.dock.notify.IncomingCallLayer
import com.auradock.service.NotificationReading
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Build 6 with real composition: the arrival pops up and collapses after 4 s, a tap shows the message only when message text is allowed,
 * and the call screen shows the caller and sends Answer and Decline. Also reads a real CallStyle notification. Sample data only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w915dp-h412dp-land-xhdpi")
class NotifyLayersTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val arrival = NotificationArrival(
        key = "k1", packageName = "com.example.chat", appName = "Chat", title = "Sam Example", content = "Sample message body", postedAt = 1L
    )
    private val controller = ArrivalController()
    private val opened = mutableListOf<String>()

    /** Delivers what is pending (a tap's state change), then runs [ms] of frames: the clock does not run by itself. */
    private fun settle(ms: Long = 1_000) {
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(ms)
        rule.waitForIdle()
    }

    private fun hostArrival(showText: Boolean) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            AuraDockTheme {
                ArrivalLayer(controller, showText, AuraDockColors.Coral, actions = ArrivalActions(onOpen = { opened += it.key }))
            }
        }
        settle()
        rule.runOnUiThread { controller.show(arrival) }
        rule.waitForIdle()
        settle(500)
    }

    // ── Arrival ───────────────────────────────────────────────────────────────────────────────────────────────────────

    @Test fun `an arrival shows the sender and the app, then collapses after 4 s`() {
        hostArrival(showText = false)
        rule.onNodeWithText("Sam Example").assertExists()
        rule.onNodeWithText("Chat").assertExists()
        rule.onNodeWithText("Sample message body").assertDoesNotExist() // never in the pop-up
        settle(4_000)
        assertNull(controller.current)
        rule.onNodeWithText("Sam Example").assertDoesNotExist()
    }

    @Test fun `a newer arrival replaces the one showing and restarts the 4 s`() {
        hostArrival(showText = false)
        settle(3_000)
        rule.runOnUiThread { controller.show(arrival.copy(key = "k2", title = "Alex Sample")) }
        rule.waitForIdle()
        settle(2_000) // 5 s after the first, 2 s after the second
        rule.onNodeWithText("Alex Sample").assertExists()
        settle(2_500)
        rule.onNodeWithText("Alex Sample").assertDoesNotExist()
    }

    @Test fun `with message text off a tap shows no message and just collapses`() {
        hostArrival(showText = false)
        rule.onNodeWithText("Sam Example").performTouchInput { click() }
        settle()
        assertNull(controller.details)
        rule.onNodeWithText("Sample message body").assertDoesNotExist()
        rule.onNodeWithText("Open").assertDoesNotExist()
    }

    @Test fun `with message text on a tap shows the details, and Open fires the notification`() {
        hostArrival(showText = true)
        rule.onNodeWithText("Sam Example").performTouchInput { click() }
        settle()
        assertNotNull(controller.details)
        rule.onNodeWithText("Sample message body").assertExists()
        rule.onNodeWithText("Open").performClick()
        settle()
        assertEquals(listOf("k1"), opened)
        assertNull(controller.details)
    }

    @Test fun `the details view closes by itself after 10 s`() {
        hostArrival(showText = true)
        rule.onNodeWithText("Sam Example").performTouchInput { click() }
        settle(10_500)
        assertNull(controller.details)
        rule.onNodeWithText("Sample message body").assertDoesNotExist()
    }

    // ── Call ──────────────────────────────────────────────────────────────────────────────────────────────────────────

    private val call = IncomingCall(key = "c1", packageName = "com.example.dialer", callerName = "Sam Example", subtitle = "Calling mobile…")

    private fun hostCall(log: MutableList<String>) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            AuraDockTheme {
                IncomingCallLayer(
                    call, AuraDockColors.Coral,
                    actions = CallActions(onAnswer = { log += "answer:${it.key}" }, onDecline = { log += "decline:${it.key}" }, onShown = { log += "shown" })
                )
            }
        }
        settle()
    }

    @Test fun `the call screen shows the caller and Decline declines`() {
        val log = mutableListOf<String>()
        hostCall(log)
        rule.onNodeWithText("Sam Example").assertExists()
        rule.onNodeWithText("Calling mobile…").assertExists()
        rule.onNodeWithContentDescription("Decline").performClick()
        settle()
        assertEquals(listOf("shown", "decline:c1"), log)
        rule.onNodeWithText("Sam Example").assertDoesNotExist() // gone at once, before the notification updates
    }

    @Test fun `Answer answers`() {
        val log = mutableListOf<String>()
        hostCall(log)
        rule.onNodeWithContentDescription("Answer").performClick()
        settle()
        assertEquals(listOf("shown", "answer:c1"), log)
    }

    @Test fun `a swipe up minimises the call to a pill, and a tap on the pill brings it back`() {
        hostCall(mutableListOf())
        rule.onRoot().performTouchInput { swipeUp(startY = bottom * 0.9f, endY = top + height * 0.2f) }
        settle()
        rule.onNodeWithContentDescription("Show call").assertExists()
        rule.onNodeWithText("Calling mobile…").assertDoesNotExist()
        rule.onNodeWithContentDescription("Show call").performClick()
        settle()
        rule.onNodeWithText("Calling mobile…").assertExists()
    }

    // ── Reading the call notification ─────────────────────────────────────────────────────────────────────────────────

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private fun intent(action: String) = PendingIntent.getBroadcast(context, 0, Intent(action), PendingIntent.FLAG_IMMUTABLE)

    @Test fun `a CallStyle incoming call is read with its own answer and decline intents`() {
        val answer = intent("answer")
        val decline = intent("decline")
        val person = Person.Builder().setName("Sam Example").build()
        val n = Notification.Builder(context, "calls")
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentText("Calling mobile…")
            .setStyle(Notification.CallStyle.forIncomingCall(person, decline, answer))
            .build()
        val signals = NotificationReading.callSignals(n, ongoing = true, dndActive = false, matchesFilter = false)
        val read = NotificationReading.incomingCall("key", "com.example.dialer", n, signals)!!
        assertEquals("Sam Example", read.callerName)
        assertEquals("Calling mobile…", read.subtitle)
        assertSame(answer, read.answer)
        assertSame(decline, read.decline)
    }

    @Test fun `an older dialer's call is read from its titled actions`() {
        val answer = intent("a")
        val decline = intent("d")
        val n = Notification.Builder(context, "calls")
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setCategory(Notification.CATEGORY_CALL)
            .setContentTitle("Sam Example")
            .setFullScreenIntent(intent("full"), true)
            .addAction(Notification.Action.Builder(null, "Decline", decline).build())
            .addAction(Notification.Action.Builder(null, "Answer", answer).build())
            .build()
        val read = NotificationReading.incomingCall("key", "com.example.dialer", n, NotificationReading.callSignals(n, false, false, false))!!
        assertEquals("Incoming call", read.subtitle)
        assertSame(answer, read.answer)
        assertSame(decline, read.decline)
    }

    @Test fun `an ordinary message is not a call`() {
        val n = Notification.Builder(context, "chat").setSmallIcon(android.R.drawable.sym_action_chat).setContentTitle("Sam Example").build()
        assertNull(NotificationReading.incomingCall("key", "com.example.chat", n, NotificationReading.callSignals(n, false, false, false)))
        assertTrue(NotificationReading.callSignals(n, false, false, false).callType == null)
    }
}
