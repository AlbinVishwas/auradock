package com.auradock.dock

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.auradock.ui.theme.AuraDockDigital
import java.time.Instant
import java.time.ZoneId

/**
 * When the next alarm the user set on the phone (the clock app's alarm, from [AlarmManager.getNextAlarmClock]) rings, or null when none is
 * set. No permission is needed to read it. Only the time is read, never the alarm's label or the app that set it.
 */
fun readNextAlarm(context: Context): Long? =
    runCatching { context.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.triggerTime }.getOrNull()

/**
 * The next alarm while a dock is showing: read when it appears, again whenever [minute] ticks, and at once when the system says the next
 * alarm changed ([AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED], listened to only while this is in composition).
 */
@Composable
fun rememberNextAlarm(minute: Long, read: () -> Long?): Long? {
    val context = LocalContext.current
    val latestRead by rememberUpdatedState(read)
    var alarm by remember { mutableStateOf(read()) }
    LaunchedEffect(minute) { alarm = latestRead() }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) { alarm = latestRead() }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    return alarm
}

/** Whether Bold shows the next alarm (StandBy Build 2, Float): only when one is set and rings within [AuraDockDigital.FloatAlarmWindowMillis] (12 h) of [now]. */
fun floatShowsAlarm(alarmMillis: Long?, now: Long): Boolean =
    alarmMillis != null && alarmMillis >= now && alarmMillis - now <= AuraDockDigital.FloatAlarmWindowMillis

/** The alarm's time as the dock writes it: "8:00 AM" on a 12-hour clock, "08:00" on a 24-hour one. */
fun alarmTimeLabel(alarmMillis: Long, use24Hour: Boolean, zone: ZoneId = ZoneId.systemDefault()): String {
    val t = Instant.ofEpochMilli(alarmMillis).atZone(zone)
    if (use24Hour) return "%02d:%02d".format(t.hour, t.minute)
    val hour = (t.hour % 12).let { if (it == 0) 12 else it }
    return "%d:%02d %s".format(hour, t.minute, if (t.hour < 12) "AM" else "PM")
}
