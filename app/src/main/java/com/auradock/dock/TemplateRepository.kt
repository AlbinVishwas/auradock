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
 * "dock_template" = the enum name (for example "FOCUS"). On creation we read it back into [selected]; every
 * [select] updates [selected] (so every screen reacts at once) and writes it to the file. As a singleton, the
 * app and the screensaver share the same instance and always agree.
 */
@Singleton
class TemplateRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * Where the dock was left, one memory per charger type (Build 7): wired and wireless chargers each remember their own page and face.
     * A charger type with nothing saved yet starts from the single place 0.3.6 and older kept (`dock_page`, `dock_face`, `dock_template`),
     * so nobody's dock moves on the update. That seed is only written into the per-charger keys on the first change, which writes both.
     */
    private val memory: MutableMap<ChargerType, DockNavState> =
        ChargerType.entries.associateWithTo(mutableMapOf()) { loadNav(it) }
    private var charger = ChargerType.default

    private val _nav = MutableStateFlow(memory.getValue(charger))

    /** Where the dock is (0.3.6): the page (Widgets or Clocks) and the clock face, remembered for the charger in use. The dock opens here. */
    val nav: StateFlow<DockNavState> = _nav.asStateFlow()

    private val _selected = MutableStateFlow(_nav.value.selected)

    /** The template in use: Split on the Widgets page, otherwise the clock face. What the gallery, brightness and analytics read. */
    val selected: StateFlow<DockTemplate> = _selected.asStateFlow()

    init {
        // 0.4.5 made blue Bold's default. A phone that was already set up and never picked a colour was seeing Coral: it keeps it.
        if (!prefs.getBoolean(KEY_BOLD_DEFAULT_KEPT, false)) {
            val edit = prefs.edit()
            edit.putBoolean(KEY_BOLD_DEFAULT_KEPT, true)
            if (prefs.getBoolean("onboarding_done", false) && !prefs.contains(accentKey(DockTemplate.BOLD)) && !prefs.contains(KEY_BOLD_PALETTE)) {
                edit.putString(accentKey(DockTemplate.BOLD), BoldPalette.Coral.name)
            }
            edit.apply()
        }
    }

    private val _accents = MutableStateFlow(loadAccents())

    /**
     * Each face's accent (StandBy Build 2), saved on the phone as `accent_<TEMPLATE>` = the colour's name. Bold's was saved as `bold_palette`
     * before; that is read as Bold's accent until Bold's own key is written, and is still written beside it so a downgrade keeps the colour.
     */
    val accents: StateFlow<FaceAccents> = _accents.asStateFlow()

    /** A colour dot (edit mode, or the gallery) picked [accent] for [template]. Split takes no accent: ignored. */
    fun selectAccent(template: DockTemplate, accent: BoldPalette) {
        if (!FaceAccents.takesAccent(template)) return
        _accents.value = _accents.value.with(template, accent)
        val edit = prefs.edit().putString(accentKey(template), accent.name)
        if (template == DockTemplate.BOLD) edit.putString(KEY_BOLD_PALETTE, accent.name)
        edit.apply()
    }

    private fun loadAccents(): FaceAccents =
        DockTemplate.entries.filter(FaceAccents::takesAccent).fold(FaceAccents()) { acc, template ->
            val stored = prefs.getString(accentKey(template), null)
                ?: if (template == DockTemplate.BOLD) prefs.getString(KEY_BOLD_PALETTE, null) else null
            if (stored == null) acc else acc.with(template, BoldPalette.parse(stored))
        }

    private val _worldCities = MutableStateFlow(parseWorldCities(prefs.getString(KEY_WORLD_CITIES, null)))

    /** The extra cities of the World dock (names from [WorldCities], at most two). */
    val worldCities: StateFlow<List<WorldCity>> = _worldCities.asStateFlow()

    fun setWorldCities(cities: List<WorldCity>) {
        val kept = cities.distinctBy { it.name }.take(AuraDockWorld.MaxExtraCities)
        _worldCities.value = kept
        prefs.edit().putString(KEY_WORLD_CITIES, kept.joinToString("|") { it.name }).apply()
    }

    /** The charger the dock is remembered for now. */
    val chargerType: ChargerType get() = charger

    /**
     * The dock opened on [type] of charger (see [currentChargerType]): switch to the page and face that charger last had. Not charging counts as
     * wired ([ChargerType.default]). Changes made after this are saved for [type] only.
     */
    fun setChargerType(type: ChargerType) {
        if (type == charger) return
        charger = type
        publish(memory.getValue(type))
    }

    /** The gallery's "Use this dock": Split opens the Widgets page; any other template becomes the face on the Clocks page. */
    fun select(template: DockTemplate) = setNav(navForTemplate(_nav.value, template))

    /** A page swipe on the dock. */
    fun setPage(page: DockPage) = setNav(_nav.value.copy(page = page))

    /** A face swipe on the dock's Clocks page. */
    fun setFace(face: DockTemplate) {
        if (face != DockTemplate.SPLIT) setNav(DockNavState(DockPage.CLOCKS, face))
    }

    private fun publish(state: DockNavState) {
        _nav.value = state
        _selected.value = state.selected
    }

    private fun setNav(state: DockNavState) {
        memory[charger] = state
        publish(state)
        val edit = prefs.edit()
        ChargerType.entries.forEach { type ->
            val saved = memory.getValue(type)
            edit.putString(pageKey(type), saved.page.name).putString(faceKey(type), saved.face.name)
        }
        edit
            .putString(KEY_PAGE, state.page.name) // the single keys still follow the latest change, so a downgrade opens on the same dock
            .putString(KEY_FACE, state.face.name)
            .putString(KEY_TEMPLATE, state.selected.name)
            .apply()
    }

    private fun loadNav(type: ChargerType): DockNavState {
        val faces = clockFaces()
        val page = prefs.getString(pageKey(type), null)
        if (DockPage.parse(page) != null) return navFromStored(page, prefs.getString(faceKey(type), null), null, faces)
        return navFromStored(prefs.getString(KEY_PAGE, null), prefs.getString(KEY_FACE, null), prefs.getString(KEY_TEMPLATE, null), faces)
    }

    private companion object {
        const val PREFS_NAME = "auradock_prefs"
        const val KEY_TEMPLATE = "dock_template"
        const val KEY_PAGE = "dock_page"
        const val KEY_FACE = "dock_face"
        fun pageKey(type: ChargerType) = "${KEY_PAGE}_${type.code}"
        fun faceKey(type: ChargerType) = "${KEY_FACE}_${type.code}"
        const val KEY_BOLD_PALETTE = "bold_palette"
        const val KEY_BOLD_DEFAULT_KEPT = "bold_default_kept"
        fun accentKey(template: DockTemplate) = "accent_${template.name}"
        const val KEY_WORLD_CITIES = "world_cities"

        fun parseWorldCities(stored: String?): List<WorldCity> =
            stored.orEmpty().split("|").mapNotNull { WorldCities.byName(it) }.take(AuraDockWorld.MaxExtraCities)
    }
}
