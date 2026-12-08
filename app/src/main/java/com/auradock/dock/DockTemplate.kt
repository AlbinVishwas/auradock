package com.auradock.dock

import androidx.annotation.StringRes
import com.auradock.R

/** The dock looks V1 offers. No customization: the user just picks one. */
enum class DockTemplate(val label: String, @StringRes val description: Int, val shows: String, val bestFor: String) {
    BOLD("Bold", R.string.tmpl_desc_bold, "Time, one message line", "Reading across the room"),
    DIGITAL("Digital", R.string.tmpl_desc_digital, "Time, date, temperature, next alarm", "The bedside"),
    ANALOG("Analog", R.string.tmpl_desc_analog, "Time on a dial", "A calm desk"),
    SOLAR("Solar", R.string.tmpl_desc_solar, "Time, sun or moon", "Feeling the time of day"),
    CLASSIC("Classic", R.string.tmpl_desc_classic, "Date, city, temperature", "A glance at the day"),
    FOCUS("Focus", R.string.tmpl_desc_focus, "Time, next event, top task", "Working at a desk"),
    WORLD("World", R.string.tmpl_desc_world, "Time, map, up to two more cities", "Keeping in touch across time zones"),
    SPLIT("Split", R.string.tmpl_desc_split, "Dial, month, weather, tasks and more", "Making the dock your own");

    /** Shows weather, or the sun and the city where you are. */
    val usesLocation: Boolean get() = this != BOLD && this != ANALOG

    companion object {
        val default = BOLD

        /** Templates the gallery offers, Bold first, then the StandBy faces (Build 2), then the older ones; Split last. */
        private val all = listOf(BOLD, DIGITAL, ANALOG, SOLAR, CLASSIC, FOCUS, WORLD, SPLIT)

        /** The templates on offer. World can be switched off remotely (feature flag `world_template`; on whenever the flag cannot be read). */
        val available: List<DockTemplate>
            get() = if (com.auradock.analytics.FeatureFlags.isOn(com.auradock.analytics.FeatureFlags.WORLD_TEMPLATE)) all else all - WORLD
    }
}

/**
 * Turns a stored name back into a template. Anything missing, unknown, or not offered yet falls back to the
 * default, so an old or corrupted value can never crash the dock or select a template that is not built.
 */
fun parseDockTemplate(stored: String?): DockTemplate =
    DockTemplate.available.firstOrNull { it.name == stored } ?: DockTemplate.default
