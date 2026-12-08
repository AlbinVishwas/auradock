package com.auradock.dock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DockModeStateTest {
    @Test
    fun `hidden by default`() = assertFalse(DockModeState().visible)

    @Test
    fun `Dock now shows the dock`() = assertTrue(DockModeState().enterManual().visible)

    @Test
    fun `touch closes the dock`() = assertFalse(DockModeState().enterManual().dismiss().visible)

    @Test
    fun `dismiss with nothing showing changes nothing`() = assertEquals(DockModeState(), DockModeState().dismiss())
}
