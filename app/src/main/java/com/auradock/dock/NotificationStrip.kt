package com.auradock.dock

import com.auradock.ui.theme.AuraDockTypography
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockDockLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import com.auradock.data.NotificationItem
import com.auradock.dock.notify.AppChip
import com.auradock.ui.theme.AuraDockNotify
import com.auradock.ui.theme.AuraDockSizes

/**
 * The counts behind "6 silenced · 2 allowed": how many notifications Do Not Disturb silenced during this session and how many reached the
 * user (a picked app, or someone Do Not Disturb allows). Counts only, never what a notification said. Null when both are zero, so a quiet
 * session shows nothing. The words are added by the caller (R.string.dock_strip_counts).
 */
fun heldCounts(held: Int, through: Int): Pair<Int, Int>? =
    if (held <= 0 && through <= 0) null else held.coerceAtLeast(0) to through.coerceAtLeast(0)

/** The apps whose chips the strip shows: newest first, one per app, the first [AuraDockNotify.MaxChips] (then a "+N" chip, see [stripOverflow]). */
fun stripChips(items: List<NotificationItem>): List<String> =
    items.sortedByDescending { it.postedAt }.map { it.packageName }.distinct().take(AuraDockNotify.MaxChips)

/** How many more apps than [AuraDockNotify.MaxChips] have something to show: the "+N" chip. Zero when they all fit. */
fun stripOverflow(items: List<NotificationItem>): Int =
    (items.map { it.packageName }.distinct().size - AuraDockNotify.MaxChips).coerceAtLeast(0)

/**
 * The notification strip along the bottom centre: one quiet row of overlapping app-icon chips (newest first, three, then "+N"), then the
 * counts [caption] a step quieter. What a notification says is in the capsule that shows when it arrives. It draws nothing when there is nothing to say. It sits inside the dock
 * content, so it drifts with it ([com.auradock.ui.components.BurnInProtection]) and no pixel stays lit. [onTap] (null: the row takes no
 * taps) opens the newest one's details; the dock passes it only when message text is allowed.
 */
@Composable
fun NotificationStrip(
    items: List<NotificationItem>,
    showText: Boolean,
    modifier: Modifier = Modifier,
    caption: String? = null,
    onTap: (() -> Unit)? = null
) {
    if (items.isEmpty() && caption == null) return
    val captionColor = AuraDockColors.HeldCaption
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
        if (newest != null) StripChips(stripChips(items), stripOverflow(items))
        if (caption != null) {
            Text(
                text = caption, color = captionColor, style = AuraDockTypography.DockStrip, maxLines = 1,
                modifier = Modifier.padding(start = if (newest != null) AuraDockDockLayout.captionGap else AuraDockSizes.none)
            )
        }
    }
}

/** The app chips, overlapping: the newest is first and on top. More apps than fit end in a "+N" chip. */
@Composable
private fun StripChips(packages: List<String>, overflow: Int) {
    Box {
        packages.forEachIndexed { i, pkg ->
            AppChip(
                packageName = pkg,
                size = AuraDockNotify.Chip,
                ring = AuraDockNotify.ChipRing,
                modifier = Modifier
                    .padding(start = (AuraDockNotify.Chip - AuraDockNotify.ChipOverlap) * i)
                    .zIndex((packages.size - i).toFloat())
            )
        }
        if (overflow > 0) {
            Box(
                Modifier
                    .padding(start = (AuraDockNotify.Chip - AuraDockNotify.ChipOverlap) * packages.size)
                    .height(AuraDockNotify.Chip)
                    .widthIn(min = AuraDockNotify.Chip)
                    .clip(CircleShape)
                    .background(AuraDockNotify.ChipFallback)
                    .padding(horizontal = AuraDockNotify.ChipOverflowPadding),
                contentAlignment = Alignment.Center
            ) { Text("+$overflow", style = AuraDockNotify.ChipInitialStyle, color = AuraDockNotify.ChipInitial, maxLines = 1) }
        }
    }
}
