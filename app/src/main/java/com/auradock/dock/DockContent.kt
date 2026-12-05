package com.auradock.dock

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import com.auradock.dock.lines.DockLineActions
import com.auradock.dock.lines.DockLineStack
import com.auradock.dock.lines.IntentionPrompt
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import com.auradock.ui.theme.AuraDockTypography
import com.auradock.ui.theme.dockCaps
import com.auradock.dock.split.MediaControls
import com.auradock.dock.split.SplitDock
import com.auradock.dock.split.SplitSide
import com.auradock.dock.split.WidgetKind
import com.auradock.dock.world.WorldClock
import com.auradock.ui.theme.AuraDockBold
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockDockLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeOut
import com.auradock.ui.components.BlurIn
import com.auradock.ui.theme.AuraDockMotion
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import android.text.format.DateFormat
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import com.auradock.data.nextEvent
import com.auradock.data.upcomingEvents
import com.auradock.tasks.TaskEntity
import com.auradock.tasks.dockTaskOrder
import com.auradock.tasks.priorityOrder
import com.auradock.ui.components.DockTaskCheck
import com.auradock.ui.components.StrikeText
import com.auradock.ui.components.rememberTick
import com.auradock.ui.tasks.rememberSettlingDone
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.Role
import com.auradock.tasks.isOverdue
import java.util.Date
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.weather.WeatherIcon
import com.auradock.ui.widgets.ClockWidget
import com.auradock.weather.Weather
import com.auradock.weather.conditionLine
import com.auradock.weather.temperatureLabel

/**
 * What the dock looks like for [template]. This is the one place that draws the dock: the screensaver, the
 * in-app dock, the dashboard thumbnail and the gallery all call it, so they cannot look different.
 *
 * It is "stateless": it is handed the time and draws. The live version that watches the clock and the saved
 * template is [DockScreen].
 */
