package com.auradock.ui.screens.dashboard

import com.auradock.ui.theme.AuraDockSizes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.Icons
import androidx.compose.ui.res.stringResource
import com.auradock.R
import com.auradock.ui.theme.AuraDockUi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.auradock.screensaver.ScreensaverBanner
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockTypography

/**
 * A quiet line about the screensaver test, under the weekly line: "AuraDock started automatically" once the screensaver has really
 * started (with "Done" to put it away), or, a day after install with no screensaver yet, a gentle hint with "Try again".
 */
@Composable
fun ScreensaverNote(banner: ScreensaverBanner, onDone: () -> Unit, onTryAgain: () -> Unit, modifier: Modifier = Modifier) {
    if (banner == ScreensaverBanner.NONE) return
    Row(
        modifier = modifier.fillMaxWidth().padding(top = AuraDockSpacing.smd),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd)
    ) {
        if (banner == ScreensaverBanner.APPEARED) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = AuraDockUi.AccentLight, modifier = Modifier.size(AuraDockSizes.iconSmall))
            Text(text = stringResource(R.string.home_screensaver_started), style = AuraDockTypography.Secondary, color = AuraDockUi.TextPrimary, modifier = Modifier.weight(1f))
            Text(
                text = "Done",
                style = AuraDockTypography.SmallAction,
                color = AuraDockUi.TextSecondary,
                modifier = Modifier.clickable(role = Role.Button, onClick = onDone).padding(vertical = AuraDockSpacing.sm, horizontal = AuraDockSpacing.xs)
            )
        } else {
            Text(text = stringResource(R.string.home_screensaver_waiting), style = AuraDockTypography.Secondary, color = AuraDockUi.TextSecondary, modifier = Modifier.weight(1f))
            Text(
                text = "Try again",
                style = AuraDockTypography.SmallAction,
                color = AuraDockUi.TextPrimary,
                modifier = Modifier.clickable(role = Role.Button, onClick = onTryAgain).padding(vertical = AuraDockSpacing.sm, horizontal = AuraDockSpacing.xs)
            )
        }
    }
}
