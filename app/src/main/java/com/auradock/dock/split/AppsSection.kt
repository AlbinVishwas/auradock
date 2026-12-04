package com.auradock.dock.split

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.auradock.ui.theme.AuraDockAppWidget
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockSplit
import com.auradock.ui.theme.AuraDockTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Shown in the Apps section where adding is not possible (the screensaver). */
const val APPS_SCREENSAVER_NOTE = "Open AuraDock to add app widgets"

/** Shown when no other app offers a widget. */
const val APPS_NONE_NOTE = "No app widgets on this phone"

/**
 * The Add widget sheet's "Apps" section: the widgets other apps offer, as tiles with a preview and the widget's name, side by side and
 * scrolling. In the screensaver (no Activity to run the bind and settings steps) it is a quiet note instead.
 */
@Composable
fun AppsSection(env: WidgetEnv, onPick: (AppWidgetChoice) -> Unit) {
    val actions = env.actions.split.appWidgets
    val controller = actions.controller
    if (!actions.canAdd || controller == null) {
        Text(APPS_SCREENSAVER_NOTE, style = AuraDockAppWidget.NoteStyle, color = env.tones.tertiary, modifier = Modifier.width(AuraDockSplit.SheetTileWidth * 3))
        return
    }
    val choices by produceState<List<AppWidgetChoice>?>(null, controller) { value = withContext(Dispatchers.IO) { controller.choices() } }
    val list = choices
    when {
        list == null -> Unit
        list.isEmpty() -> Text(APPS_NONE_NOTE, style = AuraDockAppWidget.NoteStyle, color = env.tones.tertiary)
        else -> LazyRow(horizontalArrangement = Arrangement.spacedBy(AuraDockAppWidget.TileGap)) {
            items(list, key = { it.provider.flattenToShortString() }) { choice -> AppTile(choice, env, onPick) }
        }
    }
}

@Composable
private fun AppTile(choice: AppWidgetChoice, env: WidgetEnv, onPick: (AppWidgetChoice) -> Unit) {
    val controller = env.actions.split.appWidgets.controller
    val density = LocalDensity.current
    val w = with(density) { AuraDockSplit.SheetTileWidth.roundToPx() }
    val h = with(density) { AuraDockSplit.SheetTileHeight.roundToPx() }
    val preview: ImageBitmap? by produceState<ImageBitmap?>(null, choice) {
        value = withContext(Dispatchers.IO) { controller?.preview(choice.provider, w, h)?.asImageBitmap() }
    }
    Column(
        Modifier.width(AuraDockSplit.SheetTileWidth).clickable(role = Role.Button) { onPick(choice) },
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier.size(AuraDockSplit.SheetTileWidth, AuraDockSplit.SheetTileHeight).clip(RoundedCornerShape(12.dp)).background(AuraDockColors.Background)
                .border(1.dp, AuraDockColors.QuietPill, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            val image = preview
            if (image != null) Image(image, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.size(AuraDockSplit.SheetTileWidth, AuraDockSplit.SheetTileHeight))
            else Icon(Icons.Rounded.Widgets, contentDescription = null, tint = env.tones.tertiary, modifier = Modifier.size(AuraDockAppWidget.TileGlyph))
        }
        Text(choice.label, style = AuraDockTypography.SplitSheetTile, color = AuraDockColors.DockSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
