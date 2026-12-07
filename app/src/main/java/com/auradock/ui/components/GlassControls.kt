package com.auradock.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.theme.AuraDockUiType

/** Anything that must not sit under the floating nav (a sheet, the app picker) calls [HideNav] while it shows. */
object NavCover {
    var count by mutableIntStateOf(0)
}

@Composable
fun HideNav() {
    DisposableEffect(Unit) {
        NavCover.count++
        onDispose { NavCover.count-- }
    }
}

enum class NavTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Outlined.Home),
    TEMPLATES("Templates", Icons.Outlined.Layers),
    FOCUS("Focus", Icons.Outlined.Adjust),
    TASKS("Tasks", Icons.Outlined.CheckBox),
    SETTINGS("Settings", Icons.Outlined.Settings)
}

/** The floating bottom nav. Put it at the bottom centre of the screen; it keeps clear of the gesture bar itself. */
@Composable
fun GlassNav(selected: NavTab, onSelect: (NavTab) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            // Content scrolling past fades out behind the nav, so nothing reads beside or under it.
            .background(Brush.verticalGradient(0f to AuraDockUi.SurfaceBase.copy(alpha = 0f), AuraDockUiDims.NavFadeSolidAt to AuraDockUi.SurfaceBase))
            .navigationBarsPadding()
            .padding(start = AuraDockUiDims.Margin, end = AuraDockUiDims.Margin, bottom = AuraDockUiDims.NavBottom)
            .fillMaxWidth()
            .heightIn(min = AuraDockUiDims.NavHeight)
            .glass(overContent = true)
            .padding(horizontal = AuraDockSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavTab.entries.forEach { tab ->
            val on = tab == selected
            val tint = if (on) AuraDockUi.AccentLight else AuraDockUi.TextSecondary
            Column(
                modifier = Modifier.weight(1f).selectable(selected = on, role = Role.Tab, onClick = { onSelect(tab) }).padding(vertical = AuraDockSpacing.xs),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier.clip(CircleShape).background(if (on) AuraDockUiDims.RowLine else AuraDockUiDims.RowLine.copy(alpha = 0f))
                        .padding(horizontal = AuraDockSpacing.smd, vertical = AuraDockSpacing.xxs)
                ) { Icon(tab.icon, contentDescription = null, tint = tint, modifier = Modifier.size(AuraDockUiDims.Icon)) }
                Text(tab.label, style = AuraDockUiType.NavLabel, color = tint, maxLines = 1, softWrap = false)
            }
        }
    }
}

/** A selectable pill: "25 min", "All". Selected: accent fill with dark text. */
@Composable
fun Chip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.heightIn(min = AuraDockSizes.touchTarget).selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.heightIn(min = AuraDockUiDims.ChipHeight)
                .then(if (selected) Modifier.clip(CircleShape).background(AuraDockUi.Accent) else Modifier.glass(CircleShape))
                .padding(horizontal = AuraDockUiDims.CardPadding),
            contentAlignment = Alignment.Center
        ) { Text(label, style = AuraDockUiType.Button, color = if (selected) AuraDockUi.OnAccent else AuraDockUi.TextPrimary, maxLines = 1) }
    }
}

/**
 * One row of a settings card: an icon, a label, and on the right a value, a toggle or a chevron. [divider] draws the hairline above it
 * (every row but the first). Pass [checked] for a toggle row; otherwise [onClick] shows a chevron.
 */
@Composable
fun ListRow(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    value: String? = null,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    divider: Boolean = false,
    detail: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    /** In place of [icon]: an app's own icon, a person's initial. */
    leading: (@Composable () -> Unit)? = null
) {
    Column(modifier.fillMaxWidth()) {
        if (divider) Box(Modifier.fillMaxWidth().height(AuraDockUi.HairlineWidth).background(AuraDockUiDims.RowLine))
        val tap = onClick ?: checked?.let { c -> onCheckedChange?.let { change -> { change(!c) } } }
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = AuraDockUiDims.RowHeight)
                .then(if (tap != null) Modifier.clickable(onClick = tap) else Modifier)
                .padding(vertical = AuraDockSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd)
        ) {
            if (leading != null) leading() else if (icon != null) Icon(icon, contentDescription = null, tint = AuraDockUi.TextSecondary, modifier = Modifier.size(AuraDockUiDims.Icon))
            Column(Modifier.weight(1f)) {
                Text(label, style = AuraDockUiType.Body, color = AuraDockUi.TextPrimary)
                if (detail != null) Text(detail, style = AuraDockUiType.Caption, color = AuraDockUi.TextTertiary)
            }
            if (value != null) Text(value, style = AuraDockUiType.Body, color = AuraDockUi.TextTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            when {
                trailing != null -> trailing()
                checked != null -> AuraSwitch(checked, { onCheckedChange?.invoke(it) })
                onClick != null -> Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = AuraDockUi.TextTertiary, modifier = Modifier.size(AuraDockUiDims.Icon))
            }
        }
    }
}

/** A centred line for an empty or failed state, inside its card: a small line icon, quiet text and, at most, one action. */
@Composable
fun EmptyState(icon: ImageVector, text: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Column(modifier.fillMaxWidth().padding(vertical = AuraDockSpacing.md), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs)) {
        Icon(icon, contentDescription = null, tint = AuraDockUi.TextTertiary, modifier = Modifier.size(AuraDockUiDims.Icon))
        Text(text, style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (action != null) SecondaryButton(action, onAction)
    }
}
