package com.auradock.ui.screens

import com.auradock.dock.DockTemplate
import com.auradock.dock.DockUiState
import com.auradock.dock.FaceAccents
import com.auradock.ui.theme.BoldPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TemplateSnapshotTest {
    private val noon = 1_800_000_000_000L
    private fun key(state: DockUiState) = snapshotKey(DockTemplate.DIGITAL, state, use24Hour = true, fontScale = 1f)

    @Test fun `a passing minute keeps the picture`() =
        assertEquals(key(DockUiState(timeMillis = noon)), key(DockUiState(timeMillis = noon + 60_000L)))

    @Test fun `this template's accent redraws it, another's does not`() {
        val base = DockUiState(timeMillis = noon)
        val other = BoldPalette.entries.first { it != base.accents.of(DockTemplate.DIGITAL) }
        assertNotEquals(key(base), key(base.copy(accents = FaceAccents().with(DockTemplate.DIGITAL, other))))
        val bold = BoldPalette.entries.first { it != base.accents.of(DockTemplate.BOLD) }
        assertEquals(key(base), key(base.copy(accents = FaceAccents().with(DockTemplate.BOLD, bold))))
    }
}
