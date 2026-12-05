package com.auradock.dock.split

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** The Split dock's two stacks, saved on the phone and shared by the app and the screensaver (one instance). */
@Singleton
class SplitRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val events: com.auradock.analytics.EventLog,
    private val appWidgets: AppWidgetController
) {
    private val prefs = context.getSharedPreferences("auradock_split", Context.MODE_PRIVATE)
    private val _stacks = MutableStateFlow(decodeStacks(prefs.getString(KEY, null)))
    val stacks: StateFlow<SplitStacks> = _stacks.asStateFlow()

    /** Saves one stack's widgets as they are; the app widget id and Smart Rotate stay as saved. */
    fun setStack(side: SplitSide, stack: List<WidgetKind>) {
        val now = _stacks.value
        save(side, StackEdit(stack, now.appIdOf(side), now.smartOf(side)))
    }

    /**
     * "Done" in Split's edit panel: the stack's widgets, its app widget and Smart Rotate. A widget lives on one side only (what this stack now
     * holds is taken out of the other one, which keeps at least its first widget), except app widgets. An app widget id that no stack uses any
     * more is given back to the widget host.
     */
    fun save(side: SplitSide, edit: StackEdit) {
        val before = _stacks.value
        val next = applyEdit(before, side, edit)
        noteEdit(side, before.of(side), next.of(side))
        _stacks.value = next
        prefs.edit().putString(KEY, encodeStacks(next)).apply()
        releasedAppIds(before, next).forEach(appWidgets::release)
    }

    private val _smartPause = MutableStateFlow<Map<SplitSide, Long>>(emptyMap())

    /**
     * When a manual swipe last paused Smart Rotate on each stack (the dock's clock, in memory only: a restart starts rotating again). Kept here
     * so a swipe to another page and back does not forget it.
     */
    val smartPause: StateFlow<Map<SplitSide, Long>> = _smartPause.asStateFlow()

    fun pauseSmartRotate(side: SplitSide, atMillis: Long) { _smartPause.value = _smartPause.value + (side to atMillis) }

    /** Frees host ids no stack uses (an add that was never saved). Not while a stack is being edited: its unsaved id is in use. */
    fun pruneAppWidgets() = appWidgets.prune(_stacks.value.appIds)

    /** One event per widget added or removed, or one for a reorder. The widget's kind is a fixed code; nothing else is recorded. */
    private fun noteEdit(side: SplitSide, before: List<WidgetKind>, after: List<WidgetKind>) {
        val where = side.name.lowercase()
        (after - before.toSet()).forEach { events.log(com.auradock.analytics.AnalyticsEvents.WIDGET_ADDED, "${it.name}:$where") }
        (before - after.toSet()).forEach { events.log(com.auradock.analytics.AnalyticsEvents.WIDGET_REMOVED, "${it.name}:$where") }
        if (before.toSet() == after.toSet() && before != after) events.log(com.auradock.analytics.AnalyticsEvents.WIDGET_REORDERED, where)
    }

    private companion object { const val KEY = "stacks" }
}
