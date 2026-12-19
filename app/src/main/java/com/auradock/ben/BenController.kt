package com.auradock.ben

import androidx.annotation.StringRes
import com.auradock.R
import com.auradock.dock.DockTemplate
import com.auradock.monitoring.Monitoring
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** A line the sheet shows: a string from the app's resources (with its numbers and names filled in), or words Gemini wrote. */
data class BenText(@StringRes val res: Int? = null, val args: List<Any> = emptyList(), val literal: String? = null) {
    companion object {
        fun of(@StringRes res: Int, vararg args: Any) = BenText(res, args.toList())
        fun words(text: String) = BenText(literal = text)
    }
}

/** What waits under Ben's line. At most one at a time. */
sealed interface BenCard {
    /** "Call Mum?" with a button that does it and a Cancel. Used for what reaches outside AuraDock (a call, an alarm). */
    data class Confirm(val question: BenText, val confirm: BenText, val command: BenCommand, val target: String? = null) : BenCard

    /** Two or more things matched: the user taps the one meant. */
    data class Choose(val question: BenText, val options: List<Option>) : BenCard
    data class Option(val label: String, val id: Long)

    /** Ben did it at once; Undo reverses it for [BenConfig.UNDO_MILLIS]. */
    data class Undo(val message: BenText) : BenCard

    /** A permission is needed first (Contacts), asked in words before the system asks. */
    data class Allow(val question: BenText, val allow: BenText, val forContacts: Boolean) : BenCard
}

data class BenUiState(
    val open: Boolean = false,
    /** Waiting for Gemini. */
    val busy: Boolean = false,
    /** The mic is listening now: the avatar pulses. */
    val listening: Boolean = false,
    /** What the user typed or said, as it was sent. */
    val heard: String? = null,
    /** Ben's one line. */
    val reply: BenText? = null,
    val card: BenCard? = null,
    /** Whether a mic button is shown: the phone can turn speech into text. */
    val micAvailable: Boolean = false
)

/**
 * The state behind Ben's sheet (0.5.0), one per place that shows it (the app's [com.auradock.ui.viewmodel.StandbyViewModel], the screensaver). No Compose
 * and no Android classes: the sheet reads [state] and calls [ask], [onMic], [confirm], [choose], [undo], [close]; the phone is reached only through [hands],
 * [speech] and the callbacks, so all of it is tested with fakes.
 *
 * The rules, from the brief:
 *  - Gemini only picks; this runs the action and writes what is shown, so Ben never says a thing is done unless the app did it.
 *  - Calling a contact and setting an alarm always show a confirmation card first. Everything else runs at once and shows an Undo card for 5 seconds.
 *  - Anything Ben cannot do gets one short line saying what he can.
 *  - A call is only ever a dialer with the number filled in; there is no CALL_PHONE permission.
 */