@Composable
fun DockContent(
    template: DockTemplate,
    state: DockUiState,
    modifier: Modifier = Modifier,
    actions: DockActions = DockActions(),
    /** Task ids to draw as just ticked (struck, still in place). Only for previews: the live dock works this out itself, from ticks it sees. */
    settlingOverride: Set<Long>? = null
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AuraDockColors.Background)
            .then(if (template == DockTemplate.SPLIT) Modifier else Modifier.dockTouch(actions.touch)),
        contentAlignment = Alignment.Center
    ) {
        val splitEditing = template == DockTemplate.SPLIT && state.split.editing != null
        // Ticking a task: the row stays, struck, for a moment before it leaves (purely visual state). Null toggle: nothing is tappable.
        // Two sources: ticks made on this dock are recorded at the tap (so the row never vanishes for a frame while the list catches up),
        // and ticks made anywhere else (the dashboard) are seen when the list changes.
        val dockTicks = rememberDockTicks()
        val seenSettling = rememberSettlingDone(state.tasks)
        val settling = settlingOverride ?: (dockTicks.ids + seenSettling)
        val tick = rememberTick()
        val onToggle: ((TaskEntity) -> Unit)? = actions.onTaskToggle?.let { toggle ->
            { task ->
                // A tap on a row we ticked a moment ago un-ticks it, even if the list has not yet shown it as done.
                val nowDone = task.id !in dockTicks.ids && !task.done
                if (nowDone) { tick(); dockTicks.ticked(task.id) } else dockTicks.unticked(task.id)
                toggle(task.id, nowDone)
            }
        }
        val lines = stripLines(state.notifications, state.showMessageText)
        val caption = state.session?.let { heldCaption(it.held, it.through) }
        // The strip is one row (Build 6): chips, the newest sender, the counts.
        val rows = if (lines.isNotEmpty() || caption != null) 1 else 0
        // The strip's own room under the template (Bold draws its strip inside the clock, so it needs none here).
        val stripRoom = if (rows == 0 || template == DockTemplate.BOLD || template == DockTemplate.WORLD || template == DockTemplate.SPLIT) AuraDockSizes.none else AuraDockDockLayout.stripBase + AuraDockDockLayout.stripLine * rows
        // The quiet lines (intention, ...) sit just above the strip and the session line; the template leaves room for them too.
        val lineRoom = if (state.lines.count == 0 || template == DockTemplate.SPLIT) AuraDockSizes.none else AuraDockDockLayout.lineRow * state.lines.count
        val linesBottom = if (stripRoom > AuraDockSizes.none) stripRoom else AuraDockDockLayout.stripBase
        // The face's accent. A new pick (edit mode's dots) swaps in over ColourSwap, as Bold's digits crossfade (MOTION_STUDY §6).
        val accentColor by androidx.compose.animation.animateColorAsState(
            state.accents.of(template).tone(0), AuraDockMotion.tween(AuraDockMotion.ColourSwap), label = "face_accent"
        )
        val zone = remember { java.time.ZoneId.systemDefault() }
        // Solar's sky fills the whole face (under the strip too), inside the burn-in drift like everything here.
        if (template == DockTemplate.SOLAR) SolarSky(state.timeMillis, solarPoint(state.timeMillis, state.world.home, zone))
        // Make room under the template for the strip and the lines so they never overlap (the clock moves up a little).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = stripRoom + lineRoom),
            contentAlignment = Alignment.Center
        ) {
        if (state.intentionPrompt != null) {
            IntentionPrompt(prefill = state.intentionPrompt, onSave = actions.onSaveIntention, onSkip = actions.onSkipIntention)
        } else
        when (template) {
            // A new colourway (edit mode's dots) swaps in almost at once: a two-frame crossfade (MOTION_STUDY §6).
            DockTemplate.BOLD -> androidx.compose.animation.Crossfade(
                targetState = state.boldPalette,
                animationSpec = AuraDockMotion.tween(AuraDockMotion.ColourSwap),
                label = "bold_palette"
            ) { palette ->
                val use24Hour = DateFormat.is24HourFormat(LocalContext.current)
                BoldClock(
                    timeMillis = state.timeMillis,
                    use24Hour = use24Hour,
                    palette = palette,
                    strip = lines,
                    caption = caption,
                    // Float: the next alarm under the last digit, only when it rings within 12 hours.
                    alarm = state.nextAlarmMillis?.takeIf { floatShowsAlarm(it, state.timeMillis) }?.let { alarmTimeLabel(it, use24Hour, zone) }
                )
            }
            DockTemplate.DIGITAL -> {
                val use24Hour = DateFormat.is24HourFormat(LocalContext.current)
                DigitalClock(
                    timeMillis = state.timeMillis,
                    use24Hour = use24Hour,
                    accent = state.accents.of(template).light,
                    column = digitalColumn(state.timeMillis, state.weather?.temperatureC, state.nextAlarmMillis, use24Hour, zone)
                )
            }
            DockTemplate.ANALOG -> AnalogClock(
                timeMillis = state.timeMillis,
                accent = accentColor,
                night = com.auradock.dock.world.dockIsNight(state.timeMillis, state.world.home, zone),
                zone = zone
            )
            DockTemplate.SOLAR -> SolarTime(
                timeMillis = state.timeMillis,
                use24Hour = DateFormat.is24HourFormat(LocalContext.current),
                sunUp = sunElevation(state.timeMillis, solarPoint(state.timeMillis, state.world.home, zone)) > 0.0
            )
            DockTemplate.WORLD -> WorldClock(
                timeMillis = state.timeMillis,
                use24Hour = DateFormat.is24HourFormat(LocalContext.current),
                homeName = state.weather?.city,
                state = state.world,
                strip = lines,
                caption = caption,
                accent = accentColor
            )
            DockTemplate.SPLIT -> SplitDock(
                state = state,
                use24Hour = DateFormat.is24HourFormat(LocalContext.current),
                strip = lines,
                caption = caption,
                actions = actions,
                settling = settling,
                onToggle = onToggle
            )
            // Minimal: the stretched digits of Digital, dimmed for OLED night use.
            DockTemplate.MINIMAL -> {
                val use24Hour = DateFormat.is24HourFormat(LocalContext.current)
                DigitalClock(
                    timeMillis = state.timeMillis,
                    use24Hour = use24Hour,
                    accent = state.accents.of(template).light,
                    column = digitalColumn(state.timeMillis, state.weather?.temperatureC, state.nextAlarmMillis, use24Hour, zone),
                    dimmed = true
                )
            }
            DockTemplate.FOCUS -> SafeZone { FocusLayout(state, settling, onToggle, accentColor) }
            DockTemplate.PRODUCTIVITY -> SafeZone { ProductivityLayout(state, settling, onToggle, state.accents.picked(template)?.tone(0)) }
            DockTemplate.CLASSIC -> SafeZone { ClassicLayout(state, accentColor) }
        }
        }
        // Not on Split: its widgets fill the page (the lines would sit on the calendar), and its Tasks widget already shows the day.
        if (state.intentionPrompt == null && !splitEditing && template != DockTemplate.SPLIT) {
            DockLineStack(
                lines = state.lines,
                dimmed = template == DockTemplate.MINIMAL,
                actions = actions.lines,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = linesBottom)
            )
        }
        // The bottom caption (the first-dock hint, or the Undo focus confirmation) sits where the session line is, so the line steps aside.
        val bottomCaption = when {
            state.focusOffNotice -> FOCUS_OFF_TEXT
            state.hint -> HINT_TEXT
            else -> null
        }
        if (bottomCaption == null) state.session?.let {
            SessionLine(
                elapsedMillis = state.timeMillis - it.startedAt,
                dimmed = template == DockTemplate.MINIMAL,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = AuraDockDockLayout.sessionLineBottom)
            )
        }
        val ownStrip = template == DockTemplate.BOLD || template == DockTemplate.WORLD || template == DockTemplate.SPLIT
        NotificationStrip(
            items = if (ownStrip) emptyList() else state.notifications,
            showText = state.showMessageText,
            caption = if (ownStrip) null else caption,
            dimmed = template == DockTemplate.MINIMAL,
            // A tap opens the newest one's details, only when message text is allowed; otherwise the row takes no taps.
            onTap = actions.onStripTap?.takeIf { state.showMessageText },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
        DockCaption(text = bottomCaption)
    }
}

