package com.auradock.dock.menu

import com.auradock.dock.DockTemplate
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockVoice
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The mic button's state machine (STANDBY_BUILDS Build 8): tap, edit mode closes, the assistant opens, the orb shows until resume or timeout. */
@OptIn(ExperimentalCoroutinesApi::class)
class DockMenuVoiceTest {
    private class FakeVoice(override val available: Boolean = true, private val works: Boolean = true) : VoiceLauncher {
        var launches = 0
        override fun launch(): Boolean { launches++; return works }
    }

    private class Hints : HintFlag {
        override fun shown() = true
        override fun markShown() = Unit
    }

    private val ran = mutableListOf<DockMenuAction>()
    private val timeout = AuraDockMotion.VoiceListeningTimeout.toLong()

    private fun TestScope.controller(voice: VoiceLauncher?) =
        DockMenuController(backgroundScope, MutableStateFlow(false), Hints(), voice) { ran += it }

    @Test fun `the mic is offered only when the phone has an assistant`() = runTest {
        val with = controller(FakeVoice()); with.onLongPress(0f, 1000f, DockTemplate.BOLD)
        assertTrue(with.menu.value.voice)
        val without = controller(FakeVoice(available = false)); without.onLongPress(0f, 1000f, DockTemplate.BOLD)
        assertFalse(without.menu.value.voice)
        val none = controller(null); none.onLongPress(0f, 1000f, DockTemplate.BOLD)
        assertFalse(none.menu.value.voice)
    }

    @Test fun `tapping the mic closes edit mode first and opens the assistant once it has gone`() = runTest {
        val voice = FakeVoice()
        val c = controller(voice)
        c.onLongPress(0f, 1000f, DockTemplate.BOLD)
        c.openVoice()
        assertFalse(c.menu.value.open)
        assertEquals(0, voice.launches)
        assertFalse(c.listening.value)
        c.onSheetGone()
        assertEquals(1, voice.launches)
        assertTrue(c.listening.value)
        c.onSheetGone()
        assertEquals(1, voice.launches)
        assertTrue(ran.isEmpty())
    }

    @Test fun `the mic does nothing when edit mode is closed or there is no assistant`() = runTest {
        val voice = FakeVoice()
        val c = controller(voice)
        c.openVoice(); c.onSheetGone()
        assertEquals(0, voice.launches)
        val none = controller(FakeVoice(available = false)); none.onLongPress(0f, 1000f, DockTemplate.BOLD); none.openVoice()
        assertTrue(none.menu.value.open)
    }

    @Test fun `the orb shows from the tap and hides when the dock resumes`() = runTest {
        val c = controller(FakeVoice())
        c.onLongPress(0f, 1000f, DockTemplate.BOLD); c.openVoice(); c.onSheetGone()
        assertTrue(c.listening.value)
        c.onResumed()
        assertFalse(c.listening.value)
    }

    @Test fun `the orb hides after thirty seconds if the dock never resumed`() = runTest {
        val c = controller(FakeVoice())
        c.onLongPress(0f, 1000f, DockTemplate.BOLD); c.openVoice(); c.onSheetGone()
        advanceTimeBy(timeout - 1); runCurrent()
        assertTrue(c.listening.value)
        advanceTimeBy(2); runCurrent()
        assertFalse(c.listening.value)
    }

    @Test fun `no orb when the assistant could not be opened`() = runTest {
        val c = controller(FakeVoice(works = false))
        c.onLongPress(0f, 1000f, DockTemplate.BOLD); c.openVoice(); c.onSheetGone()
        assertFalse(c.listening.value)
    }

    @Test fun `closing the menu another way drops a pending mic, and the dock closing hides the orb`() = runTest {
        val voice = FakeVoice()
        val c = controller(voice)
        c.onLongPress(0f, 1000f, DockTemplate.BOLD); c.openVoice(); c.dismiss(); c.onSheetGone()
        assertEquals(0, voice.launches)
        c.onLongPress(0f, 1000f, DockTemplate.BOLD); c.openVoice(); c.onSheetGone()
        assertTrue(c.listening.value)
        c.onDockHidden()
        assertFalse(c.listening.value)
    }

    @Test fun `the menu rules are unchanged by the mic`() {
        assertEquals(listOf(DockMenuAction.EXIT), dockMenuActions(focusOn = false, template = DockTemplate.BOLD, splitEditing = false))
    }

    @Test fun `the blob stays inside its swing and closes its loop`() {
        val w = AuraDockVoice.Wobble
        for (a in 0 until 72) for (p in 0 until 16) {
            val r = blobRadius((a * 2 * Math.PI / 72).toFloat(), (p * 2 * Math.PI / 16).toFloat())
            assertTrue(r >= 1f - w - 1e-4f && r <= 1f + w + 1e-4f)
        }
        assertEquals(blobRadius(0.7f, 0f), blobRadius(0.7f, (2 * Math.PI).toFloat()), 1e-4f)
    }
}
