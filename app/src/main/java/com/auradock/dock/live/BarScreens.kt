package com.auradock.dock.live

import com.auradock.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.auradock.ui.theme.AuraDockLive
import kotlinx.coroutines.delay

/**
 * The layout the timer and the focus session share: the left part of the screen filled with [fill] (its width is [fraction] of the bar
 * region, drawn at [alpha]), the round [buttons] inside it, and on the right, on black, a small [label] with [time] huge in Fredoka.
 *
 * [fraction] and [alpha] are read while drawing, so a running bar changes every frame without recomposing anything; only [time] is a
 * parameter (it changes once a second).
 */
@Composable
fun BarActivityScreen(
    label: String,
    time: String,
    fill: Color,
    fraction: () -> Float,
    alpha: () -> Float,
    modifier: Modifier = Modifier,
    buttons: @Composable ColumnScope.() -> Unit = {}
) {
    Box(modifier.fillMaxSize().background(AuraDockLive.Stage)) {
        Box(
            Modifier.fillMaxSize().drawBehind {
                val width = size.width * AuraDockLive.BarShare * fraction()
                if (width > 0f) drawRect(fill, size = Size(width, size.height), alpha = alpha())
            }
        )
        Column(
            Modifier.align(Alignment.CenterStart).padding(start = AuraDockLive.BarInset),
            verticalArrangement = Arrangement.spacedBy(AuraDockLive.ButtonGap),
            content = buttons
        )
        Column(
            Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(1f - AuraDockLive.BarShare).padding(horizontal = AuraDockLive.RightInset),
            verticalArrangement = Arrangement.Center
        ) {
            BasicText(text = label.uppercase(), style = AuraDockLive.LabelStyle.copy(color = AuraDockLive.Label), maxLines = 1)
            Spacer(Modifier.height(AuraDockLive.LabelGap))
            BasicText(
                text = time,
                style = AuraDockLive.TimeStyle.copy(color = AuraDockLive.Time),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                autoSize = TextAutoSize.StepBased(minFontSize = AuraDockLive.TimeMin, maxFontSize = AuraDockLive.TimeMax)
            )
        }
    }
}

/** A 44dp round button on the fill: a 20% black circle with a near-white icon. */
@Composable
fun LiveRoundButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(AuraDockLive.ButtonSize)
            .clip(CircleShape)
            .background(AuraDockLive.ButtonCircle)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = AuraDockLive.ButtonIcon, modifier = Modifier.size(AuraDockLive.ButtonIconSize))
    }
}

/**
 * The time to show for [snapshot], changing once a second (rounded up, like the dock's other countdowns) and not at all while paused or
 * finished. [clock] is the same monotonic clock the machine runs on.
 */
@Composable
fun rememberTimerText(snapshot: TimerSnapshot, clock: () -> Long): State<String> =
    produceState(formatClock(snapshot.remaining(clock())), snapshot) {
        while (true) {
            val left = snapshot.remaining(clock())
            value = formatClock(left)
            if (snapshot.phaseAt(clock()) != TimerPhase.RUNNING) break
            delay(untilNextSecond(left))
        }
    }

/** A reading of [clock] refreshed once per frame while [active] and until [done] says so, for draw-phase reads (nothing recomposes when it changes). */
@Composable
private fun rememberFrameClock(active: Boolean, clock: () -> Long, key: Any?, done: (Long) -> Boolean): androidx.compose.runtime.MutableLongState {
    val frame = remember { mutableLongStateOf(clock()) }
    LaunchedEffect(active, key) {
        frame.longValue = clock()
        while (active && !done(frame.longValue)) withFrameMillis { frame.longValue = clock() }
    }
    return frame
}

/**
 * The timer, full screen: the yellow fill shrinks from the right as time runs out (linear, in real time), pulsing in the last 10 seconds;
 * the pause/play and cancel buttons sit in the fill; a finished timer flashes its bar three times and rings until a tap or Cancel.
 */
@Composable
fun TimerLiveScreen(
    snapshot: TimerSnapshot,
    clock: () -> Long,
    onTogglePause: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val phase = snapshot.phase
    // Frames run while it is running, and for the flashes after it finishes; a ringing, flashed-out screen is still.
    val frame = rememberFrameClock(
        active = phase == TimerPhase.RUNNING || phase == TimerPhase.FINISHED, clock = clock, key = snapshot,
        done = { at -> snapshot.phaseAt(at) == TimerPhase.FINISHED && snapshot.sinceFinished(at) >= AuraDockLive.FlashTotalMs }
    )
    val time by rememberTimerText(snapshot, clock)
    val finished = phase == TimerPhase.FINISHED
    BarActivityScreen(
        label = "Timer",
        time = time,
        fill = AuraDockLive.TimerFill,
        fraction = {
            val at = frame.longValue
            if (snapshot.phaseAt(at) == TimerPhase.FINISHED) 1f else snapshot.fraction(at)
        },
        alpha = {
            val at = frame.longValue
            when (snapshot.phaseAt(at)) {
                TimerPhase.RUNNING -> pulseAlpha(snapshot.remaining(at))
                TimerPhase.FINISHED -> flashAlpha(snapshot.sinceFinished(at))
                else -> 1f
            }
        },
        // A finished timer is stopped by a tap anywhere.
        modifier = modifier.pointerInput(finished) { if (finished) detectTapGestures { onCancel() } }
    ) {
        if (!finished) {
            val paused = phase == TimerPhase.PAUSED
            LiveRoundButton(if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, if (paused) "Resume timer" else "Pause timer", onTogglePause)
        }
        LiveRoundButton(Icons.Rounded.Close, if (finished) "Stop alarm" else "Cancel timer", onCancel)
    }
}

/**
 * The focus session as an activity: the same layout in the session colour, the label "Focus", and the time the session has gone on counting
 * up. The bar covers one hour of the session and starts over. [startElapsed] is the session's start on [clock]. The one button takes it off the dock.
 */
@Composable
fun FocusLiveScreen(startElapsed: Long, clock: () -> Long, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    val elapsed = remember { mutableLongStateOf(clock() - startElapsed) }
    LaunchedEffect(startElapsed) {
        while (true) {
            val e = (clock() - startElapsed).coerceAtLeast(0L)
            elapsed.longValue = e
            delay(1000L - e % 1000L)
        }
    }
    BarActivityScreen(
        label = "Focus",
        time = formatClock((elapsed.longValue / 1000L) * 1000L),
        fill = AuraDockLive.FocusFill,
        fraction = { focusFraction(elapsed.longValue) },
        alpha = { 1f },
        modifier = modifier
    ) {
        LiveRoundButton(Icons.Rounded.Close, stringResource(R.string.dock_remove_focus), onRemove)
    }
}