private const val HINT_TEXT = "Press and hold for options."
private const val FOCUS_OFF_TEXT = "Focus off for this session"

/**
 * A quiet caption at the bottom centre of the safe area, no background: the one-time first-dock hint, or the confirmation after Undo
 * focus. It is drawn inside the dock's content, so it drifts with it. It blurs into focus when it appears and fades out when [text] goes
 * null (the last text stays on screen while it fades).
 */
@Composable
private fun BoxScope.DockCaption(text: String?) {
    var shown by remember { mutableStateOf(text) }
    if (text != null) shown = text
    AnimatedVisibility(
        visible = text != null,
        enter = EnterTransition.None,
        exit = fadeOut(AuraDockMotion.tween(AuraDockMotion.Slow)),
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = AuraDockDockLayout.safeVertical)
    ) {
        BlurIn {
            Text(text = shown.orEmpty(), style = AuraDockTypography.Caption, color = AuraDockColors.DockSecondary)
        }
    }
}

/**
 * What touching the live dock can do: open the dock menu with a long press ([touch]), tick a task line, answer the morning question, close
 * Split's edit mode.
 * [onTaskToggle] is called with a task's id and whether it is now done; null (thumbnails, the gallery) means the task circles are not tappable.
 */
data class DockActions(
    val touch: DockTouch? = null,
    val onStackChange: (SplitSide, List<WidgetKind>) -> Unit = { _, _ -> },
    val media: MediaControls = MediaControls(),
    val onTaskToggle: ((id: Long, done: Boolean) -> Unit)? = null,
    /** Split's edit mode closed (Done, Back): null. Opening it is the dock menu's job. */
    val onSplitEdit: (com.auradock.dock.split.SplitSide?) -> Unit = {},
    val lines: DockLineActions = DockLineActions(),
    val onSaveIntention: (String) -> Unit = {},
    val onSkipIntention: () -> Unit = {},
    /** Build 5: what Split's smart widgets need (Smart Rotate, the launch pill, other apps' widgets). */
    val split: com.auradock.dock.split.SplitActions = com.auradock.dock.split.SplitActions(),
    /** Build 6: a tap on the notification strip (used only when message text is allowed): the newest one's details. */
    val onStripTap: (() -> Unit)? = null
)

/** Keeps a template inside the safe zone: 40 dp at the sides, 24 dp at the top and bottom. */
@Composable
private fun SafeZone(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().padding(horizontal = AuraDockDockLayout.screenPadding, vertical = AuraDockDockLayout.safeVertical),
        contentAlignment = Alignment.Center
    ) { content() }
}

/**
 * Focus: giant, tall, condensed digits in coral on the left (hour over minutes); on the right the weekday and date, the
 * temperature, the next event and the top task. Pure black behind.
 */