class BenController(
    private val scope: CoroutineScope,
    private val brain: BenBrain,
    private val hands: BenHands,
    private val speech: BenSpeech,
    /** Whether the mic may be used now. */
    private val micAllowed: () -> Boolean,
    /** Asks for the mic (the system's prompt, shown only the first time it is needed). The host calls [onMicGranted] when it is allowed. Null where it cannot ask (the screensaver). */
    private val requestMic: (() -> Unit)? = null,
    /** Asks for Contacts, same way; the host calls [onContactsGranted]. */
    private val requestContacts: (() -> Unit)? = null,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: () -> ZoneId = { ZoneId.systemDefault() },
    private val locale: () -> Locale = { Locale.getDefault() }
) {
    private val _state = MutableStateFlow(BenUiState(micAvailable = speech.available))
    val state: StateFlow<BenUiState> = _state.asStateFlow()

    private val asks = ArrayDeque<Long>()
    private var job: Job? = null
    private var undoJob: Job? = null
    private var undoAction: (suspend () -> Unit)? = null
    private var pendingContactQuery: String? = null
    private var voiceSession = false
    private var closeJob: Job? = null

    /** Opens the sheet. [listen] is a voice opening ("Hey Ben"): the mic starts at once, and the sheet closes itself after the answer. */
    fun open(listen: Boolean = false) {
        closeJob?.cancel()
        voiceSession = listen
        _state.value = BenUiState(open = true, micAvailable = speech.available)
        if (listen) onMic()
    }

    fun close() {
        voiceSession = false
        closeJob?.cancel()
        job?.cancel()
        undoJob?.cancel()
        speech.stop()
        undoAction = null
        _state.value = BenUiState(micAvailable = speech.available)
    }

    /** Text typed or said. Blank is ignored. */
    fun ask(text: String) {
        val said = text.trim()
        if (said.isEmpty() || _state.value.busy) return
        speech.stop()
        closeJob?.cancel()
        undoJob?.cancel(); undoAction = null
        if (!underRateLimit()) {
            _state.update { it.copy(heard = said, reply = BenText.of(R.string.ben_busy), card = null, listening = false) }
            return
        }
        _state.update { it.copy(heard = said, busy = true, reply = null, card = null, listening = false) }
        job = scope.launch {
            val answer = brain.ask(said, nowWords())
            _state.update { it.copy(busy = false) }
            when (answer) {
                is BenAnswer.Say -> reply(BenText.words(answer.text.take(MAX_REPLY_CHARS)))
                is BenAnswer.Failed -> reply(BenText.of(failureText(answer.why)))
                is BenAnswer.Pick -> when (val parsed = BenCommands.parse(answer.name, answer.args, clock(), zone())) {
                    is BenParse.Ok -> run(parsed.command)
                    is BenParse.Refused -> reply(BenText.of(refusalText(parsed.reason)))
                }
            }
        }
    }

    /** The mic button: listens, then asks with what was heard. */
    fun onMic() {
        if (!speech.available) { reply(BenText.of(R.string.ben_no_speech)); return }
        if (!micAllowed()) {
            val ask = requestMic
            if (ask == null) reply(BenText.of(R.string.ben_mic_open_app)) else ask()
            return
        }
        if (_state.value.listening) { speech.stop(); _state.update { it.copy(listening = false) }; return }
        undoJob?.cancel(); undoAction = null
        _state.update { it.copy(listening = true, heard = null, reply = null, card = null) }
        speech.start(
            onFinal = { words -> _state.update { it.copy(listening = false) }; ask(words) },
            onError = { error ->
                _state.update { it.copy(listening = false) }
                reply(BenText.of(if (error == BenSpeechError.NOTHING_HEARD) R.string.ben_heard_nothing else R.string.ben_no_speech))
            }
        )
    }

    /** The mic was just allowed (the system prompt, or settings): listen now. */
    fun onMicGranted() { if (_state.value.open) onMic() }

    /** Contacts were just allowed: the call that waited goes on. */
    fun onContactsGranted() {
        val name = pendingContactQuery ?: return
        pendingContactQuery = null
        scope.launch { run(BenCommand.CallContact(name)) }
    }

    /** "Call" or "Set alarm" on a confirmation card. */
    fun confirm() {
        val card = _state.value.card
        when (card) {
            is BenCard.Confirm -> {
                _state.update { it.copy(card = null) }
                scope.launch { doConfirmed(card) }
            }
            is BenCard.Allow -> {
                _state.update { it.copy(card = null) }
                if (card.forContacts) { val ask = requestContacts; if (ask == null) reply(BenText.of(R.string.ben_contacts_open_app)) else ask() }
            }
            else -> Unit
        }
    }

    /** Cancel on a confirmation card, or Not now on a permission card. Nothing ran. */
    fun dismissCard() {
        if (_state.value.card is BenCard.Allow) pendingContactQuery = null
        _state.update { it.copy(card = null, reply = null) }
    }

    /** One of several matches was tapped. */
    fun choose(optionId: Long) {
        val card = _state.value.card as? BenCard.Choose ?: return
        val picked = card.options.firstOrNull { it.id == optionId } ?: return
        _state.update { it.copy(card = null) }
        scope.launch { chosen(card, picked) }
    }

    /** The Undo card's button. */
    fun undo() {
        val action = undoAction ?: return
        undoJob?.cancel(); undoAction = null
        _state.update { it.copy(card = null) }
        scope.launch { action(); reply(BenText.of(R.string.ben_undone)) }
    }

    // ── Running a command ──────────────────────────────────────────────────────────────────────────────────────────────

    private var choiceRun: (suspend (Long) -> Unit)? = null

    private suspend fun run(command: BenCommand) {
        when (command) {
            is BenCommand.CompleteTask -> completeTask(command.taskTitle)
            is BenCommand.CreateReminder -> createReminder(command)
            is BenCommand.SetAlarm -> {
                val time = hands.formatClock(command.hour, command.minute)
                val question = if (command.label != null) BenText.of(R.string.ben_alarm_ask_label, time, command.label) else BenText.of(R.string.ben_alarm_ask, time)
                card(BenCard.Confirm(question, BenText.of(R.string.ben_alarm_confirm), command))
            }
            is BenCommand.CallContact -> callContact(command.name)
            is BenCommand.SwitchTemplate -> switchTemplate(command.name)
            is BenCommand.StartTimer -> startTimer(command.minutes)
        }
    }

    private suspend fun completeTask(query: String) {
        val tasks = hands.openTasksToday()
        when (val found = FuzzyMatch.find(query, tasks) { it.title }) {
            FuzzyMatch.Result.None -> reply(BenText.of(R.string.ben_task_none))
            is FuzzyMatch.Result.One -> finishTask(found.item)
            is FuzzyMatch.Result.Many -> {
                choiceRun = { id -> tasks.firstOrNull { it.id == id }?.let { finishTask(it) } }
                card(BenCard.Choose(BenText.of(R.string.ben_task_which), found.items.map { BenCard.Option(it.title, it.id) }))
            }
        }
    }

    private suspend fun finishTask(task: BenTask) {
        hands.setTaskDone(task.id, true)
        offerUndo(BenText.of(R.string.ben_task_done, task.title)) { hands.setTaskDone(task.id, false) }
    }

    private suspend fun createReminder(command: BenCommand.CreateReminder) {
        val id = hands.addReminder(command.text, command.atMillis)
        if (id == null) { reply(BenText.of(R.string.ben_reminder_failed)); return }
        val whenText = hands.formatWhen(command.atMillis)
        val message = if (hands.remindersExact) BenText.of(R.string.ben_reminder_set, command.text, whenText) else BenText.of(R.string.ben_reminder_set_late, command.text, whenText)
        offerUndo(message) { hands.removeTask(id) }
    }

    private suspend fun callContact(name: String) {
        if (!hands.canReadContacts) {
            pendingContactQuery = name
            card(BenCard.Allow(BenText.of(R.string.ben_contacts_why), BenText.of(R.string.ben_contacts_allow), forContacts = true))
            return
        }
        val people = hands.contactsNamed(name)
        when (val found = FuzzyMatch.find(name, people) { it.name }) {
            FuzzyMatch.Result.None -> reply(BenText.of(R.string.ben_contact_none, name))
            is FuzzyMatch.Result.One -> askToCall(found.item)
            is FuzzyMatch.Result.Many -> {
                choiceRun = { id -> people.firstOrNull { it.id == id }?.let { askToCall(it) } }
                card(BenCard.Choose(BenText.of(R.string.ben_contact_which), found.items.map { BenCard.Option(it.name, it.id) }))
            }
        }
    }

    private fun askToCall(person: BenContact) {
        card(BenCard.Confirm(BenText.of(R.string.ben_call_ask, person.name), BenText.of(R.string.ben_call_confirm), BenCommand.CallContact(person.name), target = person.number))
    }

    private fun switchTemplate(name: String) {
        when (val found = FuzzyMatch.find(name, DockTemplate.available) { it.label }) {
            is FuzzyMatch.Result.One -> {
                val before = hands.currentTemplate()
                hands.switchTemplate(found.item)
                offerUndo(BenText.of(R.string.ben_template_done, found.item.label)) { hands.switchTemplate(before) }
            }
            else -> reply(BenText.of(R.string.ben_template_none, DockTemplate.available.joinToString(", ") { it.label }))
        }
    }

    private fun startTimer(minutes: Int) {
        if (!hands.startTimer(minutes)) { reply(BenText.of(R.string.ben_timer_failed)); return }
        offerUndo(BenText.of(R.string.ben_timer_started, minutes)) { hands.cancelTimer() }
    }

    private suspend fun doConfirmed(card: BenCard.Confirm) {
        when (val command = card.command) {
            is BenCommand.CallContact -> {
                val number = card.target
                if (number != null && hands.dial(number)) reply(BenText.of(R.string.ben_call_opened, command.name)) else reply(BenText.of(R.string.ben_call_failed))
            }
            is BenCommand.SetAlarm ->
                if (hands.setAlarm(command.hour, command.minute, command.label)) reply(BenText.of(R.string.ben_alarm_sent, hands.formatClock(command.hour, command.minute)))
                else reply(BenText.of(R.string.ben_alarm_failed))
            else -> Unit
        }
    }

    private suspend fun chosen(card: BenCard.Choose, picked: BenCard.Option) {
        val run = choiceRun ?: return
        choiceRun = null
        run(picked.id)
    }

    // ── Helpers ────────────────────────────────────────────────────────────────────────────────────────────────────────

    private fun reply(text: BenText) { _state.update { it.copy(reply = text, card = null) }; armAutoClose() }
    private fun card(card: BenCard) = _state.update { it.copy(card = card, reply = null) }

    /** After a voice opening, the sheet goes once Ben has answered and nothing waits for a tap. */
    private fun armAutoClose() {
        if (!voiceSession) return
        closeJob?.cancel()
        closeJob = scope.launch {
            delay(BenConfig.VOICE_CLOSE_MILLIS)
            val s = _state.value
            if (!s.busy && !s.listening && (s.card == null || s.card is BenCard.Undo)) close()
        }
    }

    private fun offerUndo(message: BenText, action: suspend () -> Unit) {
        undoAction = action
        _state.update { it.copy(card = BenCard.Undo(message), reply = null) }
        undoJob?.cancel()
        undoJob = scope.launch {
            delay(BenConfig.UNDO_MILLIS)
            undoAction = null
            _state.update { s -> if (s.card is BenCard.Undo) s.copy(card = null, reply = (s.card as BenCard.Undo).message) else s }
            armAutoClose()
        }
    }

    private fun underRateLimit(): Boolean {
        val now = clock()
        while (asks.isNotEmpty() && now - asks.first() >= 60_000L) asks.removeFirst()
        if (asks.size >= BenConfig.MAX_ASKS_PER_MINUTE) { Monitoring.breadcrumb("ben", "rate_limited"); return false }
        asks.addLast(now)
        return true
    }

    private fun nowWords(): String =
        ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(clock()), zone()).format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy, HH:mm (O)", locale()))

    @StringRes
    private fun failureText(why: BenFailure): Int = when (why) {
        BenFailure.OFFLINE -> R.string.ben_offline
        BenFailure.SLOW -> R.string.ben_slow
        BenFailure.BUSY -> R.string.ben_busy
        BenFailure.BLOCKED -> R.string.ben_blocked
        BenFailure.OTHER -> R.string.ben_error
    }

    @StringRes
    private fun refusalText(reason: BenRefusal): Int = when (reason) {
        BenRefusal.UNKNOWN_FUNCTION -> R.string.ben_cannot
        BenRefusal.MISSING_VALUE -> R.string.ben_missing
        BenRefusal.BAD_TIME -> R.string.ben_bad_time
        BenRefusal.TIME_PASSED -> R.string.ben_time_passed
        BenRefusal.BAD_LENGTH -> R.string.ben_bad_length
    }

    private companion object {
        const val MAX_REPLY_CHARS = 240
    }
}
