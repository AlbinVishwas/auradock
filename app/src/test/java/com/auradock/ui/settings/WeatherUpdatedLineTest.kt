package com.auradock.ui.settings

import com.auradock.weather.REFRESH_AFTER_MS
import com.auradock.weather.Weather
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherUpdatedLineTest {
    private val weather = Weather(temperatureC = 20.0, weatherCode = 0, city = null, fetchedAt = 1_000L)

    @Test fun `a current reading has no Updated line`() {
        assertNull(weatherUpdatedLine(weather, 1_000L + REFRESH_AFTER_MS - 1) { "14:05" })
    }

    @Test fun `a reading that should have been replaced says when it is from`() {
        assertEquals("Updated 14:05", weatherUpdatedLine(weather, 1_000L + REFRESH_AFTER_MS) { "14:05" })
    }
}
