package com.auradock.ui.tasks

import android.text.format.DateFormat
import com.auradock.ui.onboarding.PermissionRows
import com.auradock.ui.onboarding.SetupPermission
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.auradock.intention.IntentionLine
import com.auradock.tasks.TaskEntity
import com.auradock.tasks.taskDay
import com.auradock.tasks.tasksOn
import com.auradock.ui.preview.PreviewData
import com.auradock.ui.preview.PreviewPortrait
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockTheme
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.theme.AuraDockUiType
import com.auradock.ui.theme.fromScreenBottom
import com.auradock.ui.theme.fromScreenTop
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date

data class TasksUiState(
    val timeMillis: Long,
    /** Null until the first load finishes. */
    val tasks: List<TaskEntity>? = emptyList(),
    val intention: IntentionLine? = null,
    val exactAlarmsAllowed: Boolean = true,
    /** Asked about and still not allowed. */
    val refused: Set<SetupPermission> = emptySet(),
    /** Every day's tasks, for the days other than today. */
    val allTasks: List<TaskEntity> = emptyList()
)

data class TasksActions(
    val onAllowExactAlarms: () -> Unit = {},
    val onSave: (id: Long?, title: String, dueAt: Long?, showFrom: Long) -> Unit = { _, _, _, _ -> },
    val onToggle: (TaskEntity) -> Unit = {},
    val onDelete: (TaskEntity) -> Unit = {},
    val onToggleIntention: (done: Boolean) -> Unit = {},
    val onTurnOn: (SetupPermission) -> Unit = {}
)

/**
 * The Tasks tab: "Today", a strip of days, the plan card and the task timeline, with a + above the nav and the add/edit sheet.
 * Today's list is [TasksUiState.tasks]; another day lists its own tasks ([tasksOn]). Finished tasks are removed the next day.
 */
@Composable
fun TasksScreen(state: TasksUiState, actions: TasksActions, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val timeFormat = remember(context) { DateFormat.getTimeFormat(context) }
    // -1 means "new task"; null means the sheet is closed.
    var sheetTaskId by rememberSaveable { mutableStateOf<Long?>(null) }
    // Days from today.
    var dayOffset by rememberSaveable { mutableIntStateOf(0) }
    val today = remember(state.timeMillis) { Instant.ofEpochMilli(state.timeMillis).atZone(ZoneId.systemDefault()).toLocalDate() }
    val day = today.plusDays(dayOffset.toLong())
    val shown = if (dayOffset == 0) state.tasks else tasksOn(state.allTasks, day, state.timeMillis)
    // The strip reaches two weeks ahead, or as far as the last dated task.
    val lastDay = remember(state.allTasks, today) { maxOf(today.plusDays(STRIP_AHEAD), state.allTasks.maxOfOrNull { taskDay(it) } ?: today) }
    val intention = state.intention.takeIf { dayOffset == 0 }
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = AuraDockUiDims.Margin,
                    end = AuraDockUiDims.Margin,
                    top = fromScreenTop(AuraDockSpacing.huge),
                    // Room to scroll the last row clear of the + button.
                    bottom = fromScreenBottom(AuraDockUiDims.SectionGap) + AuraDockUiDims.AddButton
                ),
            verticalArrangement = Arrangement.spacedBy(AuraDockUiDims.SectionGap)
        ) {
            Column {
                Text(text = "Today", style = AuraDockUiType.Title, color = AuraDockUi.TextPrimary)
                Text(text = today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")), style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary)
            }
            PermissionRows(listOf(SetupPermission.POST_NOTIFICATIONS, SetupPermission.EXACT_ALARMS).filter { it in state.refused }, actions.onTurnOn)
            DaySelector(today = today, last = lastDay, selected = day, onSelect = { dayOffset = (it.toEpochDay() - today.toEpochDay()).toInt() })
            PlanCard(title = if (dayOffset == 0) "Today's plan" else day.format(DateTimeFormatter.ofPattern("EEEE")) + "'s plan", tasks = shown, intention = intention)
            // Its own state per day, so switching days never animates one list into another.
            key(dayOffset) {
                TaskTimeline(
                    tasks = shown,
                    intention = intention,
                    onToggleIntention = actions.onToggleIntention,
                    timeMillis = state.timeMillis,
                    formatTime = { timeFormat.format(Date(it)) },
                    onEdit = { sheetTaskId = it.id },
                    onToggle = actions.onToggle,
                    onDelete = actions.onDelete
                )
            }
        }
        AddButton(
            onClick = { sheetTaskId = NEW_TASK },
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = AuraDockUiDims.Margin, bottom = fromScreenBottom(AuraDockSpacing.md))
        )
        sheetTaskId?.let { id ->
            val editing = state.tasks?.firstOrNull { it.id == id } ?: state.allTasks.firstOrNull { it.id == id }
            TaskSheet(
                task = editing,
                nowMillis = state.timeMillis,
                // A new task starts on the day being looked at; a past day means today.
                startDay = maxOf(day, today),
                exactAlarmsAllowed = state.exactAlarmsAllowed,
                onAllowExactAlarms = actions.onAllowExactAlarms,
                onSave = { title, dueAt, showFrom ->
                    actions.onSave(editing?.id, title, dueAt, showFrom)
                    // Show the list the task went to.
                    dayOffset = (Instant.ofEpochMilli(showFrom).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay() - today.toEpochDay()).toInt().coerceAtLeast(0)
                    sheetTaskId = null
                },
                onDismiss = { sheetTaskId = null },
                onDelete = editing?.let { task -> { actions.onDelete(task); sheetTaskId = null } }
            )
        }
    }
}

private const val NEW_TASK = -1L
private const val STRIP_AHEAD = 14L

@PreviewPortrait
@Composable
private fun TasksFull() = AuraDockTheme { TasksScreen(TasksUiState(PreviewData.now, PreviewData.tasks), TasksActions()) }

@PreviewPortrait
@Composable
private fun TasksEmpty() = AuraDockTheme { TasksScreen(TasksUiState(PreviewData.now, emptyList()), TasksActions()) }

@PreviewPortrait
@Composable
private fun TasksNoExactAlarms() = AuraDockTheme { TasksScreen(TasksUiState(PreviewData.now, PreviewData.tasks, exactAlarmsAllowed = false), TasksActions()) }
