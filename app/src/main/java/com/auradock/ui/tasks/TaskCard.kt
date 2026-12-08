package com.auradock.ui.tasks

import androidx.compose.ui.res.stringResource
import com.auradock.R
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import com.auradock.intention.IntentionLine
import com.auradock.tasks.TaskEntity
import com.auradock.tasks.displayOrder
import com.auradock.tasks.isOverdue
import com.auradock.ui.components.GlassCard
import com.auradock.ui.components.StrikeText
import com.auradock.ui.components.animateRowPlacement
import com.auradock.ui.components.glass
import com.auradock.ui.components.rememberTick
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockRadii
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.theme.AuraDockUiType
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// The pieces of the Tasks tab: the day strip, the plan card, the timeline and the + button.

/** The days from two before today to [last], five at a time: today is in the middle until you scroll. */
@Composable
fun DaySelector(today: LocalDate, last: LocalDate, selected: LocalDate, onSelect: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    val first = today.minusDays(2)
    // A day just picked in the sheet can be further out than [last] until its task is loaded.
    val count = (maxOf(last, selected).toEpochDay() - first.toEpochDay()).toInt() + 1
    val index = (selected.toEpochDay() - first.toEpochDay()).toInt()
    val list = rememberLazyListState()
    // Bring a day picked in the sheet into view.
    LaunchedEffect(index, count) {
        if (list.layoutInfo.visibleItemsInfo.none { it.index == index }) list.animateScrollToItem((index - 2).coerceAtLeast(0))
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val width = (maxWidth - AuraDockSpacing.sm * 4) / 5
        LazyRow(state = list, horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm)) {
            items(count) { i ->
                val day = first.plusDays(i.toLong())
                val on = day == selected
                val shape = RoundedCornerShape(AuraDockRadii.field)
                Column(
                    modifier = Modifier
                        .width(width)
                        .then(if (on) Modifier.clip(shape).background(AuraDockUi.Accent) else Modifier.glass(shape))
                        .selectable(selected = on, role = Role.Tab, onClick = { onSelect(day) })
                        .padding(vertical = AuraDockSpacing.smd),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(day.format(DateTimeFormatter.ofPattern("EEE")), style = AuraDockUiType.Caption, color = if (on) AuraDockUi.OnAccent else AuraDockUi.TextSecondary, maxLines = 1)
                    Text(day.format(DateTimeFormatter.ofPattern("dd")), style = AuraDockUiType.CardTitle, color = if (on) AuraDockUi.OnAccent else AuraDockUi.TextPrimary, maxLines = 1)
                }
            }
        }
    }
}

/** What the plan card shows besides its title. */
enum class PlanProgress { NONE, COUNT, ALL_DONE }

/** Progress shows only with 3 or more tasks of which at least one is done; everything done reads "All done". */
fun planProgress(total: Int, done: Int): PlanProgress = when {
    total > 0 && done >= total -> PlanProgress.ALL_DONE
    total >= 3 && done >= 1 -> PlanProgress.COUNT
    else -> PlanProgress.NONE
}

/**
 * "Today's plan": the title, and once there is something to report how many are done with a bar. The morning intention counts as one.
 * [tasks] is null while the first load is still running.
 */
@Composable
fun PlanCard(title: String, tasks: List<TaskEntity>?, intention: IntentionLine?, modifier: Modifier = Modifier) {
    val total = (tasks?.size ?: 0) + if (intention != null) 1 else 0
    val done = (tasks?.count { it.done } ?: 0) + if (intention?.done == true) 1 else 0
    val progress = planProgress(total, done)
    GlassCard(modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary, modifier = Modifier.weight(1f))
                when (progress) {
                    PlanProgress.COUNT -> Text("$done of $total done", style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary)
                    PlanProgress.ALL_DONE -> Text("All done", style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary)
                    PlanProgress.NONE -> Unit
                }
            }
            if (progress != PlanProgress.NONE) {
                val share by animateFloatAsState(if (progress == PlanProgress.ALL_DONE) 1f else done.toFloat() / total, AuraDockMotion.tween(AuraDockMotion.Standard), label = "plan")
                Box(Modifier.fillMaxWidth().height(AuraDockUiDims.ProgressBar).clip(CircleShape).background(AuraDockUiDims.RowLine)) {
                    Box(Modifier.fillMaxWidth(share).fillMaxHeight().clip(CircleShape).background(AuraDockUi.Accent))
                }
            }
        }
    }
}

/**
 * A row per task, joined by a line through their circles. Tick off (tap the circle), edit (tap the title), delete (swipe left).
 * [timeMillis] is the shared minute clock, so a task turns "overdue" by itself when its time arrives. Done tasks sink to the bottom.
 */
