package com.auradock.dock.split

import android.appwidget.AppWidgetHostView
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.viewinterop.AndroidView
import com.auradock.ui.theme.AuraDockAppWidget
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockRadii

/** What the card says where the widget cannot run: the screensaver (the app dock works fully). */
const val APP_WIDGET_SCREENSAVER_NOTE = "Open AuraDock to see this widget"

/** What the card says when the widget's app was removed. */
const val APP_WIDGET_GONE_NOTE = "This widget is no longer available"

/**
 * Another app's widget in the dock's card: black, 28 dp corners. In the app dock it is the widget's own view from the dock's AppWidgetHost.
 * In the screensaver (no Activity, so the host's views are not run there) and in thumbnails ([id] null) it is a quiet placeholder.
 */
@Composable
fun AppWidgetCard(id: Int?, env: WidgetEnv, modifier: Modifier = Modifier) {
    val actions = env.actions.split.appWidgets
    val controller = actions.controller
    Box(modifier.fillMaxSize().clip(RoundedCornerShape(AuraDockRadii.dockCard)).background(AuraDockColors.Background)) {
        val present = remember(id, controller) { id != null && controller?.info(id) != null }
        when {
            id == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Widgets, contentDescription = null, tint = env.tones.tertiary, modifier = Modifier.size(AuraDockAppWidget.PlaceholderIcon))
            }
            !actions.live || controller == null -> Placeholder(APP_WIDGET_SCREENSAVER_NOTE, env)
            !present -> Placeholder(APP_WIDGET_GONE_NOTE, env)
            else -> {
                val w = AuraDockAppWidget.CardWidth.value.toInt()
                val h = AuraDockAppWidget.CardHeight.value.toInt()
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx -> controller.createView(ctx, id) ?: View(ctx) },
                    update = { view -> (view as? AppWidgetHostView)?.updateAppWidgetSize(null, w, h, w, h) }
                )
            }
        }
    }
}

@Composable
private fun Placeholder(text: String, env: WidgetEnv) {
    Column(
        Modifier.fillMaxSize().padding(AuraDockAppWidget.PlaceholderInset),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Rounded.Widgets, contentDescription = null, tint = env.tones.tertiary, modifier = Modifier.size(AuraDockAppWidget.PlaceholderIcon))
        Text(text, style = AuraDockAppWidget.PlaceholderStyle, color = env.tones.tertiary, textAlign = TextAlign.Center, modifier = Modifier.padding(top = AuraDockAppWidget.PlaceholderInset / 2))
    }
}
