package com.auradock.analytics

import com.auradock.dock.DockTemplate
import com.auradock.dock.split.WidgetKind
import com.auradock.ui.screens.ComingSoonTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What may leave the phone to PostHog: enums, counts and duration buckets, and never anything the user wrote. */
class AnalyticsScrubberTest {
    // ── What must never get through ──────────────────────────────────────────────────────────────────────────────────

    private val freeText = listOf(
        "Call the dentist about the crown", // a task title
        "Draft the Q1 plan",               // an intention
        "Mum: are you coming for dinner?", // notification text
        "Priya Sharma",                    // a contact name
        "+91 98765 43210",                 // a number
        "Dentist 3 pm",                    // an event title
        "Blinding Lights - The Weeknd",    // a media title
        "dentist",                         // one lower-case word is still free text
        "bold; drop table"                 // nothing that looks like code is trusted either
    )

    @Test fun `free text is rejected for every property of every event`() {
        for ((event, keys) in AnalyticsScrubber.EVENT_PROPERTIES) {
            for (key in keys) for (text in freeText) {
                val cleaned = AnalyticsScrubber.clean(event, mapOf(key to text))!!
                assertFalse("$event.$key let '$text' through", cleaned.containsKey(key))
            }
        }
    }

    @Test fun `a title, notification text or contact name is rejected under any property name`() {
        val stuffed = mapOf("title" to "Call the dentist", "text" to "Mum: dinner?", "contact" to "Priya Sharma", "body" to "x", "detail" to "y", "name" to "z")
        for (event in AnalyticsScrubber.EVENT_PROPERTIES.keys) {
            assertEquals("$event must send none of them", emptyMap<String, Any>(), AnalyticsScrubber.clean(event, stuffed))
        }
    }

    @Test fun `a free-text value is not accepted even when it is typed as a code key`() {
        val cleaned = AnalyticsScrubber.clean(AnalyticsEvents.TASK_ADDED, mapOf("title" to "Pay rent", "source" to "Pay rent", "count" to "Pay rent"))
        assertEquals(emptyMap<String, Any>(), cleaned)
    }

    @Test fun `an unknown event is dropped whole`() {
        assertNull(AnalyticsScrubber.clean("task_title_typed", mapOf("count" to 1)))
        assertNull(AnalyticsScrubber.clean("Call the dentist", emptyMap()))
        assertFalse(AnalyticsScrubber.isAllowedEvent("notification_received"))
    }

    @Test fun `only values that are exactly a listed code pass`() {
        assertFalse(AnalyticsScrubber.isAllowedValue("source", "DOCK_NOW")) // codes are lower case
        assertFalse(AnalyticsScrubber.isAllowedValue("source", "dock_now "))
        assertFalse(AnalyticsScrubber.isAllowedValue("step", "welcome to the app"))
        assertFalse(AnalyticsScrubber.isAllowedValue("widget", "tasks; drop"))
        assertFalse(AnalyticsScrubber.isAllowedValue("count", "5"))
        assertFalse(AnalyticsScrubber.isAllowedValue("count", -1))
        assertFalse(AnalyticsScrubber.isAllowedValue("count", AnalyticsScrubber.MAX_COUNT + 1))
        assertFalse(AnalyticsScrubber.isAllowedValue("nothing_listed", "dock_now"))
    }

    @Test fun `the local log's detail text is never passed through`() {
        // Whatever ends up in the detail column, it only becomes a property if it maps to a listed code or bucket.
        for (text in freeText) {
            for (event in AnalyticsScrubber.EVENT_PROPERTIES.keys) {
                val cleaned = AnalyticsScrubber.clean(event, AnalyticsScrubber.fromLocalEvent(event, text))!!
                assertTrue("$event leaked '$text' as $cleaned", cleaned.values.none { it.toString().contains(text) })
            }
        }
    }

    // ── What must get through ────────────────────────────────────────────────────────────────────────────────────────

