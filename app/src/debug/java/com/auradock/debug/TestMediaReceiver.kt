package com.auradock.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.SystemClock

/**
 * Debug builds only. `adb shell am broadcast -a com.auradock.TEST_MEDIA --es cmd start|stop|pause|play` creates, ends or flips a fake media
 * session (a title, an artist, a drawn cover and a 3-minute track), so Now playing can be tried without a music app. `--es cmd timer_1m` starts a
 * 1-minute timer (alarm, notification and all), `timer_cancel` cancels it.
 */
class TestMediaReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getStringExtra("cmd")) {
            "start" -> start(context.applicationContext)
            "stop" -> { session?.release(); session = null }
            "pause" -> set(PlaybackState.STATE_PAUSED)
            "play" -> set(PlaybackState.STATE_PLAYING)
            // The same as the debug page's "Send test events", for scripted checks: a test crash event and a non-fatal report to Sentry's dev environment.
            // PostHog in a debug build: "analytics_on" / "analytics_off" switch it for this install (takes effect at the next start; goes to the dev
            // project with environment=dev). Without a key nothing is sent either way, but every event that WOULD be sent is logged under the tag Analytics.
            // A fake slow wait for checking the aura over a real wait (0.4.2): shows "Bringing in your photos" for two seconds, then the result.
            "aura_wait" -> com.auradock.ui.aura.AuraWaits.app.run(
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default), "Bringing in your photos", { n: Int -> "$n photos added" },
                block = { kotlinx.coroutines.delay(2_000); 4 }
            )
            "aura_wait_fail" -> com.auradock.ui.aura.AuraWaits.app.run(
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default), "Bringing in your photos", { n: Int -> if (n > 0) "$n photos added" else null },
                block = { kotlinx.coroutines.delay(2_000); 0 }
            )
            // Holds the dock's burn-in drift at its far corner (right and up), to check that the screen's left and bottom edges stay covered (0.5.0).
            "drift_max" -> com.auradock.ui.components.BurnInDebug.pinned = true
            "drift_free" -> com.auradock.ui.components.BurnInDebug.pinned = false
            // Pretends the phone app's Answer, Decline and End intents are missing, so the call stack fallback can be tried (0.5.0).
            "call_no_intents" -> com.auradock.dock.notify.CallDebug.skipIntents = true
            "call_intents" -> com.auradock.dock.notify.CallDebug.skipIntents = false
            // Ben without Gemini (0.5.0), to see the sheet's cards on the emulator: `--es cmd ben_pick --es name startTimer --es args minutes=3` makes Ben's next
            // answers that function call (several values: `hour=7,minute=30`); `ben_say --es text "..."` makes him say a line; `ben_live` goes back to Gemini.
            "ben_pick" -> com.auradock.ben.BenDebug.brain = com.auradock.ben.BenBrain { _, _ ->
                val args = (intent.getStringExtra("args") ?: "").split(',').filter { it.contains('=') }.associate { part ->
                    val (k, v) = part.split('=', limit = 2)
                    k to (v.toDoubleOrNull() ?: v)
                }
                com.auradock.ben.BenAnswer.Pick(intent.getStringExtra("name") ?: "", args)
            }
            "ben_say" -> com.auradock.ben.BenDebug.brain = com.auradock.ben.BenBrain { _, _ -> com.auradock.ben.BenAnswer.Say(intent.getStringExtra("text") ?: "") }
            "ben_live" -> com.auradock.ben.BenDebug.brain = null
            "no_blur" -> com.auradock.ui.components.GlassConfig.forceNoBlur = true
            "blur" -> com.auradock.ui.components.GlassConfig.forceNoBlur = false
            "analytics_on" -> com.auradock.analytics.Analytics.setDebugOn(context, true)
            "analytics_off" -> com.auradock.analytics.Analytics.setDebugOn(context, false)
            // The timer's end alarm and notification: "timer_1m" starts a 1-minute timer, "timer_cancel" cancels it (the same as the notification's Cancel).
            "timer_1m" -> com.auradock.dock.live.LiveActivities.startTimer(1)
            "timer_cancel" -> com.auradock.dock.live.LiveActivities.hub.cancelTimer()
            "sentry" -> Thread { com.auradock.monitoring.Monitoring.sendTestEvents(context.applicationContext as android.app.Application) }.start()
        }
    }

    private fun cover(): Bitmap = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888).also { b ->
        val c = Canvas(b)
        c.drawColor(Color.rgb(36, 74, 120))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(250, 200, 90) }
        c.drawCircle(150f, 150f, 90f, p)
        p.color = Color.rgb(36, 74, 120)
        c.drawCircle(150f, 150f, 28f, p)
    }

    private fun start(context: Context) {
        session?.release()
        val s = MediaSession(context, "AuraDockTest")
        s.setCallback(object : MediaSession.Callback() {
            override fun onPlay() = set(PlaybackState.STATE_PLAYING)
            override fun onPause() = set(PlaybackState.STATE_PAUSED)
            override fun onSkipToNext() { title = "Next Song"; publish() }
            override fun onSkipToPrevious() { title = "Slow Morning"; publish() }
        })
        s.isActive = true
        session = s
        title = "Slow Morning"
        state = PlaybackState.STATE_PLAYING
        art = cover()
        publish()
    }

    private fun set(newState: Int) { state = newState; publish() }

    private fun publish() {
        val s = session ?: return
        s.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, "Kavya Rao")
                .putLong(MediaMetadata.METADATA_KEY_DURATION, 180_000L)
                .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art)
                .build()
        )
        s.setPlaybackState(
            PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS)
                .setState(state, 68_000L, if (state == PlaybackState.STATE_PLAYING) 1f else 0f, SystemClock.elapsedRealtime())
                .build()
        )
    }

    private companion object {
        var session: MediaSession? = null
        var title = "Slow Morning"
        var state = PlaybackState.STATE_PLAYING
        var art: Bitmap? = null
    }
}
