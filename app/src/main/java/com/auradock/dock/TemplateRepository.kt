package com.auradock.dock

import android.content.Context
import com.auradock.dock.nav.DockNavState
import com.auradock.dock.nav.DockPage
import com.auradock.dock.nav.clockFaces
import com.auradock.dock.nav.navForTemplate
import com.auradock.dock.nav.navFromStored
import com.auradock.dock.world.WorldCities
import com.auradock.dock.world.WorldCity
import com.auradock.ui.theme.AuraDockWorld
import com.auradock.ui.theme.BoldPalette
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The user's chosen dock template, saved to the phone so it survives restarts.
 *
 * It is stored in SharedPreferences, Android's tiny key/value file for app settings: one entry,
 * "dock_template" = the enum name (for example "MINIMAL"). On creation we read it back into [selected]; every
 * [select] updates [selected] (so every screen reacts at once) and writes it to the file. As a singleton, the
 * app and the screensaver share the same instance and always agree.
 */
@Singleton
class TemplateRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _nav = MutableStateFlow(
        navFromStored(prefs.getString(KEY_PAGE, null), prefs.getString(KEY_FACE, null), prefs.getString(KEY_TEMPLATE, null), clockFaces())
    )

    /** Where the dock is (0.3.6): the page (Widgets or Clocks) and the clock face. The dock opens here. */
    val nav: StateFlow<DockNavState> = _nav.asStateFlow()

    private val _selected = MutableStateFlow(_nav.value.selected)

    /** The template in use: Split on the Widgets page, otherwise the clock face. What the gallery, brightness and analytics read. */
    val selected: StateFlow<DockTemplate> = _selected.asStateFlow()

    private val _boldPalette = MutableStateFlow(BoldPalette.parse(prefs.getString(KEY_BOLD_PALETTE, null)))

    /** The Bold clock's colourway, saved on the phone. */
    val boldPalette: StateFlow<BoldPalette> = _boldPalette.asStateFlow()

    fun selectBoldPalette(palette: BoldPalette) {
        _boldPalette.value = palette
        prefs.edit().putString(KEY_BOLD_PALETTE, palette.name).apply()
    }

    private val _worldCities = MutableStateFlow(parseWorldCities(prefs.getString(KEY_WORLD_CITIES, null)))

    /** The extra cities of the World dock (names from [WorldCities], at most two). */
    val worldCities: StateFlow<List<WorldCity>> = _worldCities.asStateFlow()

    fun setWorldCities(cities: List<WorldCity>) {
        val kept = cities.distinctBy { it.name }.take(AuraDockWorld.MaxExtraCities)
        _worldCities.value = kept
        prefs.edit().putString(KEY_WORLD_CITIES, kept.joinToString("|") { it.name }).apply()
    }

    /** The gallery's "Use this dock": Split opens the Widgets page; any other template becomes the face on the Clocks page. */
    fun select(template: DockTemplate) = setNav(navForTemplate(_nav.value, template))

    /** A page swipe on the dock. */
    fun setPage(page: DockPage) = setNav(_nav.value.copy(page = page))

    /** A face swipe on the dock's Clocks page. */
    fun setFace(face: DockTemplate) {
        if (face != DockTemplate.SPLIT) setNav(DockNavState(DockPage.CLOCKS, face))
    }

    private fun setNav(state: DockNavState) {
        _nav.value = state
        _selected.value = state.selected
        prefs.edit()
            .putString(KEY_PAGE, state.page.name)
            .putString(KEY_FACE, state.face.name)
            .putString(KEY_TEMPLATE, state.selected.name) // still written, so a downgrade to 0.3.5 opens on the same dock
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "auradock_prefs"
        const val KEY_TEMPLATE = "dock_template"
        const val KEY_PAGE = "dock_page"
        const val KEY_FACE = "dock_face"
        const val KEY_BOLD_PALETTE = "bold_palette"
        const val KEY_WORLD_CITIES = "world_cities"

        fun parseWorldCities(stored: String?): List<WorldCity> =
            stored.orEmpty().split("|").mapNotNull { WorldCities.byName(it) }.take(AuraDockWorld.MaxExtraCities)
    }
}
