package com.auradock.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * The colourways of the Bold clock. Each alternates two or three tones of one hue across the digits (first digit tone 1, second
 * tone 2, ...). The night/dim state is applied to the finished clock, so it dims every colourway the same way.
 */
enum class BoldPalette(val label: String, val tones: List<Color>) {
    // The eleven accents of edit mode's colour row, in this fixed order (warm to cool, Mono last). Saved by name, so the order can change.
    Red("Red", listOf(Color(0xFFEB2D3A), Color(0xFFFF6B73))),
    Coral("Coral", listOf(Color(0xFFFF5A4E), Color(0xFFFF8F86))),
    Amber("Amber", listOf(Color(0xFFFF9F1C), Color(0xFFFFC266))),
    Yellow("Yellow", listOf(Color(0xFFFFD60A), Color(0xFFFFE566))),
    Green("Green", listOf(Color(0xFF5BD13D), Color(0xFF9BE57F))),
    Mint("Mint", listOf(Color(0xFF2FD39A), Color(0xFF7BE8C1))),
    Cyan("Cyan", listOf(Color(0xFF22C6E8), Color(0xFF7ADDF2))),
    Blue("Blue", listOf(Color(0xFF2F6BFF), Color(0xFF5C8DFF), Color(0xFF8FB0FF))),
    Violet("Violet", listOf(Color(0xFFB04BD8), Color(0xFF9A7BFF), Color(0xFFD07BC4))),
    Pink("Pink", listOf(Color(0xFFFF3D8B), Color(0xFFFF7AB0))),
    Mono("Mono", listOf(Color(0xFFEDEDED), Color(0xFFBDBDBD)));

    /** The lightest tone: the stretched-digit faces (Digital, Minimal) draw their time in it, as StandBy's blue digits are the light blue. */
    val light: Color get() = tones.last()

    /** The tone for the [index]th digit. */
    fun tone(index: Int): Color = tones[index % tones.size]

    companion object {
        val default = Coral
        fun parse(name: String?): BoldPalette = entries.firstOrNull { it.name == name } ?: default
    }
}
