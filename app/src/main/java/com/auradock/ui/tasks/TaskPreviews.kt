package com.auradock.ui.tasks

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.auradock.ui.preview.PreviewComponent
import com.auradock.ui.preview.PreviewData
import com.auradock.ui.preview.PreviewPortrait
import com.auradock.ui.theme.AuraDockTheme

private fun plan(tasks: List<com.auradock.tasks.TaskEntity>?) = @Composable {
    AuraDockTheme {
        Column {
            PlanCard(title = "Today's plan", tasks = tasks, intention = null)
            TaskTimeline(tasks = tasks, timeMillis = PreviewData.now, formatTime = { "9:41 AM" }, onEdit = {}, onToggle = {}, onDelete = {})
        }
    }
}

/** An overdue task, a timed one, an open one and a finished one. */
@PreviewComponent
@Composable
private fun PlanFull() = plan(PreviewData.tasks)()

@PreviewComponent
@Composable
private fun PlanEmpty() = plan(emptyList())()

/** Still loading: no body, so it never claims "No tasks yet" too early. */
@PreviewComponent
@Composable
private fun PlanLoading() = plan(null)()

/** The add sheet. (Shown as a bottom sheet: open the preview in interactive mode.) */
@PreviewPortrait
@Composable
private fun TaskSheetNew() = AuraDockTheme {
    TaskSheet(task = null, nowMillis = PreviewData.now, exactAlarmsAllowed = true, onAllowExactAlarms = {}, onSave = { _, _, _ -> }, onDismiss = {})
}

@PreviewPortrait
@Composable
private fun TaskSheetEditWithTimeNoExactAlarms() = AuraDockTheme {
    TaskSheet(
        task = PreviewData.tasks[1], nowMillis = PreviewData.now, exactAlarmsAllowed = false,
        onAllowExactAlarms = {}, onSave = { _, _, _ -> }, onDismiss = {}
    )
}
