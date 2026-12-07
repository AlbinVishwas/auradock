package com.auradock.dock.split

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import com.auradock.ui.components.EmptyState
import com.auradock.ui.components.ListRow
import com.auradock.ui.theme.AuraDockAppWidget
import com.auradock.ui.theme.AuraDockSplit
import com.auradock.ui.theme.AuraDockUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** How many app widget rows tall the Apps list is before it scrolls. */
private const val APP_ROWS_SHOWN = 3

/** Shown in the Apps section where adding is not possible (the screensaver). */
const val APPS_SCREENSAVER_NOTE = "Open AuraDock to add app widgets"

/** Shown when no other app offers a widget. */
const val APPS_NONE_NOTE = "No app widgets on this phone"

/**
 * The Add widget sheet's "Apps" section: the widgets other apps offer, a row each with the widget's name and a preview. In the screensaver
 * (no Activity to run the bind and settings steps) it is a quiet note instead.
 */
@Composable
fun AppsSection(env: WidgetEnv, onPick: (AppWidgetChoice) -> Unit) {
    val actions = env.actions.split.appWidgets
    val controller = actions.controller
    if (!actions.canAdd || controller == null) {
        EmptyState(Icons.Rounded.Widgets, APPS_SCREENSAVER_NOTE)
        return
    }
    val choices by produceState<List<AppWidgetChoice>?>(null, controller) { value = withContext(Dispatchers.IO) { controller.choices() } }
    val list = choices
    when {
        list == null -> Unit
        list.isEmpty() -> EmptyState(Icons.Rounded.Widgets, APPS_NONE_NOTE)
        // Only the rows in view are composed: loading every widget's preview at once overflows the system's transaction buffer and crashes.
        else -> LazyColumn(Modifier.heightIn(max = AuraDockSplit.SheetTileHeight * APP_ROWS_SHOWN)) {
            itemsIndexed(list, key = { _, choice -> choice.provider.flattenToShortString() }) { i, choice -> AppWidgetRow(choice, env, i > 0, onPick) }
        }
    }
}

@Composable
private fun AppWidgetRow(choice: AppWidgetChoice, env: WidgetEnv, divider: Boolean, onPick: (AppWidgetChoice) -> Unit) {
    val controller = env.actions.split.appWidgets.controller
    val density = LocalDensity.current
    val w = with(density) { AuraDockSplit.SheetTileWidth.roundToPx() }
    val h = with(density) { AuraDockSplit.SheetTileHeight.roundToPx() }
    val preview: ImageBitmap? by produceState<ImageBitmap?>(null, choice) {
        value = withContext(Dispatchers.IO) { controller?.preview(choice.provider, w, h)?.asImageBitmap() }
    }
    ListRow(
        label = choice.label,
        divider = divider,
        onClick = { onPick(choice) },
        trailing = {
            Box(Modifier.size(AuraDockSplit.SheetTileWidth, AuraDockSplit.SheetTileHeight), contentAlignment = Alignment.Center) {
                val image = preview
                if (image != null) Image(image, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.size(AuraDockSplit.SheetTileWidth, AuraDockSplit.SheetTileHeight))
                else Icon(Icons.Rounded.Widgets, contentDescription = null, tint = AuraDockUi.TextTertiary, modifier = Modifier.size(AuraDockAppWidget.TileGlyph))
            }
        }
    )
}
