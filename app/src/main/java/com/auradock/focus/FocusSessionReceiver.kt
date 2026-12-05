package com.auradock.focus

import android.content.Context
import android.content.Intent
import com.auradock.tasks.reminders.HiltBroadcastReceiver
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** A started focus session's end alarm, and setting it again after a restart or an update (0.4.2). Not exported. */
@AndroidEntryPoint
class FocusSessionReceiver : HiltBroadcastReceiver() {
    @Inject lateinit var session: FocusSession

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            FocusSession.ACTION_END -> session.end()
            else -> session.restore()
        }
    }
}
