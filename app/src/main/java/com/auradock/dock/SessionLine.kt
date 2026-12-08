package com.auradock.dock

import com.auradock.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.auradock.sessions.LiveSession
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockDockLayout

/**
 * What the dock shows of the docked session: nothing unless focus is on. Every docking is tracked (for the weekly total), but with "Ask" or
 * "Just dock", or after focus was ended, no focus timer may be on screen.
 */
fun dockSessionShown(session: LiveSession?, focusOn: Boolean): SessionSnapshot? =
    session?.takeIf { focusOn }?.let { SessionSnapshot(it.startedAt, it.counts.held, it.counts.through) }

/**
 * How much of the line to fill: how far into the current lap the session is. One lap is [lapMillis] (an hour); after that it
 * starts again, so a long session shows a line that keeps moving rather than one stuck at full. Never below 0 or above 1.
 */
fun sessionLineFill(elapsedMillis: Long, lapMillis: Long): Float {
    if (elapsedMillis <= 0L || lapMillis <= 0L) return 0f
    return (elapsedMillis % lapMillis).toFloat() / lapMillis
}

/**
 * A thin line under the dock that shows how long this session has gone on. Grey, never coral, so the clock stays the
 * loudest thing; it is part of the dock content, so it drifts with it (burn-in), and it only changes once a minute.
 */
@Composable
fun SessionLine(elapsedMillis: Long, modifier: Modifier = Modifier) {
    val fill = sessionLineFill(elapsedMillis, AuraDockDockLayout.SessionLapMinutes * 60_000L)
    val track = AuraDockColors.SessionTrack
    val bar = AuraDockColors.SessionFill
    val minutes = (elapsedMillis / 60_000L).coerceAtLeast(0)
    val description = stringResource(R.string.dock_session_minutes, minutes.toInt())
    Canvas(
        modifier = modifier
            .size(AuraDockDockLayout.sessionLineWidth, AuraDockDockLayout.sessionLineHeight)
            .semantics { contentDescription = description }
    ) {
        val radius = CornerRadius(size.height / 2f)
        drawRoundRect(track, Offset.Zero, size, radius)
        if (fill > 0f) drawRoundRect(bar, Offset.Zero, Size(maxOf(size.width * fill, size.height), size.height), radius)
    }
}