    @Test fun `enums, counts and duration buckets pass`() {
        listOf("how", "notifications").forEach { assertTrue(AnalyticsScrubber.isAllowedValue("step", it)) }
        listOf("screensaver", "battery").forEach { assertTrue(AnalyticsScrubber.isAllowedValue("permission", it)) }
        assertEquals(mapOf("step" to "screensaver"), AnalyticsScrubber.clean(AnalyticsEvents.ONBOARDING_STEP, mapOf("step" to "screensaver")))
        assertEquals(mapOf("source" to "watcher"), AnalyticsScrubber.clean(AnalyticsEvents.FIRST_DOCK, mapOf("source" to "watcher")))
        assertEquals(mapOf("template" to "split"), AnalyticsScrubber.clean(AnalyticsEvents.TEMPLATE_CHANGED, mapOf("template" to "split")))
        assertEquals(
            mapOf("widget" to "now_playing", "side" to "left"),
            AnalyticsScrubber.clean(AnalyticsEvents.WIDGET_ADDED, mapOf("widget" to "now_playing", "side" to "left"))
        )
        assertEquals(mapOf("duration" to "30_to_120_min"), AnalyticsScrubber.clean(AnalyticsEvents.SESSION_END, mapOf("duration" to "30_to_120_min")))
        assertTrue(AnalyticsScrubber.isAllowedValue("count", 7))
        assertTrue(AnalyticsScrubber.isAllowedValue("count", 0L))
    }

    @Test fun `events with no properties pass with none`() {
        assertEquals(emptyMap<String, Any>(), AnalyticsScrubber.clean(AnalyticsEvents.TASK_ADDED, emptyMap()))
        assertEquals(emptyMap<String, Any>(), AnalyticsScrubber.clean(AnalyticsEvents.SHUTDOWN_USED, emptyMap()))
    }

    @Test fun `durations are bucketed`() {
        fun code(seconds: Long) = AnalyticsScrubber.DurationBucket.of(seconds).code
        assertEquals("under_5_min", code(0))
        assertEquals("under_5_min", code(299))
        assertEquals("5_to_30_min", code(300))
        assertEquals("5_to_30_min", code(1_799))
        assertEquals("30_to_120_min", code(1_800))
        assertEquals("30_to_120_min", code(7_200))
        assertEquals("over_120_min", code(7_201))
    }

    @Test fun `the local log maps to the same names with codes and buckets`() {
        assertEquals(mapOf("source" to "dock_now"), AnalyticsScrubber.fromLocalEvent(AnalyticsEvents.SESSION_START, "DOCK_NOW"))
        assertEquals(mapOf("duration" to "5_to_30_min"), AnalyticsScrubber.fromLocalEvent(AnalyticsEvents.SESSION_END, "600"))
        assertEquals(mapOf("widget" to "dial", "side" to "right"), AnalyticsScrubber.fromLocalEvent(AnalyticsEvents.WIDGET_ADDED, "DIAL:right"))
        // Another app's widget is one code, never its name or package.
        assertEquals(mapOf("widget" to "app_widget", "side" to "left"), AnalyticsScrubber.fromLocalEvent(AnalyticsEvents.WIDGET_ADDED, "APP_WIDGET:left"))
        assertFalse(AnalyticsScrubber.clean(AnalyticsEvents.WIDGET_ADDED, mapOf("widget" to "com.example.notes", "side" to "left"))?.containsKey("widget") ?: false)
        assertEquals(mapOf("permission" to "dnd_access"), AnalyticsScrubber.fromLocalEvent(AnalyticsEvents.PERMISSION_GRANTED, "DND_ACCESS"))
        assertEquals(mapOf("template" to "github"), AnalyticsScrubber.fromLocalEvent(AnalyticsEvents.TEMPLATE_INTEREST, "github"))
    }

    // ── The demand test: template_interest ───────────────────────────────────────────────────────────────────────────

    @Test fun `template_interest passes with github and claude_usage`() {
        assertEquals(mapOf("template" to "github"), AnalyticsScrubber.clean(AnalyticsEvents.TEMPLATE_INTEREST, mapOf("template" to "github")))
        assertEquals(mapOf("template" to "claude_usage"), AnalyticsScrubber.clean(AnalyticsEvents.TEMPLATE_INTEREST, mapOf("template" to "claude_usage")))
        assertTrue(AnalyticsScrubber.isAllowedEvent(AnalyticsEvents.TEMPLATE_INTEREST))
    }

    @Test fun `template_interest rejects a real template name and free text`() {
        for (text in DockTemplate.entries.map { it.name.lowercase() } + freeText + listOf("GitHub", "github ", "claude usage")) {
            val cleaned = AnalyticsScrubber.clean(AnalyticsEvents.TEMPLATE_INTEREST, mapOf("template" to text))!!
            assertFalse("template_interest let '$text' through", cleaned.containsKey("template"))
        }
        assertEquals(emptyMap<String, Any>(), AnalyticsScrubber.clean(AnalyticsEvents.TEMPLATE_INTEREST, mapOf("template" to 1, "source" to "github")))
    }

