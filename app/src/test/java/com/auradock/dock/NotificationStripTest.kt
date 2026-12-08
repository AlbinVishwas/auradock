package com.auradock.dock

import com.auradock.data.NotificationItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StripChipsTest {
    private fun item(key: String = "k", pkg: String = "pkg", app: String = "WhatsApp", title: String = "Priya", content: String = "Dinner at 8?", at: Long = 1) =
        NotificationItem(key, pkg, app, title, content, at)

    @Test fun `chips are one per app, newest first, three then a plus chip`() {
        val items = listOf(
            item("1", "a", at = 1), item("2", "b", at = 5), item("3", "a", at = 9), item("4", "c", at = 3),
            item("5", "d", at = 4), item("6", "e", at = 2)
        )
        assertEquals(listOf("a", "b", "d"), stripChips(items))
        assertEquals(2, stripOverflow(items))
    }

    @Test fun `three apps or fewer have no plus chip`() =
        assertEquals(0, stripOverflow(listOf(item("1", "a"), item("2", "b"), item("3", "c"))))

    @Test fun `the capsule says the message only when allowed, else the app`() {
        val arrival = com.auradock.data.NotificationArrival("k", "p", "WhatsApp", "Priya", " Dinner at 8? ", 1)
        assertEquals("Dinner at 8?", com.auradock.dock.notify.capsuleDetail(arrival, showText = true))
        assertEquals("WhatsApp", com.auradock.dock.notify.capsuleDetail(arrival, showText = false))
        assertEquals("WhatsApp", com.auradock.dock.notify.capsuleDetail(arrival.copy(content = " "), showText = true))
    }

    @Test fun `no notifications, no chips`() = assertTrue(stripChips(emptyList()).isEmpty())
}

class HeldCaptionTest {
    @org.junit.Test fun `counts are shown together`() = org.junit.Assert.assertEquals("6 held · 2 through", heldCaption(6, 2))
    @org.junit.Test fun `a quiet session shows nothing`() = org.junit.Assert.assertNull(heldCaption(0, 0))
    @org.junit.Test fun `one side can be zero`() {
        org.junit.Assert.assertEquals("0 held · 3 through", heldCaption(0, 3))
        org.junit.Assert.assertEquals("4 held · 0 through", heldCaption(4, 0))
    }
    @org.junit.Test fun `negative counts are never shown`() = org.junit.Assert.assertEquals("0 held · 1 through", heldCaption(-2, 1))
}
