package com.auradock.dock.menu

import com.auradock.dock.DockTemplate
import com.auradock.dock.live.TimerEntry
import com.auradock.dock.live.MAX_TIMER_MINUTES
import com.auradock.dock.split.SplitSide
import com.auradock.ui.theme.AuraDockMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The dock menu as the UI draws it. [actions] are fixed when it opens, so nothing in the row moves while it is up. [open] goes false as soon as
 * it is dismissed or an action is chosen; the sheet stays composed while it leaves and reports [DockMenuController.onSheetGone] at the end.
 */
data class DockMenuState(
    val open: Boolean = false,
    val actions: List<DockMenuAction> = emptyList(),
    /** The half of a Split dock the long press was on: what Edit widgets edits. */
    val editSide: SplitSide = SplitSide.LEFT,
    /** The template on screen when edit mode opened: its name shows above the card, and Bold gets its colour dots. */
    val template: DockTemplate = DockTemplate.default,
    /** Whether the phone has an assistant to open: edit mode shows its mic button only then. Fixed when it opens. */
    val voice: Boolean = false,
    /** Whether edit mode offers its "Timer" action (Build 4): fixed when it opens. Off where there is no timer to start (previews, tests). */
    val timer: Boolean = false,
    /** A timer is on when edit mode opens: "Timer" then brings it full screen instead of showing the presets. */
    val timerRunning: Boolean = false,
    /** Only an inexact end alarm can be set (no exact alarms permission): the presets say "May be a few minutes late". Fixed when it opens. */
    val timerInexact: Boolean = false,
    /** Opened from the Photos page: edit mode is titled "Photos" and offers no colour dots (no face is showing). */
    val photos: Boolean = false
)

/**
 * The state behind the dock's long-press menu and its one-time hint, one per dock: [com.auradock.ui.viewmodel.StandbyViewModel] owns the
 * in-app dock's, the screensaver owns its own. No Compose inside: the UI reads [menu], [hint] and [splitEditing] and reports touches back.
 *
 * - A long press opens the menu (ignored while it is open). It closes on a tap outside, Back, or [AuraDockMotion.DockMenuIdle] with no touch on it.
 * - "Timer" (Build 4; [timer] set) is not a [DockMenuAction]: it needs a length. [startTimer] and [showTimer] close the menu and run once it has gone, like the mic.
 * - Choosing an action closes the menu first; the action runs once, when the sheet has gone ([onSheetGone]).
 * - Edit widgets is handled here (it opens Split's edit mode for the half that was pressed, [splitEditing]); Exit and End focus go to [onAction].
 *   End focus runs only if Focus is still on by then; afterwards the dock shows [focusOffNotice] and the menu stops offering End focus
 *   until the dock closes.
 * - The hint ("Touch and hold for options.") appears once ever, [AuraDockMotion.DockHintDelay] after the dock is showing with nothing else up
 *   (no morning question, no notification strip, no menu), stays [AuraDockMotion.DockHintShown], and is then marked shown. Opening the menu
 *   before or during it also marks it shown.
 */
