package com.auradock.ui.components

import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockRadii
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.auradock.ui.preview.PreviewComponent
import androidx.compose.ui.unit.dp
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockTheme
import com.auradock.ui.theme.AuraDockTypography
import com.auradock.ui.theme.LocalAuraDockSpacing

@Composable
fun TodaySnapshotCard(
    items: List<String>,
    modifier: Modifier = Modifier,
    title: String = "Today",
    emptyStateText: String = "No events today",
    actionText: String? = null,
    onAction: () -> Unit = {}
) {
    val spacing = LocalAuraDockSpacing.current

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(AuraDockRadii.card),
        color = AuraDockUi.SurfaceRaised,
        border = androidx.compose.foundation.BorderStroke(AuraDockUi.HairlineWidth, AuraDockUi.Hairline),
        tonalElevation = AuraDockSizes.none
    ) {
        Column(modifier = Modifier.padding(spacing.mdl)) {
            Text(
                text = title,
                style = AuraDockTypography.Section,
                color = AuraDockUi.TextPrimary
            )
            Spacer(modifier = Modifier.height(spacing.sm))
            if (items.isEmpty()) {
                if (emptyStateText.isNotBlank()) Text(
                    text = emptyStateText,
                    style = AuraDockTypography.Secondary,
                    color = AuraDockUi.TextSecondary
                )
                if (actionText != null) {
                    Spacer(modifier = Modifier.height(spacing.md))
                    QuietPill(text = actionText, onClick = onAction)
                }
            } else {
                items.forEachIndexed { index, item ->
                    Text(
                        text = item,
                        style = AuraDockTypography.Body,
                        color = AuraDockUi.TextPrimary
                    )
                    if (index != items.lastIndex) {
                        Spacer(modifier = Modifier.height(spacing.sm))
                    }
                }
            }
        }
    }
}

@PreviewComponent
@Composable
private fun TodaySnapshotCardPreview() {
    AuraDockTheme {
        TodaySnapshotCard(
            items = listOf(
                "Team standup 10:30",
                "Investor call 14:00"
            )
        )
    }
}

@PreviewComponent
@Composable
private fun TodaySnapshotCardEmptyPreview() {
    AuraDockTheme {
        TodaySnapshotCard(items = emptyList())
    }
}
