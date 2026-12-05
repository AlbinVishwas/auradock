package com.auradock.dock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockDigital
import com.auradock.ui.theme.AuraDockDockLayout
import com.auradock.ui.theme.AuraDockTypography
import com.auradock.ui.theme.dockCaps
import com.auradock.weather.temperatureLabel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What Digital's right column says, top to bottom: the weekday ("THU") and day ("8"), the temperature (null: none), the next alarm (null: none set). */
data class DigitalColumn(val weekday: String, val day: String, val temperature: String?, val alarm: String?)

/** Digital's right column for [timeMillis]: the alarm line only when an alarm is set, the temperature only when there is weather. */
fun digitalColumn(
    timeMillis: Long,
    temperatureC: Double?,
    alarmMillis: Long?,
    use24Hour: Boolean,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault()
): DigitalColumn {
    val t = Instant.ofEpochMilli(timeMillis).atZone(zone)
    return DigitalColumn(
        weekday = dockCaps(DateTimeFormatter.ofPattern("EEE", locale).format(t)).trimEnd('.'),
        day = t.dayOfMonth.toString(),
        temperature = temperatureC?.let { temperatureLabel(it, locale) },
        alarm = alarmMillis?.let { alarmTimeLabel(it, use24Hour, zone) }
    )
}

/**
 * The stretched-digit face, as StandBy's: the time in tall, narrow digits (Oswald Regular) in a light [accent] on the left, filling about 75% of the
 * height; the minutes roll as Bold's do. On the right a column lines up with the digits' top and bottom: the weekday and day ("THU 17") over the
 * temperature at the top, and, at the bottom, a small alarm clock icon over the next alarm time (hidden when none is set). The column is white.
 *
 * Digital draws it at full brightness; Minimal draws it [dimmed] for OLED night use (grey digits, quiet column).
 */
@Composable
fun DigitalClock(timeMillis: Long, use24Hour: Boolean, accent: Color, column: DigitalColumn, modifier: Modifier = Modifier, dimmed: Boolean = false) {
    val text = remember(timeMillis, use24Hour) { boldTimeString(timeMillis, use24Hour) }
    val measurer = rememberTextMeasurer()
    val digitColor = if (dimmed) accent.copy(alpha = AuraDockColors.DimStretchAlpha) else accent
    val columnColor = if (dimmed) AuraDockColors.DimStretchColumn else AuraDockColors.DockText
    BoxWithConstraints(modifier = modifier.fillMaxSize().padding(horizontal = AuraDockDockLayout.screenPadding, vertical = AuraDockDockLayout.safeVertical)) {
    // The column's top and bottom line up with the digits': they are centred and take this share of the height.
    val edge = maxHeight * ((1f - AuraDockDigital.DigitsHeightShare) / 2f)
    // The digits take only the width they need and the column sits right beside them; the pair is centred, as in StandBy.
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        BoxWithConstraints(modifier = Modifier.weight(1f, fill = false).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
            val fixed = Density(LocalDensity.current.density, fontScale = 1f)
            val style = AuraDockTypography.DigitalDigits
            // Sized for the widest time of this length (every digit a 0), so the digits do not change size from minute to minute.
            val widest = text.map { if (it == ':') ':' else '0' }.joinToString("")
            val refPx = with(fixed) { style.fontSize.toPx() }
            val widthAtRef = remember(widest, fixed) { measurer.measure(widest, style, softWrap = false, density = fixed).size.width.toFloat() }
            val byHeight = constraints.maxHeight * AuraDockDigital.DigitsHeightShare / AuraDockDigital.CapEm
            // The right column is measured first, so this box is what is left of the width: the digits never run under the column.
            val byWidth = if (widthAtRef > 0f) constraints.maxWidth * refPx / widthAtRef else byHeight
            val em = minOf(byHeight, byWidth)
            val capPx = em * AuraDockDigital.CapEm
            RollingText(
                text = text,
                style = style.copy(fontSize = with(fixed) { em.toSp() }, color = digitColor),
                softWrap = false,
                maxLines = 1,
                // Cut to the height of the digits themselves, so the roll travels the digit's height and stays inside its own line.
                modifier = Modifier.layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity, maxWidth = Constraints.Infinity))
                    val height = capPx.toInt()
                    layout(minOf(placeable.width, constraints.maxWidth), height) { placeable.place(0, -(placeable[FirstBaseline] - height)) }
                }
            )
        }
        Column(
            modifier = Modifier.fillMaxHeight().padding(start = AuraDockDigital.ColumnGap, top = edge, bottom = edge),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(AuraDockDigital.LineGap)) {
                Text(text = "${column.weekday} ${column.day}", color = columnColor, style = AuraDockTypography.DigitalDate, maxLines = 1)
                column.temperature?.let { Text(text = it, color = columnColor, style = AuraDockTypography.DigitalTemperature, maxLines = 1) }
            }
            column.alarm?.let { alarm ->
                Column(verticalArrangement = Arrangement.spacedBy(AuraDockDigital.AlarmIconGap)) {
                    Icon(Icons.Rounded.Alarm, contentDescription = "Next alarm", tint = columnColor, modifier = Modifier.size(AuraDockDigital.AlarmIcon))
                    Text(text = alarm, color = columnColor, style = AuraDockTypography.DigitalAlarm, maxLines = 1)
                }
            }
        }
    }
    }
}
