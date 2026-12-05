package com.auradock.dock.live

import android.content.Context
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.SystemClock
import com.auradock.ui.theme.AuraDockLive
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The things that can take the whole dock: the timer, the focus session, and the track that is playing. */
enum class LiveKind { TIMER, FOCUS, MUSIC }

/** Rings when a timer is over. Behind an interface so the hub can be tested without a speaker. */
interface AlarmPlayer {
    fun start()
    fun stop()
}

/**
 * The default alarm ringtone, looped, on the alarm stream (it rings with the phone on silent, and "alarms only" lets it through).
 * [context] is asked each time, so the player can be built before the app has handed its context over.
 */
class RingtoneAlarmPlayer(private val context: () -> Context?) : AlarmPlayer {
    private var ringtone: Ringtone? = null

    override fun start() {
        stop()
        val c = context() ?: return
        runCatching {
            val uri = RingtoneManager.getActualDefaultRingtoneUri(c, RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val r = RingtoneManager.getRingtone(c, uri) ?: return
            r.audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) r.isLooping = true
            r.play()
            ringtone = r
        }
    }

    override fun stop() {
        runCatching { ringtone?.stop() }
        ringtone = null
    }
}

/**
 * The state of the live activities, kept in one place so the app's dock and the screensaver share it: the timer, which activity (if any)
 * is full screen, and whether the focus session has been put on the dock as an activity. No Android types here but the alarm: [clock] is a
 * monotonic reading in milliseconds and [scope] runs the timer's finish, so a test drives both by hand.
 *
 * When a timer ends the hub opens it full screen (so there is something to tap), lets the bar flash [AuraDockLive.FlashCount] times, then
 * starts the alarm; the alarm stops when the timer is cancelled or dismissed, or after [AuraDockLive.AlarmMaxMs].
 */
class LiveActivityHub(
    private val clock: () -> Long,
    private val scope: CoroutineScope,
    private val alarm: AlarmPlayer
) {
    val timer = TimerMachine(clock)

    private val _fullScreen = MutableStateFlow<LiveKind?>(null)

    /** The activity that is full screen now, or null (the pills show what is running). */
    val fullScreen: StateFlow<LiveKind?> = _fullScreen.asStateFlow()

    private val _focusPinned = MutableStateFlow(false)

    /** True once the focus session has been put on the dock as an activity. A session runs whenever the dock does, so it only gets a pill when asked. */
    val focusPinned: StateFlow<Boolean> = _focusPinned.asStateFlow()

    private var finishJob: Job? = null

    /** The current monotonic reading, for the screens that draw from it. */
    fun now(): Long = clock()

    /** Starts a timer of [minutes] and shows it full screen. False if the length is not allowed. */
    fun startTimer(minutes: Int): Boolean {
        alarm.stop()
        if (!timer.start(minutes)) return false
        _fullScreen.value = LiveKind.TIMER
        scheduleFinish()
        return true
    }

    /** The round button in the fill: pause a running timer, resume a paused one. */
    fun togglePause() {
        when (timer.snapshot.phaseAt(clock())) {
            TimerPhase.RUNNING -> { finishJob?.cancel(); timer.pause() }
            TimerPhase.PAUSED -> { timer.resume(); scheduleFinish() }
            else -> Unit
        }
    }

    /** Cancel (or, once it has finished, stop the alarm and dismiss): back to idle. */
    fun cancelTimer() {
        finishJob?.cancel()
        alarm.stop()
        timer.cancel()
        if (_fullScreen.value == LiveKind.TIMER) _fullScreen.value = null
    }

    private fun scheduleFinish() {
        finishJob?.cancel()
        finishJob = scope.launch {
            while (!timer.settle()) {
                val left = timer.snapshot.remaining(clock())
                delay(if (left <= 0L) 1L else left)
            }
            _fullScreen.value = LiveKind.TIMER
            delay(AuraDockLive.FlashTotalMs)
            alarm.start()
            delay(AuraDockLive.AlarmMaxMs)
            cancelTimer()
        }
    }

    fun openFullScreen(kind: LiveKind) { _fullScreen.value = kind }

    /** Back, a swipe down, or the pill's reverse: the full screen closes to the pill. A finished timer that is closed is dismissed (its alarm stops). */
    fun closeFullScreen() {
        if (_fullScreen.value == LiveKind.TIMER && timer.snapshot.phaseAt(clock()) == TimerPhase.FINISHED) {
            cancelTimer()
        } else {
            _fullScreen.value = null
        }
    }

    /** Puts the focus session on the dock as an activity (pill and full screen). */
    fun showFocus() {
        _focusPinned.value = true
        _fullScreen.value = LiveKind.FOCUS
    }

    fun hideFocus() {
        _focusPinned.value = false
        if (_fullScreen.value == LiveKind.FOCUS) _fullScreen.value = null
    }
}

