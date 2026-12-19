package com.auradock

import android.app.Application
import com.auradock.focus.DockFocusController
import com.auradock.sessions.SessionTracker
import com.auradock.tasks.reminders.TaskNotifier
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/** Application entry point. @HiltAndroidApp triggers Hilt's code generation. */
@HiltAndroidApp
class AuraDockApplication : Application() {
    @Inject lateinit var taskNotifier: TaskNotifier
    @Inject lateinit var dockFocus: DockFocusController
    @Inject lateinit var sessionTracker: SessionTracker

    override fun onCreate() {
        super.onCreate() // Hilt injects taskNotifier here
        com.auradock.monitoring.Monitoring.init(this) // crash and performance reporting, no personal content; off in debug builds
        com.auradock.analytics.Analytics.init(this) // anonymous usage counts; off without a key, in debug unless switched on, and when the owner opts out
        com.auradock.dock.live.LiveActivities.init(this) // the timer's alarm needs a context
        com.auradock.ben.BenBackend.init(this) // Firebase and App Check, for Ben's asks to Gemini; nothing is sent until the first ask
        // 0.4.8 removed "Dock from anywhere": drop its notification channel on upgrade.
        getSystemService(android.app.NotificationManager::class.java)?.deleteNotificationChannel("dock_watcher")
        taskNotifier.ensureChannel()
        com.auradock.dock.live.TimerNotifier(this).ensureChannels()
        // If the app was killed while docked, Do Not Disturb may still be ours: no dock is showing in a fresh process, so
        // this puts the user's own settings back.
        dockFocus.refresh()
        // A session left open by a kill is closed at its last checkpoint.
        sessionTracker.recoverOpenSession()
    }
}