@Composable
fun TaskTimeline(
    tasks: List<TaskEntity>?,
    timeMillis: Long,
    formatTime: (Long) -> String,
    onEdit: (TaskEntity) -> Unit,
    onToggle: (TaskEntity) -> Unit,
    onDelete: (TaskEntity) -> Unit,
    modifier: Modifier = Modifier,
    /** The morning intention: the first row, with its own circle. */
    intention: IntentionLine? = null,
    onToggleIntention: (Boolean) -> Unit = {}
) {
    val settling = rememberSettlingDone(tasks)
    val ordered = displayOrder(tasks.orEmpty(), settling)
    Column(modifier.fillMaxWidth()) {
        if (intention != null) {
            TimelineRow(
                title = intention.text,
                note = stringResource(R.string.home_top_task),
                time = null,
                done = intention.done,
                first = true,
                last = ordered.isEmpty(),
                onToggle = { onToggleIntention(!intention.done) }
            )
        }
        ordered.forEachIndexed { index, task ->
            key(task.id) {
                val overdue = isOverdue(task, timeMillis)
                val due = task.dueAt?.let(formatTime)
                SwipeToDelete(onDelete = { onDelete(task) }, modifier = Modifier.animateRowPlacement()) {
                    TimelineRow(
                        title = task.title,
                        note = if (overdue && due != null) "Overdue · $due" else null,
                        time = due.takeUnless { overdue },
                        done = task.done,
                        overdue = overdue,
                        first = index == 0 && intention == null,
                        last = index == ordered.lastIndex,
                        onToggle = { onToggle(task) },
                        onEdit = { onEdit(task) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineRow(
    title: String,
    note: String?,
    time: String?,
    done: Boolean,
    first: Boolean,
    last: Boolean,
    onToggle: () -> Unit,
    overdue: Boolean = false,
    onEdit: (() -> Unit)? = null
) {
    val tick = rememberTick()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AuraDockSizes.touchTarget)
            .drawBehind {
                val x = AuraDockUiDims.TaskCircle.toPx() / 2
                val top = AuraDockSpacing.smd.toPx()
                val bottom = top + AuraDockUiDims.TaskCircle.toPx()
                val width = AuraDockUiDims.TimelineLine.toPx()
                if (!first) drawLine(AuraDockUi.Hairline, Offset(x, 0f), Offset(x, top), width)
                if (!last) drawLine(AuraDockUi.Hairline, Offset(x, bottom), Offset(x, size.height), width)
            }
    ) {
        Box(
            Modifier
                .width(AuraDockSizes.taskCircleTap)
                .heightIn(min = AuraDockSizes.touchTarget)
                .toggleable(value = done, role = Role.Checkbox, onValueChange = { if (!done) tick(); onToggle() })
                .padding(top = AuraDockSpacing.smd)
        ) { CheckCircle(done = done, highlight = overdue) }
        Column(
            modifier = Modifier
                .weight(1f)
                .then(if (onEdit != null) Modifier.clickable(onClick = onEdit) else Modifier)
                .padding(vertical = AuraDockSpacing.smd)
        ) {
            StrikeText(text = title, struck = done, style = AuraDockUiType.Body, color = AuraDockUi.TextPrimary, struckColor = AuraDockUi.TextTertiary)
            if (note != null) Text(note, style = AuraDockUiType.Caption, color = if (overdue) AuraDockUi.TextPrimary else AuraDockUi.TextSecondary)
        }
        if (time != null) {
            Text(time, style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary, maxLines = 1, modifier = Modifier.padding(start = AuraDockSpacing.sm, top = AuraDockSpacing.smd))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDelete(onDelete: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        }
    )
    SwipeToDismissBox(
        modifier = modifier,
        state = state,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            // Only drawn while the row is being swiped, so it never peeks out from behind a resting row.
            if (state.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                Box(
                    modifier = Modifier.fillMaxSize().background(AuraDockUi.SurfaceRaised).padding(end = AuraDockUiDims.CardPadding),
                    contentAlignment = Alignment.CenterEnd
                ) { Text(text = "Delete", color = AuraDockUi.Error, style = AuraDockUiType.Button) }
            }
        }
    ) {
        // Opaque only while swiped (it has to cover "Delete"); at rest the background shows through.
        val swiped = state.dismissDirection == SwipeToDismissBoxValue.EndToStart
        Box(Modifier.fillMaxWidth().background(if (swiped) AuraDockUi.SurfaceBase else Color.Transparent)) { content() }
    }
}

/** A round tick box. Done: accent with a dark tick; overdue: a light accent ring. */
@Composable
private fun CheckCircle(done: Boolean, highlight: Boolean) {
    val fill by animateColorAsState(if (done) AuraDockUi.Accent else AuraDockUi.SurfaceBase, AuraDockMotion.tween(AuraDockMotion.Check), label = "checkFill")
    val tick by animateFloatAsState(if (done) 1f else 0f, AuraDockMotion.tween(AuraDockMotion.Check), label = "checkTick")
    val ring = when {
        done -> AuraDockUi.Accent
        highlight -> AuraDockUi.AccentLight
        else -> AuraDockUi.TextTertiary
    }
    Box(
        modifier = Modifier.size(AuraDockUiDims.TaskCircle).clip(CircleShape).background(fill).border(AuraDockUiDims.TaskCircleLine, ring, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (tick > 0f) Icon(Icons.Rounded.Check, contentDescription = null, tint = AuraDockUi.OnAccent.copy(alpha = tick), modifier = Modifier.size(AuraDockSizes.allowedCheckIcon))
    }
}

/** The floating +. */
@Composable
fun AddButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(AuraDockUiDims.AddButton).clip(CircleShape).background(AuraDockUi.Accent).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.home_add_task), tint = AuraDockUi.OnAccent, modifier = Modifier.size(AuraDockUiDims.Icon)) }
}
