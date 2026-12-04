package com.auradock.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class AuraDockSplitTonesTest {
    @Test fun `day split tones use the warm near-white dock text`() {
        val day = AuraDockSplitTones.Day
        assertEquals(Color(0xFFF2F1EA), day.primary)
        assertEquals(Color(0xFFE4E3DC), day.secondary)
        assertEquals(Color(0xFFD2D1CA), day.tertiary)
        assertEquals(AuraDockColors.Inactive, day.ring)
        assertEquals(1f, day.accentAlpha, 0f)
        assertEquals(false, day.night)
    }

    @Test fun `night split tones step the dock text down`() {
        val night = AuraDockSplitTones.Night
        assertEquals(Color(0xFFC4C3BC), night.primary)
        assertEquals(Color(0xFFAEADA6), night.secondary)
        assertEquals(Color(0xFF9A9993), night.tertiary)
        assertEquals(AuraDockColors.Field, night.ring)
        assertEquals(0.7f, night.accentAlpha, 0f)
        assertEquals(true, night.night)
    }

    @Test fun `the dock text aliases point at the day tones`() {
        assertEquals(Color(0xFFF2F1EA), AuraDockColors.DockText)
        assertEquals(Color(0xFFE4E3DC), AuraDockColors.DockSecondary)
        assertEquals(Color(0xFFD2D1CA), AuraDockColors.DockLabel)
        assertEquals(Color(0xFFD2D1CA), AuraDockColors.StripText)
        assertEquals(Color(0xFFE4E3DC), AuraDockColors.DockLine)
    }

    @Test fun `bold palettes and coral are unchanged`() {
        assertEquals(Color(0xFFFF5A4E), AuraDockColors.Coral)
        assertEquals(Color(0xFFFF8F86), AuraDockColors.CoralLight)
        assertEquals(listOf(Color(0xFFFF5A4E), Color(0xFFFF8F86)), BoldPalette.Coral.tones)
        assertEquals(listOf(Color(0xFFEDEDED), Color(0xFFBDBDBD)), BoldPalette.Mono.tones)
        assertEquals(11, BoldPalette.entries.size) // StandBy Build 1: eleven accents, the seven before unchanged
    }
}