class DockMenuController(
    private val scope: CoroutineScope,
    private val focusOn: StateFlow<Boolean>,
    private val hints: HintFlag,
    private val voice: VoiceLauncher? = null,
    private val timer: TimerEntry? = null,
    /** Whether "Start Focus" is offered now (the choice is "Ask", Do Not Disturb is allowed, Focus is off). */
    private val canStartFocus: () -> Boolean = { false },
    /** Opens Ben's sheet (0.5.0). Null where there is no Ben (previews, tests): the control group then has no Ben button. */
    private val benEntry: (() -> Unit)? = null,
    private val onAction: (DockMenuAction) -> Unit
) {
    private val _menu = MutableStateFlow(DockMenuState())
    val menu: StateFlow<DockMenuState> = _menu.asStateFlow()

    private val _hint = MutableStateFlow(false)
    /** True while the one-time hint is on screen. */
    val hint: StateFlow<Boolean> = _hint.asStateFlow()

    private val _splitEditing = MutableStateFlow<SplitSide?>(null)
    /** The half of the Split dock in edit mode, or null. */
    val splitEditing: StateFlow<SplitSide?> = _splitEditing.asStateFlow()

    private val _focusOffNotice = MutableStateFlow(false)
    /** True for [AuraDockMotion.FocusOffNotice] after End focus ran: the dock shows "Focus ended". */
    val focusOffNotice: StateFlow<Boolean> = _focusOffNotice.asStateFlow()

    private val _controls = MutableStateFlow(false)
    /** True while the small control group (Exit dock, Timer) shows: from a tap on the dock for [AuraDockMotion.DockControlsShown]. */
    val controls: StateFlow<Boolean> = _controls.asStateFlow()

    private val _timerSheet = MutableStateFlow(false)
    /** True while the quick timer sheet is up on the dock (the chips: tap one and the timer starts). */
    val timerSheet: StateFlow<Boolean> = _timerSheet.asStateFlow()

    /** What the quick timer sheet needs: the length used last (it shows first), and whether only an inexact end alarm is possible. */
    val timerEntry: TimerEntry? get() = timer

    private val _listening = MutableStateFlow(false)
    /**
     * True while the phone's assistant is thought to be listening (Build 8): from the mic tap, once edit mode has gone, until the dock is
     * resumed ([onResumed]) or [AuraDockMotion.VoiceListeningTimeout]. The dock shows the orb meanwhile.
     */
    val listening: StateFlow<Boolean> = _listening.asStateFlow()

    private var pending: DockMenuAction? = null
    private var pendingVoice = false
    private var pendingTimer: TimerRequest? = null
    private var listeningJob: Job? = null
    private var idleJob: Job? = null
    private var noticeJob: Job? = null
    private var controlsJob: Job? = null
    private var sheetJob: Job? = null
    // End focus was used on this dock: it is not offered again until the dock closes, even if Focus came back on meanwhile.
    private var focusUndone = false

    private sealed interface TimerRequest {
        data class Start(val minutes: Int) : TimerRequest
        data object Show : TimerRequest
    }

    private enum class HintPhase { WAITING, COUNTING, SHOWING, DONE }
    private var hintPhase = if (hints.shown()) HintPhase.DONE else HintPhase.WAITING
    private var hintJob: Job? = null

    /** A long press on the dock at [x] in a dock [width] wide. */
    fun onLongPress(x: Float, width: Float, template: DockTemplate, photos: Boolean = false) {
        if (_menu.value.open) return
        finishHint()
        hideControls()
        closeTimerSheet()
        _menu.value = DockMenuState(
            open = true,
            actions = dockMenuActions(focusOn.value && !focusUndone, template, splitEditing = _splitEditing.value != null, canStartFocus = canStartFocus()),
            editSide = sideAt(x, width),
            template = template,
            voice = voice?.available == true,
            timer = timer != null,
            timerRunning = timer?.running == true,
            timerInexact = timer?.inexactOnly == true,
            photos = photos
        )
        pending = null
        pendingVoice = false
        pendingTimer = null
        restartIdle()
    }

    /** Any touch on the sheet: the idle time starts again. */
    fun onSheetTouched() {
        if (_menu.value.open) restartIdle()
    }

    /** A tap outside, Back, or the idle time: closes without doing anything. */
    fun dismiss() {
        pending = null
        pendingVoice = false
        pendingTimer = null
        close()
    }

    /** A pill: closes the menu; the action runs when the sheet has gone. */
    fun choose(action: DockMenuAction) {
        if (!_menu.value.open || action !in _menu.value.actions) return
        pending = action
        close()
    }

    /** The mic button: closes edit mode; the assistant opens when it has gone ([onSheetGone]). Ignored when there is no assistant. */
    fun openVoice() {
        if (!_menu.value.open || !_menu.value.voice) return
        pending = null
        pendingVoice = true
        close()
    }

    /** A preset under "Timer" ([TimerPresetsMinutes]): closes edit mode; the timer starts, full screen, when it has gone ([onSheetGone]). */
    fun startTimer(minutes: Int) {
        if (!_menu.value.open || !_menu.value.timer || minutes !in 1..MAX_TIMER_MINUTES) return
        pending = null
        pendingVoice = false
        pendingTimer = TimerRequest.Start(minutes)
        close()
    }

    /** "Timer" while one is already on: closes edit mode; the running timer comes full screen when it has gone. */
    fun showTimer() {
        if (!_menu.value.open || !_menu.value.timer) return
        pending = null
        pendingVoice = false
        pendingTimer = TimerRequest.Show
        close()
    }

    /**
     * A tap on the dock that no control took: the control group shows (Exit dock, Timer) and goes again after [AuraDockMotion.DockControlsShown].
     * Ignored while edit mode, the quick timer sheet or a long press is up.
     */
    fun onDockTapped() {
        if (_menu.value.open || _timerSheet.value || _splitEditing.value != null) return
        _controls.value = true
        restartControlsTimer()
    }

    /** Any touch on the group: it stays another [AuraDockMotion.DockControlsShown]. */
    fun onControlsTouched() {
        if (_controls.value) restartControlsTimer()
    }

    private fun restartControlsTimer() {
        controlsJob?.cancel()
        controlsJob = scope.launch {
            delay(AuraDockMotion.DockControlsShown.toLong())
            _controls.value = false
        }
    }

    private fun hideControls() {
        controlsJob?.cancel()
        _controls.value = false
    }

    /** Whether the control group offers Ben. */
    val benAvailable: Boolean get() = benEntry != null

    /** "Ben" in the control group: the group goes and Ben's sheet opens. */
    fun onBenTapped() {
        val open = benEntry ?: return
        hideControls()
        open()
    }

    /** "Exit dock" in the control group. */
    fun exitFromControls() {
        hideControls()
        onAction(DockMenuAction.EXIT)
    }

    /**
     * "Timer" in the control group: with none running the quick timer sheet opens (chips, one tap starts); with one running it comes full screen.
     * Both need the dock's timer; without one (previews, tests) nothing happens.
     */
    fun onTimerTapped() {
        val entry = timer ?: return
        hideControls()
        if (entry.running) { entry.show(); return }
        _timerSheet.value = true
        restartSheetIdle()
    }

    /** A chip on the quick timer sheet: the timer starts at once, full screen, and the sheet closes. */
    fun startQuickTimer(minutes: Int) {
        val entry = timer ?: return
        if (minutes !in 1..MAX_TIMER_MINUTES) return
        closeTimerSheet()
        entry.start(minutes)
    }

    /** Any touch on the sheet: its idle time starts again. */
    fun onTimerSheetTouched() {
        if (_timerSheet.value) restartSheetIdle()
    }

    fun closeTimerSheet() {
        sheetJob?.cancel()
        _timerSheet.value = false
    }

    private fun restartSheetIdle() {
        sheetJob?.cancel()
        sheetJob = scope.launch {
            delay(AuraDockMotion.DockTimerSheetIdle.toLong())
            _timerSheet.value = false
        }
    }

    /** The dock is in front again (the assistant closed): the orb goes. */
    fun onResumed() {
        listeningJob?.cancel()
        _listening.value = false
    }

    private fun startListening() {
        _listening.value = true
        listeningJob?.cancel()
        listeningJob = scope.launch {
            delay(AuraDockMotion.VoiceListeningTimeout.toLong())
            _listening.value = false
        }
    }

    /** The sheet's leave animation ended: runs the chosen action, once. */
    fun onSheetGone() {
        if (_menu.value.open) return
        if (pendingVoice) {
            pendingVoice = false
            if (voice?.launch() == true) startListening()
            return
        }
        pendingTimer?.let {
            pendingTimer = null
            when (it) {
                is TimerRequest.Start -> timer?.start(it.minutes)
                TimerRequest.Show -> timer?.show()
            }
            return
        }
        val action = pending ?: return
        pending = null
        when (action) {
            DockMenuAction.EDIT_WIDGETS -> _splitEditing.value = _menu.value.editSide
            DockMenuAction.UNDO_FOCUS -> if (focusOn.value) {
                onAction(action)
                focusUndone = true
                showFocusOffNotice()
            }
            DockMenuAction.START_FOCUS -> if (!focusOn.value) {
                focusUndone = false
                onAction(action)
            }
            DockMenuAction.EXIT -> onAction(action)
        }
    }

    /** Split's edit mode opened ([side]) or closed (null) from the dock itself: Done, Back. */
    fun setSplitEditing(side: SplitSide?) {
        _splitEditing.value = side
    }

    /** What is on the dock now, for the hint. Called whenever one of these changes. */
    fun onDockConditions(showing: Boolean, promptShowing: Boolean, stripShowing: Boolean) {
        val met = hintMayStart(
            alreadyShown = hintPhase == HintPhase.DONE,
            dockShowing = showing,
            promptShowing = promptShowing,
            stripShowing = stripShowing,
            menuOpen = _menu.value.open
        )
        when (hintPhase) {
            HintPhase.WAITING -> if (met) startHintCountdown()
            HintPhase.COUNTING -> if (!met) { hintJob?.cancel(); hintPhase = HintPhase.WAITING } // starts again from zero when clear
            HintPhase.SHOWING -> if (!showing) { hintJob?.cancel(); _hint.value = false; hintPhase = HintPhase.WAITING } // dock gone: not counted
            HintPhase.DONE -> Unit
        }
    }

    /** The dock closed or the screensaver is stopping: everything closes, timers stop, a chosen action is dropped. */
    fun onDockHidden() {
        pending = null
        pendingVoice = false
        pendingTimer = null
        onResumed()
        hideControls()
        closeTimerSheet()
        idleJob?.cancel()
        _menu.update { it.copy(open = false) }
        _splitEditing.value = null
        noticeJob?.cancel()
        _focusOffNotice.value = false
        focusUndone = false
        onDockConditions(showing = false, promptShowing = false, stripShowing = false)
    }

    private fun showFocusOffNotice() {
        noticeJob?.cancel()
        _focusOffNotice.value = true
        noticeJob = scope.launch {
            delay(AuraDockMotion.FocusOffNotice.toLong())
            _focusOffNotice.value = false
        }
    }

    private fun close() {
        idleJob?.cancel()
        _menu.update { it.copy(open = false) }
    }

    private fun restartIdle() {
        idleJob?.cancel()
        idleJob = scope.launch {
            delay(AuraDockMotion.DockMenuIdle.toLong())
            dismiss()
        }
    }

    private fun startHintCountdown() {
        hintPhase = HintPhase.COUNTING
        hintJob?.cancel()
        hintJob = scope.launch {
            delay(AuraDockMotion.DockHintDelay.toLong())
            hintPhase = HintPhase.SHOWING
            _hint.value = true
            delay(AuraDockMotion.DockHintShown.toLong())
            finishHint()
        }
    }

    /** The hint has done its job (shown in full, or the menu was opened): hide it and never show it again. */
    private fun finishHint() {
        if (hintPhase == HintPhase.DONE) return
        hintJob?.cancel()
        hintPhase = HintPhase.DONE
        _hint.value = false
        hints.markShown()
    }
}
