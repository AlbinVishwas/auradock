package com.auradock.ui.tasks

import androidx.compose.ui.res.stringResource
import com.auradock.R
import com.auradock.ui.theme.AuraDockUi
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import com.auradock.tasks.MAX_TITLE_LENGTH
import com.auradock.tasks.TaskEntity
import com.auradock.tasks.cleanTitle
import com.auradock.tasks.dayStart
import com.auradock.tasks.dueTimeOn
import com.auradock.tasks.taskDay
import com.auradock.ui.components.Chip
import com.auradock.ui.components.GlassSheet
import com.auradock.ui.components.GlassTextField
import com.auradock.ui.components.ListRow
import com.auradock.ui.components.SecondaryButton
import com.auradock.ui.components.PrimaryButton
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.theme.AuraDockUiType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * The sheet to add a task, or edit [task] when it is not null: a title, a day (today, tomorrow or a picked date; a new task starts on [startDay]) and,
 * optionally, a time on it. [onSave] gets the cleaned title, the due time as epoch millis (or null for "no time") and the start of the day. [onDelete] is shown
 * as "Delete" under Save when editing.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskSheet(
    task: TaskEntity?,
    nowMillis: Long,
    exactAlarmsAllowed: Boolean,
    onAllowExactAlarms: () -> Unit,
    onSave: (title: String, dueAt: Long?, showFrom: Long) -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    startDay: LocalDate? = null
) {
    val context = LocalContext.current
    val zone = remember { ZoneId.systemDefault() }
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    var title by rememberSaveable { mutableStateOf(task?.title.orEmpty()) }
    var hasTime by rememberSaveable { mutableStateOf(task?.dueAt != null) }
    val startAt = remember { Instant.ofEpochMilli(task?.dueAt ?: nowMillis).atZone(zone) }
    var hour by rememberSaveable { mutableIntStateOf(startAt.hour) }
    var minute by rememberSaveable { mutableIntStateOf(startAt.minute) }
    val today = remember(nowMillis) { Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate() }
    var epochDay by rememberSaveable { mutableLongStateOf((task?.let { taskDay(it, zone) } ?: startDay ?: today).toEpochDay()) }
    val day = LocalDate.ofEpochDay(epochDay)
    var picking by rememberSaveable { mutableStateOf(false) }
    val keyboard = LocalFocusManager.current
    val focus = remember { FocusRequester() }
    // A new task opens the keyboard on its title; editing one does not (the time wheel needs the room). The field can be gone again (for example the screen turned) before this runs, and requesting focus then throws.
    LaunchedEffect(Unit) { if (task == null) runCatching { focus.requestFocus() } }

    val canSave = cleanTitle(title) != null
    fun save() {
        val clean = cleanTitle(title) ?: return
        onSave(clean, if (hasTime) dueTimeOn(day, hour, minute, zone) else null, dayStart(day, zone))
    }

    GlassSheet(onDismiss = onDismiss) {
        Text(text = if (task == null) "New task" else "Edit task", style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary)
        GlassTextField(
            value = title,
            onValueChange = { if (it.length <= MAX_TITLE_LENGTH) title = it },
            hint = "Title",
            modifier = Modifier.focusRequester(focus),
            onDone = { if (canSave) save() }
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm)) {
            val tomorrow = today.plusDays(1)
            val other = day != today && day != tomorrow
            Chip("Today", selected = day == today, onClick = { epochDay = today.toEpochDay() })
            Chip("Tomorrow", selected = day == tomorrow, onClick = { epochDay = tomorrow.toEpochDay() })
            Chip(if (other) day.format(DateTimeFormatter.ofPattern("EEE d MMM")) else "Pick a date", selected = other, onClick = { keyboard.clearFocus(); picking = true })
        }
        if (picking) TaskDatePicker(day = day, today = today, onPick = { epochDay = it.toEpochDay(); picking = false }, onDismiss = { picking = false })

        if (!hasTime) {
            // The keyboard goes, so the wheel has room.
            ListRow(label = "Time", icon = Icons.Outlined.Schedule, value = stringResource(R.string.home_time_none), onClick = { keyboard.clearFocus(); hasTime = true })
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "Time", style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary)
                    SecondaryButton(text = "Remove time", onClick = { hasTime = false })
                }
                TimeWheel(hour = hour, minute = minute, is24Hour = is24Hour, onChange = { h, m -> hour = h; minute = m })
                if (!exactAlarmsAllowed) {
                    // Without the exact-alarm permission Android may deliver the reminder a few minutes late.
                    Text(
                        text = stringResource(R.string.home_reminders_late),
                        style = AuraDockUiType.Body,
                        color = AuraDockUi.TextSecondary
                    )
                    SecondaryButton(text = stringResource(R.string.home_turn_on), onClick = onAllowExactAlarms)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs)) {
            PrimaryButton(text = "Save", onClick = { if (canSave) save() }, enabled = canSave)
            if (task != null && onDelete != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = AuraDockSizes.touchTarget)
                        .clickable(role = Role.Button, onClick = onDelete),
                    horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = AuraDockUi.Error, modifier = Modifier.size(AuraDockUiDims.Icon))
                    Text(text = "Delete", style = AuraDockUiType.Button, color = AuraDockUi.Error)
                }
            }
        }
    }
}

/** The calendar for "Pick a date": today or later. Material's picker counts days at midnight UTC. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskDatePicker(day: LocalDate, today: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = maxOf(day, today).toEpochDay() * MILLIS_PER_DAY,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= today.toEpochDay() * MILLIS_PER_DAY
            override fun isSelectableYear(year: Int) = year >= today.year
        }
    )
    val colors = DatePickerDefaults.colors(
        containerColor = AuraDockUi.SurfaceRaised,
        titleContentColor = AuraDockUi.TextSecondary,
        headlineContentColor = AuraDockUi.TextPrimary,
        weekdayContentColor = AuraDockUi.TextTertiary,
        subheadContentColor = AuraDockUi.TextSecondary,
        navigationContentColor = AuraDockUi.TextPrimary,
        yearContentColor = AuraDockUi.TextPrimary,
        currentYearContentColor = AuraDockUi.AccentLight,
        selectedYearContainerColor = AuraDockUi.Accent,
        selectedYearContentColor = AuraDockUi.OnAccent,
        dayContentColor = AuraDockUi.TextPrimary,
        selectedDayContainerColor = AuraDockUi.Accent,
        selectedDayContentColor = AuraDockUi.OnAccent,
        todayContentColor = AuraDockUi.AccentLight,
        todayDateBorderColor = AuraDockUi.AccentLight,
        dividerColor = AuraDockUi.Hairline
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = { SecondaryButton(text = "OK", onClick = { state.selectedDateMillis?.let { onPick(LocalDate.ofEpochDay(it / MILLIS_PER_DAY)) } ?: onDismiss() }) },
        dismissButton = { SecondaryButton(text = "Cancel", onClick = onDismiss) },
        colors = colors
    ) { DatePicker(state = state, colors = colors, showModeToggle = false) }
}

private const val MILLIS_PER_DAY = 86_400_000L