    @Test fun `template_changed still rejects github and claude_usage`() {
        for (code in listOf("github", "claude_usage")) {
            assertEquals(emptyMap<String, Any>(), AnalyticsScrubber.clean(AnalyticsEvents.TEMPLATE_CHANGED, mapOf("template" to code)))
            assertFalse(AnalyticsScrubber.isAllowedValue("template", code))
        }
        assertEquals(mapOf("template" to "bold"), AnalyticsScrubber.clean(AnalyticsEvents.TEMPLATE_CHANGED, mapOf("template" to "bold")))
    }

    @Test fun `the interest codes are exactly the Coming soon cards`() {
        assertEquals(
            ComingSoonTemplate.entries.map { it.code }.toSet(),
            AnalyticsScrubber.EVENT_CODES.getValue(AnalyticsEvents.TEMPLATE_INTEREST).getValue("template")
        )
    }

    // ── The code lists match the app's enums ────────────────────────────────────────────────────────────────────────

    @Test fun `the template and widget codes are exactly the app's enums`() {
        assertEquals(DockTemplate.entries.map { it.name.lowercase() }.toSet(), AnalyticsScrubber.CODES.getValue("template"))
        assertEquals(WidgetKind.entries.map { it.name.lowercase() }.toSet(), AnalyticsScrubber.CODES.getValue("widget"))
    }

    // ── reminder_fired ──────────────────────────────────────────────────────────────────────────────────────────────

    @Test fun `reminder_fired passes with exact and inexact`() {
        assertTrue(AnalyticsScrubber.isAllowedEvent(AnalyticsEvents.REMINDER_FIRED))
        for (kind in listOf("exact", "inexact")) {
            assertEquals(mapOf("kind" to kind), AnalyticsScrubber.clean(AnalyticsEvents.REMINDER_FIRED, mapOf("kind" to kind)))
            assertEquals(mapOf("kind" to kind), AnalyticsScrubber.fromLocalEvent(AnalyticsEvents.REMINDER_FIRED, kind))
        }
        assertEquals("exact", com.auradock.tasks.reminders.reminderKind(exact = true))
        assertEquals("inexact", com.auradock.tasks.reminders.reminderKind(exact = false))
    }

    @Test fun `reminder_fired carries no task text and nothing but kind`() {
        for (text in freeText + listOf("Exact", "true", "")) {
            assertEquals(emptyMap<String, Any>(), AnalyticsScrubber.clean(AnalyticsEvents.REMINDER_FIRED, mapOf("kind" to text)))
        }
        assertEquals(
            mapOf("kind" to "exact"),
            AnalyticsScrubber.clean(AnalyticsEvents.REMINDER_FIRED, mapOf("kind" to "exact", "title" to "Call the dentist", "count" to 1, "exact" to true))
        )
        // kind is only for reminder_fired
        assertEquals(emptyMap<String, Any>(), AnalyticsScrubber.clean(AnalyticsEvents.TASK_DONE, mapOf("kind" to "exact")))
    }

    @Test fun `every event the app logs is allowed`() {
        val names = AnalyticsEvents::class.java.declaredFields.filter { it.type == String::class.java }.map { it.get(null) as String }
        assertTrue(names.isNotEmpty())
        names.forEach { assertTrue("$it is not in the allow-list", AnalyticsScrubber.isAllowedEvent(it)) }
    }

    @Test fun `the call and arrival events go out with no properties, never a name, number or message`() {
        val build6 = listOf(
            AnalyticsEvents.CALL_SHOWN, AnalyticsEvents.CALL_ANSWERED, AnalyticsEvents.CALL_DECLINED,
            AnalyticsEvents.NOTIFICATION_ARRIVAL_SHOWN, AnalyticsEvents.NOTIFICATION_DETAILS_OPENED
        )
        val leak = mapOf("caller" to "Priya Sharma", "number" to "+91 98765 43210", "text" to "Dinner at 8?", "app" to "whatsapp", "count" to 1)
        for (event in build6) {
            assertTrue(AnalyticsScrubber.isAllowedEvent(event))
            assertEquals("$event carries nothing", emptyMap<String, Any>(), AnalyticsScrubber.clean(event, leak))
            assertEquals(emptyMap<String, Any?>(), AnalyticsScrubber.fromLocalEvent(event, "Priya Sharma"))
        }
    }
}