@Composable
private fun FocusLayout(state: DockUiState, settling: Set<Long>, onToggle: ((TaskEntity) -> Unit)?, accent: Color) {
    val context = LocalContext.current
    val timeFormat = remember(context) { DateFormat.getTimeFormat(context) }
    val use24Hour = DateFormat.is24HourFormat(context)
    val next = nextEvent(state.events, state.timeMillis)
    val top = dockTaskOrder(state.tasks, state.timeMillis, settling).firstOrNull()
    val parts = remember(state.timeMillis, use24Hour) { boldTimeString(state.timeMillis, use24Hour).split(":") }
    val date = remember(state.timeMillis) { DockDate.of(state.timeMillis) }

    Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        BoxWithConstraints(modifier = Modifier.weight(AuraDockDockLayout.FocusLeftShare).fillMaxHeight(), contentAlignment = Alignment.Center) {
            val fixed = Density(LocalDensity.current.density, fontScale = 1f)
            val em = constraints.maxHeight / (2f * AuraDockDockLayout.FocusCapEm + AuraDockDockLayout.FocusGapEm)
            val style = AuraDockTypography.DockCondensed.copy(fontSize = with(fixed) { em.toSp() }, color = accent)
            Column(horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(with(fixed) { (em * AuraDockDockLayout.FocusGapEm).toDp() })) {
                parts.forEach { CondensedLine(it, style, capPx = em * AuraDockDockLayout.FocusCapEm) }
            }
        }
        Column(
            modifier = Modifier.weight(1f - AuraDockDockLayout.FocusLeftShare).padding(start = AuraDockDockLayout.columnGap),
            verticalArrangement = Arrangement.spacedBy(AuraDockDockLayout.listGap, Alignment.CenterVertically)
        ) {
            Column {
                Text(text = date.weekday, color = AuraDockColors.DockText, style = AuraDockTypography.DockHeading)
                Text(text = date.dayMonth, color = AuraDockColors.DockSecondary, style = AuraDockTypography.DockSecondary)
            }
            val weather = state.weather
            if (weather != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AuraDockDockLayout.weatherGap)) {
                    WeatherIcon(weather.condition.icon, AuraDockColors.DockSecondary, size = AuraDockDockLayout.weatherIconLarge)
                    Column {
                        Text(text = temperatureLabel(weather.temperatureC), color = AuraDockColors.DockText, style = AuraDockTypography.DockTemperature)
                        Text(text = conditionLine(weather), color = AuraDockColors.DockSecondary, style = AuraDockTypography.DockSecondary)
                    }
                }
            }
            if (next != null) FocusLine(label = "Next", text = "${timeFormat.format(Date(next.startTime))}  ${next.title}")
            if (top != null) {
                val overdue = isOverdue(top, state.timeMillis)
                val due = top.dueAt?.let { "  " + timeFormat.format(Date(it)) }.orEmpty()
                FocusTaskLine(
                    label = if (overdue) "Overdue" else "Task",
                    task = top,
                    text = top.title + due,
                    overdue = overdue,
                    onToggle = onToggle
                )
            }
        }
    }
}

/** One line of the Focus digits, cut to the height of the digit itself (the font's own line is much taller). */
@Composable
private fun CondensedLine(text: String, style: androidx.compose.ui.text.TextStyle, capPx: Float) {
    // The digits that change roll up one slot inside their own line (MOTION_STUDY §1), so they never cross the other line.
    RollingText(
        text = text,
        style = style,
        softWrap = false,
        modifier = Modifier.layout { measurable, constraints ->
            val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity))
            val height = capPx.toInt()
            layout(placeable.width, height) { placeable.place(0, -(placeable[FirstBaseline] - height)) }
        }
    )
}

