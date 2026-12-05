package com.auradock.dock.live

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * Everything that can happen to the timer with no UI: the end alarm going off, and the notification's Pause, Resume, Cancel and Dismiss. It is
 * not exported, so only AuraDock's own alarm and notification buttons reach it. It needs nothing but the context ([TimerController] reads the
 * saved timer), so it works in a freshly started process, after Android killed the app.
 *
 * If the dock's hub happens to be alive in this process it is told to read the saved timer again, so the full screen, the notification and the
 * alarm stay in step; if not, the hub reads it when it is next made.
 */
class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val controller = TimerController(context.applicationContext)
        val hub = LiveActivities.peekHub()
        when (intent.action) {
            ACTION_END -> controller.alarmFired(
                endAt = intent.getLongExtra(EXTRA_END_AT, -1L),
                appAlive = hub != null,
                onScreen = hub?.timerOnScreen == true
            )
            ACTION_PAUSE -> controller.pause()
            ACTION_RESUME -> controller.resume()
            ACTION_CANCEL, ACTION_DISMISS -> controller.cancelled()
            else -> { Log.d(TAG, "unknown action"); return }
        }
        hub?.syncFromStore()
    }

    companion object {
        const val ACTION_END = "com.auradock.action.TIMER_END"
        const val ACTION_PAUSE = "com.auradock.action.TIMER_PAUSE"
        const val ACTION_RESUME = "com.auradock.action.TIMER_RESUME"
        const val ACTION_CANCEL = "com.auradock.action.TIMER_CANCEL"
        const val ACTION_DISMISS = "com.auradock.action.TIMER_DISMISS"

        /** The wall-clock time (epoch ms) the alarm is for: an alarm that does not match the saved timer's end is ignored. */
        const val EXTRA_END_AT = "end_at"

        /** Whether the alarm was set as an exact one. */
        const val EXTRA_EXACT = "exact"
        private const val TAG = "TimerReceiver"
    }
}
