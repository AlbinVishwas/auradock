package com.auradock.dock

import com.auradock.ui.theme.BoldPalette

/**
 * Each clock face's own accent (StandBy Build 2): one of the eleven [BoldPalette] colours, picked with edit mode's dots. A face with
 * nothing picked uses [defaultFor] (Coral for most, which is what every face drew before; blue for Digital and Minimal).
 * Split has no accent: it keeps its own tones.
 */
data class FaceAccents(private val byFace: Map<DockTemplate, BoldPalette> = emptyMap()) {
    /** The accent [template] draws with: the one picked, or the face's own default ([defaultFor]). */
    fun of(template: DockTemplate): BoldPalette = byFace[template] ?: defaultFor(template)

    /** The accent the user picked for [template], or null when they never picked one (faces with no coral today stay as they are). */
    fun picked(template: DockTemplate): BoldPalette? = byFace[template]

    fun with(template: DockTemplate, accent: BoldPalette): FaceAccents = FaceAccents(byFace + (template to accent))

    companion object {
        /** What a face draws before anything is picked: Coral, except the two stretched-digit faces, which are blue as in StandBy. */
        fun defaultFor(template: DockTemplate): BoldPalette =
            if (template == DockTemplate.DIGITAL || template == DockTemplate.MINIMAL) BoldPalette.Blue else BoldPalette.default

        /** Whether [template] takes an accent (every clock face; not Split). */
        fun takesAccent(template: DockTemplate): Boolean = template != DockTemplate.SPLIT

        /** Every face set to [accent] (previews). */
        fun all(accent: BoldPalette): FaceAccents = FaceAccents(DockTemplate.entries.filter(::takesAccent).associateWith { accent })
    }
}