/** A small grey label over one line of text. */
@Composable
private fun FocusLine(label: String, text: String, labelColor: Color = AuraDockColors.DockLabel) {
    Column {
        Text(text = dockCaps(label), color = labelColor, style = AuraDockTypography.DockLabel)
        Text(
            text = text,
            color = AuraDockColors.DockText,
            style = AuraDockTypography.DockBody,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * The Focus task: a small grey label, then the tick circle and the text (struck once ticked). As in Productivity, the whole line, at least
 * 48 dp high, takes the tap and the circle itself takes none; the line takes taps only.
 */
@Composable
private fun FocusTaskLine(label: String, task: TaskEntity, text: String, overdue: Boolean, onToggle: ((TaskEntity) -> Unit)?) {
    Column {
        Text(text = dockCaps(label), color = if (overdue) AuraDockColors.DockOverdue else AuraDockColors.DockLabel, style = AuraDockTypography.DockLabel)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .heightIn(min = AuraDockSizes.touchTarget)
                .then(
                    if (onToggle == null) Modifier
                    else Modifier.toggleable(
                        value = task.done,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Checkbox,
                        onValueChange = { onToggle(task) }
                    )
                )
        ) {
            DockTaskCheck(
                done = task.done,
                overdue = overdue,
                size = AuraDockDockLayout.taskRing,
                stroke = AuraDockDockLayout.strokeRing,
                checkSize = AuraDockDockLayout.taskRingCheck,
                overdueColor = AuraDockColors.DockOverdue,
                onClick = null,
                tapArea = AuraDockDockLayout.taskRing
            )
            Spacer(Modifier.width(AuraDockDockLayout.taskRingGap))
            StrikeText(
                text = text,
                struck = task.done,
                style = AuraDockTypography.DockBody,
                color = AuraDockColors.DockText,
                maxLines = 1,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}

/** The pieces of a date the dock writes in different places. */
private data class DockDate(val weekday: String, val month: String, val day: String, val dayMonth: String, val weekdayShort: String = weekday, val monthShort: String = month) {
    companion object {
        fun of(millis: Long): DockDate {
            val t = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
            val locale = Locale.getDefault()
            return DockDate(
                weekday = DateTimeFormatter.ofPattern("EEEE", locale).format(t),
                month = DateTimeFormatter.ofPattern("MMMM", locale).format(t),
                day = t.dayOfMonth.toString(),
                dayMonth = DateTimeFormatter.ofPattern("d MMMM", locale).format(t),
                weekdayShort = DateTimeFormatter.ofPattern("EEE", locale).format(t).trimEnd('.'),
                monthShort = DateTimeFormatter.ofPattern("MMM", locale).format(t).trimEnd('.')
            )
        }
    }
}

/**
 * Productivity: the clock and weather on the left; on the right, up to three of today's open tasks ("+N more" for the
 * rest) and up to three upcoming events. Only text and one hairline on black, so nothing stays lit as a big block on an OLED.
 */
@Composable
private fun ProductivityLayout(state: DockUiState, settling: Set<Long>, onToggle: ((TaskEntity) -> Unit)?, accent: Color?) {
    val context = LocalContext.current
    val timeFormat = remember(context) { DateFormat.getTimeFormat(context) }
    val shownTasks = dockTaskOrder(state.tasks, state.timeMillis, settling).take(PRODUCTIVITY_TASKS)
    val moreTasks = priorityOrder(state.tasks, state.timeMillis).size - shownTasks.count { !it.done }
    val events = upcomingEvents(state.events, state.timeMillis).take(PRODUCTIVITY_EVENTS)

    Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Column(
            modifier = Modifier.weight(0.42f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AuraDockDockLayout.listGap, Alignment.CenterVertically)
        ) {
            ClockWidget(timeMillis = state.timeMillis, accent = accent)
            WeatherBlock(state.weather)
        }

        // one thin line between the two halves
        Box(Modifier.padding(horizontal = AuraDockDockLayout.columnGap).width(AuraDockSizes.line).fillMaxHeight(0.7f).background(AuraDockColors.DockDivider))

        Column(
            modifier = Modifier.weight(0.58f),
            verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.xxs, Alignment.CenterVertically)
        ) {
            SectionLabel("Today")
            if (shownTasks.isEmpty()) {
                QuietLine("Nothing left to do")
            } else {
                shownTasks.forEach { task ->
                    TaskLine(
                        title = task.title,
                        due = task.dueAt?.let { timeFormat.format(Date(it)) },
                        overdue = isOverdue(task, state.timeMillis),
                        done = task.done,
                        onToggle = onToggle?.let { toggle -> { toggle(task) } }
                    )
                }
                if (moreTasks > 0) QuietLine("+$moreTasks more")
            }

            Spacer(Modifier.height(AuraDockSpacing.smd))
            SectionLabel("Up next")
            if (events.isEmpty()) {
                QuietLine("No more events today")
            } else {
                events.forEach { event ->
                    EventLine(time = timeFormat.format(Date(event.startTime)), title = event.title)
                }
            }
        }
    }
}

private const val PRODUCTIVITY_TASKS = 3
private const val PRODUCTIVITY_EVENTS = 3

@Composable
private fun SectionLabel(text: String) {
    Text(text = dockCaps(text), color = AuraDockColors.DockLabel, style = AuraDockTypography.DockLabel)
}

@Composable
private fun QuietLine(text: String) {
    Text(text = text, color = AuraDockColors.DockLabel, style = AuraDockTypography.DockSecondary, modifier = Modifier.padding(vertical = AuraDockSpacing.xxs))
}

/**
 * A task row: the tick circle, the title (struck once ticked) and its due time on the right (coral once it is overdue). The whole row, at
 * least 48 dp high, takes the tap (the circle itself takes none, so no two targets overlap); the row takes taps only.
 */
@Composable
private fun TaskLine(title: String, due: String?, overdue: Boolean, done: Boolean, onToggle: (() -> Unit)?) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AuraDockSizes.touchTarget)
            .then(
                if (onToggle == null) Modifier
                else Modifier.toggleable(
                    value = done,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Checkbox,
                    onValueChange = { onToggle() }
                )
            )
    ) {
        DockTaskCheck(
            done = done,
            overdue = overdue,
            size = AuraDockDockLayout.taskRing,
            stroke = AuraDockDockLayout.strokeRing,
            checkSize = AuraDockDockLayout.taskRingCheck,
            overdueColor = AuraDockColors.DockOverdue,
            onClick = null,
            tapArea = AuraDockDockLayout.taskRing
        )
        Spacer(Modifier.width(AuraDockDockLayout.taskRingGap))
        StrikeText(
            text = title,
            struck = done,
            style = AuraDockTypography.DockTask,
            color = AuraDockColors.DockText,
            maxLines = 1,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (due != null) {
            Spacer(Modifier.width(AuraDockDockLayout.taskRingGap))
            Text(text = due, color = if (overdue) AuraDockColors.DockOverdue else AuraDockColors.DockSecondary, style = AuraDockTypography.DockSecondary)
        }
    }
}

@Composable
private fun EventLine(time: String, title: String) {
    Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(vertical = AuraDockSizes.line)) {
        Text(text = time, color = AuraDockColors.DockSecondary, style = AuraDockTypography.DockSecondary, modifier = Modifier.width(AuraDockDockLayout.timeColumn))
        Text(text = title, color = AuraDockColors.DockText, style = AuraDockTypography.DockBody, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Icon and temperature with the condition under it, or a quiet dash. */
@Composable
private fun WeatherBlock(weather: Weather?) {
    if (weather == null) {
        Text(text = "—", color = AuraDockColors.DockLabel, style = AuraDockTypography.DockTemperature)
        return
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AuraDockDockLayout.weatherGap)) {
            WeatherIcon(weather.condition.icon, AuraDockColors.DockSecondary, size = AuraDockDockLayout.weatherIcon)
            Text(text = temperatureLabel(weather.temperatureC), color = AuraDockColors.DockText, style = AuraDockTypography.DockTemperature)
        }
        Text(text = conditionLine(weather), color = AuraDockColors.DockSecondary, style = AuraDockTypography.DockCondition)
    }
}

/**
 * Classic, as StandBy's date and weather: on the left the weekday (the face's accent) and the month (grey) on one line over a huge white day
 * number; on the right, top to bottom, the city with its location arrow, a very large temperature, and, at the bottom, the condition's icon, the
 * condition and today's high and low, all left-aligned in a column that spans the height. The big texts are cut to the height of their digits, so the
 * spacing is between the ink and does not depend on the font's own padding.
 */
@Composable
private fun ClassicLayout(state: DockUiState, accent: Color) {
    val date = remember(state.timeMillis) { DockDate.of(state.timeMillis) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val fixed = Density(LocalDensity.current.density, fontScale = 1f)
    val capEm = AuraDockDockLayout.ClassicCapEm
    // The day number is as big as fits under the weekday and month line: smaller when a notification strip takes a row of the screen.
    val full = AuraDockTypography.DockDayNumber.fontSize.value
    val fitted = ((maxHeight - AuraDockDockLayout.classicHeading).value / capEm).coerceIn(full / 2, full)
    val daySize = with(fixed) { fitted.dp.toSp() }
    val dayPx = with(fixed) { fitted.dp.toPx() }
    val headStyle = AuraDockTypography.DockWeekday
    val headPx = with(fixed) { headStyle.fontSize.value.dp.toPx() }
    // The right column is drawn at full size on a full-height screen and scaled down when a line or a strip shares it, so it never runs off the bottom.
    val fit = (maxHeight.value / AuraDockDockLayout.ClassicRefHeight).coerceIn(AuraDockDockLayout.ClassicMinScale, 1f)
    val tempStyle = AuraDockTypography.DockTemperatureLarge
    val tempSize = with(fixed) { (tempStyle.fontSize.value * fit).dp.toSp() }
    val tempPx = with(fixed) { (tempStyle.fontSize.value * fit).dp.toPx() }
    val cityStyle = AuraDockTypography.ClassicCity.copy(fontSize = with(fixed) { (AuraDockTypography.ClassicCity.fontSize.value * fit).dp.toSp() }, lineHeight = with(fixed) { (AuraDockTypography.ClassicCity.lineHeight.value * fit).dp.toSp() })
    val condStyle = AuraDockTypography.ClassicCondition.copy(fontSize = with(fixed) { (AuraDockTypography.ClassicCondition.fontSize.value * fit).dp.toSp() }, lineHeight = with(fixed) { (AuraDockTypography.ClassicCondition.lineHeight.value * fit).dp.toSp() })
    Row(modifier = Modifier.fillMaxSize().padding(start = maxWidth * AuraDockDockLayout.ClassicStartShare), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(AuraDockDockLayout.ClassicLeftWeight), verticalArrangement = Arrangement.Center) {
            Row(horizontalArrangement = Arrangement.spacedBy(AuraDockDockLayout.classicIconGap * 2)) {
                Text(text = date.weekdayShort, color = accent, style = headStyle, maxLines = 1, modifier = Modifier.cropToDigits(headPx, capEm))
                Text(text = date.monthShort, color = AuraDockColors.DockLabel, style = AuraDockTypography.DockMonth, maxLines = 1, modifier = Modifier.cropToDigits(headPx, capEm))
            }
            Spacer(Modifier.height(AuraDockDockLayout.classicHeadingGap))
            Text(
                text = date.day,
                color = AuraDockColors.DockText,
                style = AuraDockTypography.DockDayNumber.copy(fontSize = daySize),
                softWrap = false,
                modifier = Modifier.cropToDigits(dayPx, capEm)
            )
        }
        Column(modifier = Modifier.weight(1f).fillMaxHeight().padding(vertical = AuraDockDockLayout.safeVertical), horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.SpaceBetween) {
            val weather = state.weather
            if (weather == null) {
                Text(text = "—", color = AuraDockColors.DockLabel, style = tempStyle.copy(fontSize = tempSize))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(AuraDockDockLayout.classicHeadingGap)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AuraDockDockLayout.classicIconGap)) {
                        Text(text = weather.city.orEmpty(), color = AuraDockColors.DockText, style = cityStyle, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (weather.city != null) {
                            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.NearMe, contentDescription = null, tint = AuraDockColors.DockText, modifier = Modifier.size(AuraDockDockLayout.classicArrow))
                        }
                    }
                    Text(
                        text = temperatureLabel(weather.temperatureC), color = AuraDockColors.DockText, style = tempStyle.copy(fontSize = tempSize),
                        maxLines = 1, softWrap = false, modifier = Modifier.cropToDigits(tempPx, capEm)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(AuraDockDockLayout.classicIconGap)) {
                    WeatherIcon(weather.condition.icon, AuraDockColors.DockText, size = AuraDockDockLayout.classicCloud * fit)
                    Text(text = weather.condition.label, color = AuraDockColors.DockText, style = condStyle, maxLines = 1)
                    val high = weather.highC
                    val low = weather.lowC
                    if (high != null && low != null) {
                        Text(text = "H:${temperatureLabel(high)} L:${temperatureLabel(low)}", color = AuraDockColors.DockText, style = condStyle, maxLines = 1)
                    }
                }
            }
        }
    }
    }
}

/** Cuts a text's box to the height of its digits (cap height), so the layout spaces the ink and ignores the font's own padding. [emPx] is the text's size in px. */
private fun Modifier.cropToDigits(emPx: Float, capEm: Float): Modifier = this.layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity))
    val height = (emPx * capEm).toInt()
    layout(placeable.width, height) { placeable.place(0, -(placeable[androidx.compose.ui.layout.FirstBaseline] - height)) }
}
