package com.auradock.dock.split

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import androidx.core.graphics.drawable.toBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** One widget another app offers, as the Add widget sheet lists it. Only what the sheet draws; nothing here is ever logged or sent. */
data class AppWidgetChoice(val provider: ComponentName, val label: String)

/**
 * Other apps' widgets on the dock (Build 5): lists the installed widget providers and holds the dock's [AppWidgetHost]. Allocating, binding,
 * drawing and freeing an id all go through here. The bind permission prompt and a widget's own settings screen need an Activity, so they run in
 * [AppWidgetFlow] (the app dock); the screensaver only shows a placeholder and never adds.
 */
@Singleton
class AppWidgetController @Inject constructor(@ApplicationContext private val context: Context) {
    private val manager: AppWidgetManager = AppWidgetManager.getInstance(context)
    private val host = AppWidgetHost(context, HOST_ID)
    private var listening = 0

    /** The widgets the phone offers (not AuraDock's own), by name. */
    fun choices(): List<AppWidgetChoice> {
        val pm = context.packageManager
        return runCatching { manager.installedProviders }.getOrDefault(emptyList())
            .filter { it.provider.packageName != context.packageName }
            .map { AppWidgetChoice(it.provider, runCatching { it.loadLabel(pm) }.getOrNull().orEmpty().ifBlank { it.provider.shortClassName }) }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

    /** What a provider looks like for its tile: its preview image, else its icon (null when neither can be loaded). */
    fun preview(provider: ComponentName, widthPx: Int, heightPx: Int): Bitmap? {
        val info = manager.installedProviders.firstOrNull { it.provider == provider } ?: return null
        val drawable = runCatching { info.loadPreviewImage(context, 0) ?: info.loadIcon(context, 0) }.getOrNull() ?: return null
        return runCatching { drawable.toBitmap(widthPx, heightPx) }.getOrNull()
    }

    /** The provider info of a bound id, or null when the widget is gone (its app was removed, or the id was never bound). */
    fun info(id: Int): AppWidgetProviderInfo? = runCatching { manager.getAppWidgetInfo(id) }.getOrNull()

    /** The widget's name, for the edit list. */
    fun label(id: Int): String? = info(id)?.let { runCatching { it.loadLabel(context.packageManager) }.getOrNull() }

    /** A fresh id from the host, or null if the system refuses. */
    fun allocateId(): Int? = runCatching { host.allocateAppWidgetId() }.getOrNull()

    /** Binds [id] to [provider] if the system allows it without asking; false means the bind permission prompt is needed. */
    fun bind(id: Int, provider: ComponentName): Boolean = runCatching { manager.bindAppWidgetIdIfAllowed(id, provider) }.getOrDefault(false)

    /** True when the widget has a settings screen to show before it is first drawn. */
    fun needsConfigure(id: Int): Boolean = info(id)?.configure != null

    /** Opens the widget's own settings screen; the result comes to the Activity's onActivityResult under [requestCode]. */
    fun startConfigure(activity: android.app.Activity, id: Int, requestCode: Int) {
        runCatching { host.startAppWidgetConfigureActivityForResult(activity, id, 0, requestCode, null) }
    }

    /** The widget's view, to draw in the dock's card; null if it cannot be made. */
    fun createView(viewContext: Context, id: Int): AppWidgetHostView? {
        val info = info(id) ?: return null
        return runCatching { host.createView(viewContext, id, info) }.getOrNull()
    }

    /** Gives the id back to the system. Safe to call twice. */
    fun release(id: Int) { runCatching { host.deleteAppWidgetId(id) } }

    /** Frees every id this host holds that no stack uses (an add that was never saved, or one cut off by the app closing). */
    fun prune(inUse: Set<Int>) {
        runCatching { host.appWidgetIds }.getOrDefault(IntArray(0)).filter { it !in inUse }.forEach(::release)
    }

    /** The dock is showing app widgets: the host asks the providers for updates until the matching [stopListening]. Counted, so two docks do not stop each other. */
    fun startListening() {
        if (listening++ == 0) runCatching { host.startListening() }
    }

    fun stopListening() {
        if (listening > 0 && --listening == 0) runCatching { host.stopListening() }
    }

    companion object {
        /** The host id the dock's widgets are held under (any fixed number; the launcher's own widgets use theirs). */
        const val HOST_ID = 0x0AD0C
    }
}

/** Adds an app widget from the Add widget sheet: allocates, binds (the system may ask) and configures (the widget may ask); [onResult] gets the id, or null if it did not complete. */
fun interface AppWidgetAdder {
    fun add(provider: ComponentName, onResult: (Int?) -> Unit)
}