/**
 * What the entry points to the timer (edit mode's "Timer", the dashboard's Timer sheet) need from the live activities: whether a timer is
 * on (running, paused or finished), a way to start one of a preset length, and a way to bring the running one full screen. Behind an
 * interface so the menu and the sheet are tested without the hub's clock and alarm.
 */
interface TimerEntry {
    val running: Boolean
    /** Starts a timer of [minutes] and shows it full screen. False if the length is not allowed. */
    fun start(minutes: Int): Boolean
    /** Brings the running timer full screen. */
    fun show()
}

/** [TimerEntry] over the shared hub. */
class HubTimerEntry(private val hub: LiveActivityHub) : TimerEntry {
    override val running: Boolean get() = hub.timer.snapshot.phase != TimerPhase.IDLE
    override fun start(minutes: Int): Boolean = hub.startTimer(minutes)
    override fun show() = hub.openFullScreen(LiveKind.TIMER)
}

/**
 * The process-wide hub and the start API. The dock (in the app and as a screensaver) and anything that wants to start a timer use this one
 * object. [init] gives it the application context (for the alarm); call it once from `Application.onCreate`.
 */
object LiveActivities {
    @Volatile private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    val hub: LiveActivityHub by lazy {
        LiveActivityHub(
            clock = SystemClock::elapsedRealtime,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
            alarm = RingtoneAlarmPlayer { appContext }
        )
    }

    /** Starts a timer of [minutes] (the presets are [TimerPresetsMinutes]) and opens it full screen. False if the length is not allowed. */
    fun startTimer(minutes: Int): Boolean = hub.startTimer(minutes)

    /** Puts the focus session on the dock as an activity. */
    fun showFocus() = hub.showFocus()

    /** The timer as the dock's edit mode and the app's Timer sheet use it (Build 4 entry points). */
    val timerEntry: TimerEntry by lazy { HubTimerEntry(hub) }

    /** Opens the Now playing full screen (it shows only while something is playing or paused). */
    fun showNowPlaying() = hub.openFullScreen(LiveKind.MUSIC)
}

/**
 * What is running, in the order the pills sit: the timer (running, paused or finished), the track while it plays, and the focus session
 * once it has been put on the dock and a session is on.
 */
fun runningActivities(timer: TimerPhase, musicPlaying: Boolean, focusPinned: Boolean, sessionLive: Boolean): List<LiveKind> = buildList {
    if (timer != TimerPhase.IDLE) add(LiveKind.TIMER)
    if (musicPlaying) add(LiveKind.MUSIC)
    if (focusPinned && sessionLive) add(LiveKind.FOCUS)
}

/** Music starting while docked opens Now playing full screen: only if the user turned that on, only on the change to playing, and never over another full screen. */
fun shouldAutoOpenMusic(wasPlaying: Boolean, isPlaying: Boolean, setting: Boolean, fullScreen: LiveKind?): Boolean =
    setting && isPlaying && !wasPlaying && fullScreen == null
