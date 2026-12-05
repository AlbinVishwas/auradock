package com.auradock.dock.split

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The stack model with other apps' widgets and Smart Rotate (Build 5): saved form, migration of what older versions saved, and edits. */
class SplitAppWidgetModelTest {
    private val app = WidgetKind.APP_WIDGET

    @Test fun `a stack saved before Build 5 reads as before, with no app widget and Smart Rotate off`() {
        val s = decodeStacks("L:DIAL,BIG_DATE|R:MONTH,WEATHER")
        assertEquals(listOf(WidgetKind.DIAL, WidgetKind.BIG_DATE), s.left)
        assertEquals(listOf(WidgetKind.MONTH, WidgetKind.WEATHER), s.right)
        assertNull(s.leftApp)
        assertNull(s.rightApp)
        assertFalse(s.smartLeft)
        assertFalse(s.smartRight)
    }

    @Test fun `an app widget and Smart Rotate survive saving`() {
        val s = SplitStacks(
            left = listOf(WidgetKind.DIAL, app), right = listOf(WidgetKind.MONTH, WidgetKind.WEATHER),
            leftApp = 4711, smartRight = true
        )
        val saved = encodeStacks(s)
        assertEquals("L:DIAL,APP_WIDGET|R:MONTH,WEATHER|AL:4711|SR:1", saved)
        assertEquals(s, decodeStacks(saved))
    }

    @Test fun `an app widget with no id, or a damaged id, is dropped when read`() {
        assertEquals(listOf(WidgetKind.DIAL), decodeStacks("L:DIAL,APP_WIDGET|R:MONTH").left)
        assertEquals(listOf(WidgetKind.DIAL), decodeStacks("L:DIAL,APP_WIDGET|R:MONTH|AL:abc").left)
        assertEquals(SplitStacks().left, decodeStacks("L:APP_WIDGET|R:MONTH").left) // only an app widget, and no id: the default
    }

    @Test fun `an id with no app widget in the stack is ignored`() {
        val s = decodeStacks("L:DIAL|R:MONTH|AL:9")
        assertNull(s.leftApp)
        assertEquals(emptySet<Int>(), s.appIds)
    }

    @Test fun `each side may hold its own app widget`() {
        val s = decodeStacks("L:DIAL,APP_WIDGET|R:MONTH,APP_WIDGET|AL:1|AR:2")
        assertEquals(listOf(WidgetKind.DIAL, app), s.left)
        assertEquals(listOf(WidgetKind.MONTH, app), s.right)
        assertEquals(setOf(1, 2), s.appIds)
    }

    @Test fun `Smart Rotate needs two widgets to rotate between`() {
        assertFalse(decodeStacks("L:DIAL|R:MONTH|SL:1").smartLeft)
        assertTrue(decodeStacks("L:DIAL,WEATHER|R:MONTH|SL:1").smartLeft)
    }

    @Test fun `the app widget is not a plain tile in the Add widget sheet`() {
        val stacks = SplitStacks()
        assertFalse(app in availableToAdd(stacks, SplitSide.LEFT))
        assertFalse(app in availableToAdd(stacks, SplitSide.RIGHT))
    }

    @Test fun `saving an edit keeps the id with its widget`() {
        val base = SplitStacks(listOf(WidgetKind.DIAL), listOf(WidgetKind.MONTH))
        val added = applyEdit(base, SplitSide.LEFT, StackEdit(listOf(WidgetKind.DIAL, app), appId = 12, smart = true))
        assertEquals(listOf(WidgetKind.DIAL, app), added.left)
        assertEquals(12, added.leftApp)
        assertTrue(added.smartLeft)
        assertEquals(listOf(WidgetKind.MONTH), added.right) // the other side is untouched

        val removed = applyEdit(added, SplitSide.LEFT, StackEdit(listOf(WidgetKind.DIAL), appId = 12, smart = false))
        assertNull(removed.leftApp) // the widget is gone, so is its id
        assertFalse(removed.smartLeft)
    }

    @Test fun `an app widget with no id cannot be saved`() {
        val s = applyEdit(SplitStacks(), SplitSide.LEFT, StackEdit(listOf(WidgetKind.DIAL, app), appId = null))
        assertEquals(listOf(WidgetKind.DIAL), s.left)
    }

    @Test fun `a built-in widget still lives on one side only, and an app widget does not move the other side's`() {
        val base = SplitStacks(listOf(WidgetKind.DIAL, app), listOf(WidgetKind.MONTH, app), leftApp = 1, rightApp = 2)
        val next = applyEdit(base, SplitSide.RIGHT, StackEdit(listOf(WidgetKind.DIAL, app), appId = 2))
        assertEquals(listOf(app), next.left) // the Dial moved to the right; the left keeps its app widget
        assertEquals(1, next.leftApp)
        assertEquals(listOf(WidgetKind.DIAL, app), next.right)
        assertEquals(2, next.rightApp)
    }

    @Test fun `the ids a save no longer uses are the ones to free`() {
        val before = SplitStacks(listOf(WidgetKind.DIAL, app), listOf(WidgetKind.MONTH, app), leftApp = 1, rightApp = 2)
        assertEquals(setOf(1), releasedAppIds(before, applyEdit(before, SplitSide.LEFT, StackEdit(listOf(WidgetKind.DIAL), 1))))
        assertEquals(setOf(2), releasedAppIds(before, applyEdit(before, SplitSide.RIGHT, StackEdit(listOf(WidgetKind.MONTH, app), appId = 3))))
        assertEquals(emptySet<Int>(), releasedAppIds(before, applyEdit(before, SplitSide.LEFT, StackEdit(listOf(app, WidgetKind.DIAL), 1))))
    }

    @Test fun `replacing a stack drops an id whose widget left it`() {
        val s = SplitStacks(listOf(WidgetKind.DIAL, app), leftApp = 5)
        assertNull(s.with(SplitSide.LEFT, listOf(WidgetKind.DIAL)).leftApp)
        assertEquals(5, s.with(SplitSide.LEFT, listOf(app, WidgetKind.DIAL)).leftApp)
    }

    @Test fun `the Apps group is named Apps, and the app widget belongs to it`() {
        assertEquals("Apps", WidgetGroup.APP.label)
        assertEquals(WidgetGroup.APP, app.group)
        assertFalse(app.showsTime)
    }

    @Test fun `only the Up next and Now playing widgets open an app`() {
        assertTrue(opensApp(WidgetKind.UP_NEXT))
        assertTrue(opensApp(WidgetKind.NOW_PLAYING))
        assertTrue(WidgetKind.entries.filter { opensApp(it) }.size == 2) // Weather opens nothing, and nor does any other
    }
}
