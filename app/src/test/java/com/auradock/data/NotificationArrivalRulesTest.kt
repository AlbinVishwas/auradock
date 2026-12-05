package com.auradock.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Build 6: which notifications pop up on the dock, and which notifications are a ringing call. */
class NotificationArrivalRulesTest {
    private val picked = setOf("com.chat")

    private fun raw(
        pkg: String = "com.chat", ongoing: Boolean = false, summary: Boolean = false, dnd: Boolean = false, allowed: Boolean = false,
        title: String = "Sam", text: String = "hi"
    ) = RawNotification("k", pkg, "Chat", title, text, 1, ongoing, summary, dndActive = dnd, allowedByDnd = allowed)

    // ── arrivals ──────────────────────────────────────────────────────────────

    @Test fun `a brand-new notification from a picked app pops up`() =
        assertTrue(shouldAnnounce(raw(), picked, vip = false, isNew = true))

    @Test fun `an update to one already showing never pops up`() =
        assertFalse(shouldAnnounce(raw(), picked, vip = false, isNew = false))

    @Test fun `an app that is not picked never pops up`() =
        assertFalse(shouldAnnounce(raw(pkg = "com.other"), picked, vip = false, isNew = true))

    @Test fun `ongoing ones, group headers and empty ones never pop up`() {
        assertFalse(shouldAnnounce(raw(ongoing = true), picked, false, true))
        assertFalse(shouldAnnounce(raw(summary = true), picked, false, true))
        assertFalse(shouldAnnounce(raw(title = "", text = ""), picked, false, true))
    }

    @Test fun `with Focus on, a held one (not a picked app) only counts and never pops up`() {
        assertFalse(shouldAnnounce(raw(pkg = "com.other", dnd = true, allowed = false), picked, vip = false, isNew = true))
        assertFalse(shouldAnnounce(raw(pkg = "com.other", dnd = true, allowed = true), picked, vip = true, isNew = true)) // through, but not picked
    }

    @Test fun `with Focus on, a picked app gets through and pops up, as the session line counts it`() {
        assertTrue(shouldAnnounce(raw(dnd = true, allowed = false), picked, vip = false, isNew = true))
        assertTrue(shouldAnnounce(raw(dnd = true, allowed = true), picked, vip = false, isNew = true))
        assertTrue(shouldAnnounce(raw(dnd = true, allowed = false), picked, vip = true, isNew = true))
    }

    @Test fun `the arrival names the app when the sender is blank`() {
        val a = raw(title = "").toArrival()
        assertEquals("Chat", a.title)
        assertEquals("hi", a.content)
        assertNull(a.avatar)
    }

    // ── calls ─────────────────────────────────────────────────────────────────

    private fun signals(
        type: Int? = CALL_TYPE_INCOMING, category: String? = CATEGORY_CALL, ongoing: Boolean = false, fullScreen: Boolean = true,
        dnd: Boolean = false, matches: Boolean = true
    ) = CallSignals(type, category, ongoing, fullScreen, dnd, matches)

    @Test fun `a CallStyle incoming call rings, ongoing or not`() {
        assertTrue(isIncomingCall(signals()))
        assertTrue(isIncomingCall(signals(ongoing = true, fullScreen = false, category = null)))
    }

    @Test fun `a CallStyle call that is ongoing or screening is not ringing`() {
        assertFalse(isIncomingCall(signals(type = 2))) // CALL_TYPE_ONGOING
        assertFalse(isIncomingCall(signals(type = 3))) // CALL_TYPE_SCREENING
    }

    @Test fun `without CallStyle, a call-category notification with a full-screen intent rings`() {
        assertTrue(isIncomingCall(signals(type = null)))
        assertFalse(isIncomingCall(signals(type = null, ongoing = true)))
        assertFalse(isIncomingCall(signals(type = null, fullScreen = false)))
        assertFalse(isIncomingCall(signals(type = null, category = "msg")))
    }

    @Test fun `a call Do Not Disturb silences does not ring on the dock`() {
        assertFalse(isIncomingCall(signals(dnd = true, matches = false)))
        assertTrue(isIncomingCall(signals(dnd = true, matches = true)))
        assertTrue(isIncomingCall(signals(dnd = false, matches = false)))
    }

    @Test fun `the CallStyle intents win over the actions`() =
        assertEquals("A" to "D", pickCallActions("A", "D", listOf("Answer" to "x", "Decline" to "y")))

    @Test fun `without them, actions are matched by title in any case`() =
        assertEquals("ans" to "dec", pickCallActions<String>(null, null, listOf("DECLINE" to "dec", "Mute" to "m", "answer" to "ans")))

    @Test fun `with no matching titles, decline is first and answer last`() =
        assertEquals("second" to "first", pickCallActions<String>(null, null, listOf("Nope" to "first", "Yep" to "second")))

    @Test fun `one unmatched action is neither`() =
        assertEquals(null to null, pickCallActions<String>(null, null, listOf("Speaker" to "s")))

    @Test fun `the subtitle falls back to Incoming call`() {
        assertEquals("Calling mobile…", callSubtitle("Calling mobile…"))
        assertEquals(DEFAULT_CALL_SUBTITLE, callSubtitle("  "))
        assertEquals(DEFAULT_CALL_SUBTITLE, callSubtitle(null))
    }
}
