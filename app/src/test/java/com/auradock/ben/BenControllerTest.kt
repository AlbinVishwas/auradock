package com.auradock.ben

import com.auradock.R
import com.auradock.dock.DockTemplate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BenControllerTest {
    private class FakeHands : BenHands {
        override var canReadContacts = true
        var tasks = mutableListOf(BenTask(1, "Stretch"), BenTask(2, "Buy milk"))
        val done = mutableSetOf<Long>()
        val added = mutableListOf<Pair<String, Long>>()
        var people = listOf(BenContact(10, "Mum", "+911111"), BenContact(11, "Dad", "+912222"))
        val dialled = mutableListOf<String>()
        val alarms = mutableListOf<Triple<Int, Int, String?>>()
        var template = DockTemplate.BOLD
        var timerMinutes: Int? = null
        override suspend fun openTasksToday() = tasks.filter { it.id !in done }
        override suspend fun setTaskDone(id: Long, done: Boolean) { if (done) this.done += id else this.done -= id }
        override suspend fun addReminder(text: String, atMillis: Long): Long? { added += text to atMillis; return 99 }
        override suspend fun removeTask(id: Long) { added.clear() }
        override val remindersExact = true
        override fun setAlarm(hour: Int, minute: Int, label: String?): Boolean { alarms += Triple(hour, minute, label); return true }
        override suspend fun contactsNamed(query: String) = people
        override fun dial(number: String): Boolean { dialled += number; return true }
        override fun currentTemplate() = template
        override fun switchTemplate(template: DockTemplate) { this.template = template }
        override fun startTimer(minutes: Int): Boolean { timerMinutes = minutes; return true }
        override fun cancelTimer() { timerMinutes = null }
        override fun formatWhen(millis: Long) = "when"
        override fun formatClock(hour: Int, minute: Int) = "%d:%02d".format(hour, minute)
    }

    private class FakeSpeech(override val available: Boolean = true) : BenSpeech {
        override val onDevice = true
        var started = 0
        var finish: ((String) -> Unit)? = null
        var fail: ((BenSpeechError) -> Unit)? = null
        override fun start(done: (String) -> Unit, failed: (BenSpeechError) -> Unit) { started++; finish = done; fail = failed }
        override fun stop() {}
    }

    private class Rig(scope: TestScope, val answer: () -> BenAnswer, val hands: FakeHands = FakeHands(), val speech: FakeSpeech = FakeSpeech(), mic: Boolean = true) {
        var micAsked = 0
        var contactsAsked = 0
        val asked = mutableListOf<String>()
        val ben = BenController(
            scope = scope, brain = { text, _ -> asked += text; answer() }, hands = hands, speech = speech,
            micAllowed = { mic }, requestMic = { micAsked++ }, requestContacts = { contactsAsked++ },
            clock = { scope.testScheduler.currentTime + 1_000_000L }
        )
        val state get() = ben.state.value
    }

    private fun TestScope.rig(mic: Boolean = true, speech: FakeSpeech = FakeSpeech(), hands: FakeHands = FakeHands(), answer: () -> BenAnswer) =
        Rig(TestScope(StandardTestDispatcher(testScheduler)), answer, hands, speech, mic)

    private fun pick(name: String, vararg args: Pair<String, Any?>) = BenAnswer.Pick(name, mapOf(*args))

    @Test fun `a task is finished at once and can be undone`() = runTest {
        val r = rig { pick("completeTask", "taskTitle" to "stretch") }
        r.ben.ask("I stretched"); runCurrent()
        assertTrue(1L in r.hands.done)
        assertTrue(r.state.card is BenCard.Undo)
        r.ben.undo(); runCurrent()
        assertFalse(1L in r.hands.done)
        assertNull(r.state.card)
    }

    @Test fun `the undo card goes after five seconds and the task stays done`() = runTest {
        val r = rig { pick("completeTask", "taskTitle" to "stretch") }
        r.ben.ask("x"); runCurrent()
        advanceTimeBy(BenConfig.UNDO_MILLIS - 1); runCurrent()
        assertTrue(r.state.card is BenCard.Undo)
        advanceTimeBy(2); runCurrent()
        assertNull(r.state.card)
        assertTrue(1L in r.hands.done)
    }

    @Test fun `two tasks that fit are asked about and nothing is finished until one is tapped`() = runTest {
        val hands = FakeHands().apply { tasks = mutableListOf(BenTask(1, "Call Mum"), BenTask(2, "Call Dad")) }
        val r = rig(hands = hands) { pick("completeTask", "taskTitle" to "call") }
        r.ben.ask("call done"); runCurrent()
        val card = r.state.card as BenCard.Choose
        assertTrue(hands.done.isEmpty())
        r.ben.choose(card.options.first { it.label == "Call Dad" }.id); runCurrent()
        assertEquals(setOf(2L), hands.done)
    }

    @Test fun `a task that is not there is said plainly and nothing changes`() = runTest {
        val r = rig { pick("completeTask", "taskTitle" to "dentist") }
        r.ben.ask("done"); runCurrent()
        assertEquals(R.string.ben_task_none, r.state.reply?.res)
        assertTrue(r.hands.done.isEmpty())
    }

    @Test fun `a call always waits for a confirmation and only opens the dialer`() = runTest {
        val r = rig { pick("callContact", "name" to "mum") }
        r.ben.ask("call mum"); runCurrent()
        val card = r.state.card as BenCard.Confirm
        assertEquals(listOf("Mum"), card.question.args)
        assertTrue(r.hands.dialled.isEmpty())
        r.ben.confirm(); runCurrent()
        assertEquals(listOf("+911111"), r.hands.dialled)
    }

    @Test fun `cancelling the call card dials nothing`() = runTest {
        val r = rig { pick("callContact", "name" to "mum") }
        r.ben.ask("call mum"); runCurrent()
        r.ben.dismissCard(); runCurrent()
        assertTrue(r.hands.dialled.isEmpty())
        assertNull(r.state.card)
    }

    @Test fun `an alarm waits for a confirmation, then goes to the clock app`() = runTest {
        val r = rig { pick("setAlarm", "hour" to 7.0, "minute" to 30.0, "label" to "Gym") }
        r.ben.ask("alarm"); runCurrent()
        assertTrue(r.state.card is BenCard.Confirm)
        assertTrue(r.hands.alarms.isEmpty())
        r.ben.confirm(); runCurrent()
        assertEquals(listOf(Triple(7, 30, "Gym")), r.hands.alarms)
    }

    @Test fun `without contacts access Ben asks in words first, then goes on with the call`() = runTest {
        val hands = FakeHands().apply { canReadContacts = false }
        val r = rig(hands = hands) { pick("callContact", "name" to "dad") }
        r.ben.ask("call dad"); runCurrent()
        assertTrue(r.state.card is BenCard.Allow)
        r.ben.confirm(); runCurrent()
        assertEquals(1, r.contactsAsked)
        hands.canReadContacts = true
        r.ben.onContactsGranted(); runCurrent()
        assertTrue(r.state.card is BenCard.Confirm)
    }

    @Test fun `switching the template runs at once and undo puts the old one back`() = runTest {
        val r = rig { pick("switchTemplate", "name" to "Solar") }
        r.ben.ask("solar"); runCurrent()
        assertEquals(DockTemplate.SOLAR, r.hands.template)
        r.ben.undo(); runCurrent()
        assertEquals(DockTemplate.BOLD, r.hands.template)
    }

    @Test fun `an unknown template is not guessed`() = runTest {
        val r = rig { pick("switchTemplate", "name" to "Neon") }
        r.ben.ask("neon"); runCurrent()
        assertEquals(DockTemplate.BOLD, r.hands.template)
        assertEquals(R.string.ben_template_none, r.state.reply?.res)
    }

    @Test fun `a timer starts at once and undo cancels it`() = runTest {
        val r = rig { pick("startTimer", "minutes" to 25.0) }
        r.ben.ask("25 minutes"); runCurrent()
        assertEquals(25, r.hands.timerMinutes)
        r.ben.undo(); runCurrent()
        assertNull(r.hands.timerMinutes)
    }

    @Test fun `a reminder becomes a task with a time and undo removes it`() = runTest {
        val r = rig { pick("createReminder", "text" to "call bank", "time" to "2999-01-01T09:00") }
        r.ben.ask("remind me"); runCurrent()
        assertEquals("call bank", r.hands.added.single().first)
        r.ben.undo(); runCurrent()
        assertTrue(r.hands.added.isEmpty())
    }

    @Test fun `what Gemini says is shown as it is and nothing runs`() = runTest {
        val r = rig { BenAnswer.Say("Hello there.") }
        r.ben.ask("hi"); runCurrent()
        assertEquals("Hello there.", r.state.reply?.literal)
        assertTrue(r.hands.done.isEmpty() && r.hands.dialled.isEmpty() && r.hands.alarms.isEmpty())
    }

    @Test fun `an unknown function or a refused value never runs anything and says what Ben can do`() = runTest {
        val r = rig { pick("callEmergency", "number" to "112") }
        r.ben.ask("x"); runCurrent()
        assertEquals(R.string.ben_cannot, r.state.reply?.res)
        assertTrue(r.hands.dialled.isEmpty())
    }

    @Test fun `a failed ask shows one short reason`() = runTest {
        val r = rig { BenAnswer.Failed(BenFailure.OFFLINE) }
        r.ben.ask("x"); runCurrent()
        assertEquals(R.string.ben_offline, r.state.reply?.res)
        assertFalse(r.state.busy)
    }

    @Test fun `only the words go to Gemini, and blank asks are ignored`() = runTest {
        val r = rig { BenAnswer.Say("ok") }
        r.ben.ask("   "); runCurrent()
        r.ben.ask(" start a timer "); runCurrent()
        assertEquals(listOf("start a timer"), r.asked)
    }

    @Test fun `the twenty first ask inside a minute is not sent`() = runTest {
        val r = rig { BenAnswer.Say("ok") }
        repeat(BenConfig.MAX_ASKS_PER_MINUTE + 1) { r.ben.ask("a$it"); runCurrent() }
        assertEquals(BenConfig.MAX_ASKS_PER_MINUTE, r.asked.size)
        assertEquals(R.string.ben_busy, r.state.reply?.res)
    }

    @Test fun `the mic asks for permission first, then listens, then asks with what was heard`() = runTest {
        val denied = rig(mic = false) { BenAnswer.Say("ok") }
        denied.ben.open(); denied.ben.onMic()
        assertEquals(1, denied.micAsked)
        assertEquals(0, denied.speech.started)

        val r = rig { BenAnswer.Say("ok") }
        r.ben.open(); r.ben.onMic()
        assertTrue(r.state.listening)
        r.speech.finish!!("set a timer"); runCurrent()
        assertFalse(r.state.listening)
        assertEquals(listOf("set a timer"), r.asked)
    }

    @Test fun `hearing nothing says so, and a phone with no speech recogniser has no mic button`() = runTest {
        val r = rig { BenAnswer.Say("ok") }
        r.ben.open(); r.ben.onMic()
        r.speech.fail!!(BenSpeechError.NOTHING_HEARD); runCurrent()
        assertEquals(R.string.ben_heard_nothing, r.state.reply?.res)
        assertFalse(rig(speech = FakeSpeech(available = false)) { BenAnswer.Say("ok") }.state.micAvailable)
    }

    @Test fun `a sheet opened by voice closes itself after the answer, one opened by hand stays`() = runTest {
        val voice = rig { BenAnswer.Say("ok") }
        voice.ben.open(listen = true)
        voice.speech.finish!!("hello"); runCurrent()
        assertTrue(voice.state.open)
        advanceTimeBy(BenConfig.VOICE_CLOSE_MILLIS + 1); runCurrent()
        assertFalse(voice.state.open)

        val hand = rig { BenAnswer.Say("ok") }
        hand.ben.open()
        hand.ben.ask("hi"); runCurrent()
        advanceTimeBy(BenConfig.VOICE_CLOSE_MILLIS * 3); runCurrent()
        assertTrue(hand.state.open)
    }

    @Test fun `a voice sheet does not close while a card waits for a tap`() = runTest {
        val r = rig { pick("callContact", "name" to "mum") }
        r.ben.open(listen = true)
        r.speech.finish!!("call mum"); runCurrent()
        advanceTimeBy(BenConfig.VOICE_CLOSE_MILLIS * 3); runCurrent()
        assertTrue(r.state.card is BenCard.Confirm)
        assertTrue(r.state.open)
    }
}
