package com.auradock.dock

import com.auradock.ui.theme.AuraDockTypography
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockDockLayout
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import com.auradock.data.NotificationItem
import com.auradock.dock.notify.AppChip
import com.auradock.ui.theme.AuraDockNotify
import com.auradock.ui.theme.AuraDockSizes

/**
 * One quiet line for a notification: "App · who". The message text is only added when the user turned that on,
 * because a docked phone sits where other people can read it. Bold, World and Split draw these lines in their own strips.
 */
fun stripLine(item: NotificationItem, showText: Boolean): String {
    val head = "${item.appName} · ${item.title}"
    val text = item.content.trim()
    return if (showText && text.isNotEmpty()) "$head: $text" else head
}

/** The lines the strip shows: nothing at all (so no strip) when there are no notifications. */
fun stripLines(items: List<NotificationItem>, showText: Boolean): List<String> = items.map { stripLine(it, showText) }

/**
 * "6 held · 2 through": how many notifications Do Not Disturb silenced during this session and how many reached the user (a
 * picked app, or someone Do Not Disturb lets through). Counts only, never what a notification said. Null when both are zero,
 * so a quiet session shows nothing.
 */
fun heldCaption(held: Int, through: Int): String? =
    if (held <= 0 && through <= 0) null else "${held.coerceAtLeast(0)} held · ${through.coerceAtLeast(0)} through"

/**
 * The redesigned strip's words for the newest notification (Build 6): "Sender · App", plus ": text" only when the user allowed message text
 * (the same rule as [stripLine]).
 */
fun stripHeadline(item: NotificationItem, showText: Boolean): String {
    val head = "${item.title} · ${item.appName}"
    val text = item.content.trim()
    return if (showText && text.isNotEmpty()) "$head: $text" else head
}

/** The apps whose chips the strip shows: newest first, one per app, at most [AuraDockNotify.MaxChips]. */
fun stripChips(items: List<NotificationItem>): List<String> =
    items.sortedByDescending { it.postedAt }.map { it.packageName }.distinct().take(AuraDockNotify.MaxChips)

/**
 * The notification strip along the bottom centre (Build 6): one quiet row of overlapping app-icon chips (newest first), then "Sender · App"
 * for the newest, then the held/through [caption] a step quieter. It draws nothing when there is nothing to say. It sits inside the dock
 * content, so it drifts with it ([com.auradock.ui.components.BurnInProtection]) and no pixel stays lit. [onTap] (null: the row takes no
 * taps) opens the newest one's details; the dock passes it only when message text is allowed.
 */
@Composable
fun NotificationStrip(
    items: List<NotificationItem>,
    showText: Boolean,
    dimmed: Boolean,
    modifier: Modifier = Modifier,
    caption: String? = null,
    onTap: (() -> Unit)? = null
) {
    if (items.isEmpty() && caption == null) return
    val stripColor = if (dimmed) AuraDockColors.StripTextDim else AuraDockColors.StripText
    val captionColor = if (dimmed) AuraDockColors.HeldCaptionDim else AuraDockColors.HeldCaption
    val newest = items.maxByOrNull { it.postedAt }
    Row(
        modifier = modifier
            .padding(horizontal = AuraDockDockLayout.stripPadding, vertical = AuraDockDockLayout.stripVertical)
            .then(
                if (onTap != null && newest != null) Modifier.clickable(role = Role.Button, onClickLabel = "Show notification", onClick = onTap)
                else Modifier
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (newest != null) {
            StripChips(stripChips(items), dimmed)
            Text(
                text = stripHeadline(newest, showText), color = stripColor, style = AuraDockTypography.DockStrip, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = AuraDockNotify.ChipTextGap).weight(1f, fill = false)
            )
        }
        if (caption != null) {
            Text(
                text = caption, color = captionColor, style = AuraDockTypography.DockStrip, maxLines = 1,
                modifier = Modifier.padding(start = if (newest != null) AuraDockDockLayout.captionGap else AuraDockSizes.none)
            )
        }
    }
}

/** The app chips, overlapping: the newest is first and on top. */
@Composable
private fun StripChips(packages: List<String>, dimmed: Boolean) {
    Box {
        packages.forEachIndexed { i, pkg ->
            AppChip(
                packageName = pkg,
                size = AuraDockNotify.Chip,
                ring = AuraDockNotify.ChipRing,
                modifier = Modifier
                    .padding(start = (AuraDockNotify.Chip - AuraDockNotify.ChipOverlap) * i)
                    .zIndex((packages.size - i).toFloat())
                    .graphicsLayer { alpha = if (dimmed) AuraDockNotify.DimChipAlpha else 1f }
            )
        }
    }
}
