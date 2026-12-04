package com.auradock.robolectric

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.auradock.dock.DockContent
import com.auradock.dock.DockTemplate
import com.auradock.dock.DockUiState
import com.auradock.dock.alarmTimeLabel
import com.auradock.dock.digitalColumn
import com.auradock.ui.theme.AuraDockTheme
import com.auradock.weather.Weather
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

/** StandBy Build 2: the new faces draw on the dock, and the alarm lines show only when they should. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w915dp-h412dp-land-xhdpi")
class ClockFacesRenderTest {
    @get:Rule val rule = createComposeRule()

    private val zone = ZoneId.systemDefault()
    private val now = ZonedDateTime.of(2026, 1, 8, 22, 15, 0, 0, zone).toInstant().toEpochMilli()
    private val hour = 3_600_000L

    private fun show(template: DockTemplate, state: DockUiState) {
        rule.setContent { AuraDockTheme { DockContent(template, state) } }
        rule.waitForIdle()
    }

    @Test fun `Digital shows the weekday and day, and the next alarm when one is set`() {
        val alarm = now + 9 * hour
        show(DockTemplate.DIGITAL, DockUiState(now, nextAlarmMillis = alarm))
        val column = digitalColumn(now, null, alarm, use24Hour = false)
        rule.onNodeWithText("${column.weekday} ${column.day}").assertExists()
        rule.onNodeWithContentDescription("Next alarm").assertExists()
        rule.onNodeWithText(alarmTimeLabel(alarm, use24Hour = false)).assertExists()
    }

    @Test fun `Digital hides the alarm line when no alarm is set`() {
        show(DockTemplate.DIGITAL, DockUiState(now))
        val column = digitalColumn(now, null, null, use24Hour = false)
        rule.onNodeWithText("${column.weekday} ${column.day}").assertExists()
        rule.onNodeWithContentDescription("Next alarm").assertDoesNotExist()
    }

    @Test fun `Digital shows the temperature when there is weather`() {
        val weather = Weather(temperatureC = 18.0, weatherCode = 0, city = null, fetchedAt = now)
        show(DockTemplate.DIGITAL, DockUiState(now, weather = weather))
        rule.onNodeWithText(com.auradock.weather.temperatureLabel(18.0)).assertExists()
    }

    @Test fun `Bold floats the alarm within 12 hours`() {
        show(DockTemplate.BOLD, DockUiState(now, nextAlarmMillis = now + 8 * hour))
        rule.onNodeWithContentDescription("Next alarm").assertExists()
    }

    @Test fun `Bold shows no alarm more than 12 hours away`() {
        show(DockTemplate.BOLD, DockUiState(now, nextAlarmMillis = now + 13 * hour))
        rule.onNodeWithContentDescription("Next alarm").assertDoesNotExist()
    }

    @Test fun `Analog and Solar draw`() {
        show(DockTemplate.ANALOG, DockUiState(now))
        rule.onNodeWithContentDescription("Analog clock").assertExists()
    }

    @Test fun `Solar shows the moon at night`() {
        // 22:15 in January: the sun is down wherever the dock's time zone puts home.
        show(DockTemplate.SOLAR, DockUiState(now))
        rule.onNodeWithContentDescription("Moon").assertExists()
    }
}
