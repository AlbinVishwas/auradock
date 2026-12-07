package com.auradock.ui.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.auradock.ui.components.Chip
import com.auradock.ui.components.EmptyState
import com.auradock.ui.components.GlassCard
import com.auradock.ui.components.GlassNav
import com.auradock.ui.components.GlassTextField
import com.auradock.ui.components.ListRow
import com.auradock.ui.components.NavTab
import com.auradock.ui.components.PrimaryButton
import com.auradock.ui.components.SecondaryButton
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.theme.AuraDockUiType

/** Every shared component on one page, for screenshots. Debug builds only. */
@Composable
fun ComponentsScreen() {
    var chip by remember { mutableStateOf(1) }
    var on by remember { mutableStateOf(true) }
    var text by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf(NavTab.HOME) }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.statusBarsPadding().padding(horizontal = AuraDockUiDims.Margin, vertical = AuraDockSpacing.md),
            verticalArrangement = Arrangement.spacedBy(AuraDockUiDims.SectionGap)
        ) {
            Text("Components", style = AuraDockUiType.Title, color = AuraDockUi.TextPrimary)
            GlassCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd)) {
                    Text("YOUR DOCK", style = AuraDockUiType.Caption, color = AuraDockUi.TextTertiary)
                    Text("Card title", style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm)) {
                        listOf("25 min", "50 min", "90 min").forEachIndexed { i, l -> Chip(l, chip == i, { chip = i }) }
                    }
                    PrimaryButton("Dock now", {})
                    SecondaryButton("Just dock", {}, Modifier.align(Alignment.CenterHorizontally))
                }
            }
            GlassCard(Modifier.fillMaxWidth()) {
                Column {
                    ListRow("Calendar", icon = Icons.Outlined.Event, value = "Connected", onClick = {})
                    ListRow("Night mode", icon = Icons.Outlined.NightsStay, checked = on, onCheckedChange = { on = it }, divider = true)
                }
            }
            GlassTextField(text, { text = it }, "Search templates")
            GlassCard(Modifier.fillMaxWidth()) { EmptyState(Icons.Outlined.Event, "Nothing on your calendar today.") }
        }
        GlassNav(tab, { tab = it }, Modifier.align(Alignment.BottomCenter))
    }
}
