package com.auradock.ui.screens.dashboard

import androidx.compose.ui.res.stringResource
import com.auradock.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.auradock.data.CalendarEvent
import com.auradock.dock.DockContent
import com.auradock.dock.DockTemplate
import com.auradock.dock.DockUiState
import com.auradock.tasks.TaskEntity
import com.auradock.ui.components.EmptyState
import com.auradock.ui.components.FrameIcons
import com.auradock.ui.components.GlassCard
import com.auradock.ui.components.LocalDockMorph
import com.auradock.ui.components.PrimaryButton
import com.auradock.ui.components.ScaledPreview
import com.auradock.ui.components.SecondaryButton
import com.auradock.ui.components.reportBounds
import com.auradock.ui.theme.AuraDockGallery
import com.auradock.ui.theme.AuraDockPalette
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.theme.AuraDockUiType
import com.auradock.ui.viewmodel.CalendarPermissionUiState

/**
 * The dock card: the live preview of the dock in use, flush with the card's top and sides and fading into the glass, then its name with
 * "Change" and the Dock now button. With [asks], the button opens the focus question; without, it grows into the dock.
 */
@Composable
fun DockCard(
    template: DockTemplate,
    dockState: DockUiState,
    onChange: () -> Unit,
    asks: Boolean,
    onAsk: () -> Unit,
    onDockNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier.fillMaxWidth(), padding = AuraDockSizes.none) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(AuraDockUiDims.DockPreviewRatio)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            Brush.verticalGradient(AuraDockUiDims.DockPreviewFadeStart to AuraDockPalette.Black, 1f to AuraDockPalette.Black.copy(alpha = 0f)),
                            blendMode = BlendMode.DstIn
                        )
                    }
            ) {
                // Laid out at a real landscape size, then shrunk to the card.
                ScaledPreview(designWidth = AuraDockGallery.previewDesignWidth, modifier = Modifier.fillMaxSize()) {
                    androidx.compose.runtime.CompositionLocalProvider(com.auradock.dock.LocalDockPreview provides true) { DockContent(template = template, state = dockState) }
                }
            }
            Column(modifier = Modifier.padding(start = AuraDockUiDims.CardPadding, end = AuraDockUiDims.CardPadding, bottom = AuraDockUiDims.CardPadding)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "YOUR DOCK", style = AuraDockUiType.Caption, color = AuraDockUi.TextTertiary)
                        Text(text = template.label, style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary)
                    }
                    SecondaryButton(text = "Change", onClick = onChange)
                }
                val morph = LocalDockMorph.current
                var pillBounds by remember { mutableStateOf(Rect.Zero) }
                PrimaryButton(
                    text = "Dock now",
                    icon = FrameIcons.DockNow,
                    onClick = { if (asks) onAsk() else morph(pillBounds, onDockNow) },
                    modifier = Modifier.padding(top = AuraDockSpacing.smd).reportBounds { pillBounds = it }
                )
            }
        }
    }
}

/** The events that are on now or still to come today, soonest first, as many as Home shows. */
fun upcomingEvents(events: List<CalendarEvent>, nowMillis: Long): List<CalendarEvent> =
    events.filter { !it.declined && (it.allDay || it.startTime >= nowMillis || it.endTime > nowMillis) }.sortedBy { it.startTime }.take(2)

/** What the Today card says about tasks: the top open one, "All done for today", or nothing. */
enum class TaskLine { TOP, ALL_DONE, NONE }

fun taskLine(tasks: List<TaskEntity>): TaskLine = when {
    tasks.any { !it.done } -> TaskLine.TOP
    tasks.isNotEmpty() -> TaskLine.ALL_DONE
    else -> TaskLine.NONE
}

/** "Nothing planned for today" only when the calendar is readable and empty and there are no tasks either. */
fun nothingPlanned(calendarGranted: Boolean, events: List<CalendarEvent>?, tasks: List<TaskEntity>?, nowMillis: Long): Boolean =
    calendarGranted && events != null && tasks != null && upcomingEvents(events, nowMillis).isEmpty() && tasks.isEmpty()

/** "22:00 – 22:20"; just the start when the end is unknown or the same. */
fun eventTimes(event: CalendarEvent, formatTime: (Long) -> String): String = when {
    event.allDay -> "All day"
    event.endTime > event.startTime -> "${formatTime(event.startTime)} – ${formatTime(event.endTime)}"
    else -> formatTime(event.startTime)
}

/** Today: the next two events, the top open task, and "See all". */
@Composable
fun TodayCard(
    events: List<CalendarEvent>?,
    tasks: List<TaskEntity>?,
    permission: CalendarPermissionUiState,
    nowMillis: Long,
    formatTime: (Long) -> String,
    onToggleTask: (TaskEntity) -> Unit,
    onSeeAll: () -> Unit,
    onConnectCalendar: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(text = "Today", style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary, modifier = Modifier.weight(1f))
                SecondaryButton(text = "See all", onClick = onSeeAll)
            }
            val granted = permission == CalendarPermissionUiState.GRANTED
            val next = if (granted && events != null) upcomingEvents(events, nowMillis) else emptyList()
            val line = if (tasks != null) taskLine(tasks) else TaskLine.NONE
            if (!granted) {
                EmptyState(Icons.Outlined.CalendarToday, stringResource(R.string.home_calendar_pitch), action = stringResource(R.string.home_connect_calendar), onAction = onConnectCalendar)
            }
            next.forEachIndexed { index, event ->
                if (index > 0) RowLine()
                EventRow(event.title, eventTimes(event, formatTime))
            }
            if (next.isNotEmpty() && line != TaskLine.NONE || !granted && line != TaskLine.NONE) RowLine()
            when (line) {
                TaskLine.TOP -> tasks?.firstOrNull { !it.done }?.let { top -> TopTaskRow(top, onToggle = { onToggleTask(top) }, onOpen = onSeeAll) }
                TaskLine.ALL_DONE -> EmptyState(Icons.Outlined.CheckCircle, stringResource(R.string.home_all_done_today))
                TaskLine.NONE -> Unit
            }
            if (nothingPlanned(granted, events, tasks, nowMillis)) EmptyState(Icons.Outlined.CalendarToday, stringResource(R.string.home_nothing_planned))
        }
    }
}

@Composable
private fun RowLine() {
    Box(Modifier.fillMaxWidth().height(AuraDockUi.HairlineWidth).background(AuraDockUiDims.RowLine))
}

@Composable
private fun EventRow(title: String, time: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = AuraDockSpacing.smd),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.md)
    ) {
        Box(Modifier.width(AuraDockUiDims.EventBarWidth).height(AuraDockUiDims.EventBarHeight).clip(CircleShape).background(AuraDockUi.Accent))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = AuraDockUiType.Body, color = AuraDockUi.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(text = time, style = AuraDockUiType.Caption, color = AuraDockUi.TextTertiary)
        }
    }
}

@Composable
private fun TopTaskRow(task: TaskEntity, onToggle: () -> Unit, onOpen: () -> Unit) {
    val markDone = stringResource(R.string.home_mark_done)
    Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(AuraDockSizes.touchTarget)
                .clickable(role = Role.Checkbox, onClick = onToggle)
                .semantics { contentDescription = markDone },
            contentAlignment = Alignment.CenterStart
        ) { Box(Modifier.size(AuraDockUiDims.TaskCircle).border(AuraDockUiDims.TaskCircleLine, AuraDockUi.TextSecondary, CircleShape)) }
        Text(
            text = task.title,
            style = AuraDockUiType.Body,
            color = AuraDockUi.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(vertical = AuraDockSpacing.smd)
        )
    }
}
