package com.auradock.ui.settings

import androidx.compose.ui.res.stringResource
import com.auradock.R
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import com.auradock.screensaver.ScreensaverTestUiState
import com.auradock.ui.components.BackArrow
import com.auradock.ui.components.ListRow
import com.auradock.ui.focus.FocusSettingsActions
import com.auradock.ui.focus.FocusSettingsUiState
import com.auradock.ui.focus.NightModeCard
import com.auradock.ui.focus.SettingsCard
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.theme.AuraDockUiType
import com.auradock.ui.theme.fromScreenBottom
import com.auradock.ui.theme.fromScreenTop
import com.auradock.weather.Weather
import com.auradock.weather.shouldRefresh
import com.auradock.weather.temperatureLabel
import java.util.Date

/** Taps on the version label that open the hidden debug page. */
const val DEBUG_TAPS = 7

/** The rows of the Settings tab. */
enum class SettingsEntry { DOCK, FOCUS, NOTIFICATIONS, PHOTOS, ABOUT, SETUP }

/** The frame of the Settings tab and every page under it: a back arrow (not on the tab itself), the title, then glass sections. */
@Composable
fun SettingsPage(title: String, modifier: Modifier = Modifier, back: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = AuraDockUiDims.Margin, end = AuraDockUiDims.Margin, top = fromScreenTop(AuraDockSpacing.xxl), bottom = fromScreenBottom(AuraDockUiDims.SectionGap)),
        verticalArrangement = Arrangement.spacedBy(AuraDockUiDims.SectionGap)
    ) {
        Column {
            if (back) BackArrow()
            Text(title, style = AuraDockUiType.Title, color = AuraDockUi.TextPrimary)
        }
        content()
    }
}

/** The sentence under a row that says what it does. */
@Composable
fun Explain(text: String) {
    Text(text, style = AuraDockUiType.Body, color = AuraDockUi.TextSecondary, modifier = Modifier.padding(bottom = AuraDockSpacing.sm))
}

/** The Settings tab. [setupStatus] is how many permissions are allowed, "6 of 7 allowed". */
@Composable
fun SettingsScreen(setupStatus: String, onOpen: (SettingsEntry) -> Unit, modifier: Modifier = Modifier) {
    SettingsPage("Settings", modifier, back = false) {
        SettingsCard {
            ListRow("Dock", icon = Icons.Outlined.PhoneAndroid, onClick = { onOpen(SettingsEntry.DOCK) })
            ListRow("Focus", icon = Icons.Outlined.Adjust, onClick = { onOpen(SettingsEntry.FOCUS) }, divider = true)
            ListRow("Notifications", icon = Icons.Outlined.Notifications, onClick = { onOpen(SettingsEntry.NOTIFICATIONS) }, divider = true)
            ListRow("Photos", icon = Icons.Outlined.PhotoLibrary, onClick = { onOpen(SettingsEntry.PHOTOS) }, divider = true)
            ListRow("About", icon = Icons.Outlined.Info, onClick = { onOpen(SettingsEntry.ABOUT) }, divider = true)
        }
        SettingsCard {
            ListRow(stringResource(R.string.focus_settings_permissions), icon = Icons.Outlined.Shield, value = setupStatus, onClick = { onOpen(SettingsEntry.SETUP) })
        }
    }
}

/**
 * When the weather on show is old because no newer reading arrived (a refresh is due and has not succeeded): "Updated 14:05". Null while
 * it is current.
 */
fun weatherUpdatedLine(weather: Weather, nowMillis: Long, format: (Long) -> String): String? =
    if (shouldRefresh(weather, nowMillis)) "Updated ${format(weather.fetchedAt)}" else null

/** Settings, Dock. [weather] is the last reading however old; with none, there is no weather row. */
@Composable
fun DockSettingsScreen(
    state: FocusSettingsUiState,
    actions: FocusSettingsActions,
    screensaverTest: ScreensaverTestUiState,
    weather: Weather?,
    onOpenScreensaverTest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val format: (Long) -> String = { at ->
        val time = DateFormat.getTimeFormat(context).format(Date(at))
        // A reading from an earlier day says which.
        if (android.text.format.DateUtils.isToday(at)) time else "${DateFormat.getMediumDateFormat(context).format(Date(at))}, $time"
    }
    SettingsPage("Dock", modifier) {
        NightModeCard(state.nightMode, actions.onNightMode)
        // Ben (0.5.0): off by default. The row says what is happening (getting the speech files, needs the microphone, listening).
        SettingsCard {
            ListRow(stringResource(R.string.ben_wake_title), checked = state.heyBen, onCheckedChange = actions.onHeyBen, detail = stringResource(state.heyBenStatus.line))
        }
        SettingsCard {
            ListRow(stringResource(R.string.focus_show_now_playing), checked = state.nowPlayingAutoOpen, onCheckedChange = actions.onToggleNowPlayingAutoOpen)
        }
        SettingsCard {
            ListRow(
                stringResource(R.string.focus_screensaver),
                value = if (screensaverTest.appeared) null else "Fix",
                detail = stringResource(
                    when {
                        screensaverTest.appeared -> R.string.focus_screensaver_working
                        screensaverTest.selected -> R.string.focus_screensaver_waiting
                        else -> R.string.focus_screensaver_not_set_up
                    }
                ),
                onClick = onOpenScreensaverTest
            )
            if (weather != null) {
                ListRow(
                    "Weather",
                    value = listOfNotNull(temperatureLabel(weather.temperatureC), weather.city).joinToString(" · "),
                    detail = weatherUpdatedLine(weather, state.nowMillis, format),
                    divider = true
                )
            }
        }
    }
}

/** What Settings, About shows. */
data class AboutUiState(
    /** E.g. "0.2.2 (8)". Tapping it seven times opens the hidden debug page. */
    val version: String = "",
    /** "Share crash reports": on by default. */
    val shareCrashReports: Boolean = true,
    /** "Share usage analytics": on by default. */
    val shareAnalytics: Boolean = true
)

data class AboutActions(
    val onShareCrashReports: (Boolean) -> Unit = {},
    val onShareAnalytics: (Boolean) -> Unit = {},
    val onOpenPrivacy: () -> Unit = {},
    val onReplayOnboarding: () -> Unit = {},
    val onOpenDebug: () -> Unit = {}
)

@Composable
fun AboutScreen(state: AboutUiState, actions: AboutActions, modifier: Modifier = Modifier) {
    SettingsPage("About", modifier) {
        SettingsCard {
            // Crash and performance data to Sentry, never anything personal. Off closes it at once.
            ListRow("Share crash reports", checked = state.shareCrashReports, onCheckedChange = actions.onShareCrashReports)
            Explain(stringResource(R.string.focus_crash_reports_about))
            // Anonymous counts of how the app is used. Off calls PostHog.optOut() at once.
            ListRow("Share usage analytics", checked = state.shareAnalytics, onCheckedChange = actions.onShareAnalytics, divider = true)
            Explain(stringResource(R.string.focus_analytics_about))
        }
        SettingsCard {
            ListRow("Replay onboarding", onClick = actions.onReplayOnboarding, divider = true)
            ListRow("Privacy policy", onClick = actions.onOpenPrivacy)
        }
        if (state.version.isNotEmpty()) {
            var taps by remember { mutableIntStateOf(0) }
            Text(
                text = stringResource(R.string.focus_version, state.version),
                style = AuraDockUiType.Body,
                color = AuraDockUi.TextTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        taps++
                        if (taps >= DEBUG_TAPS) {
                            taps = 0
                            actions.onOpenDebug()
                        }
                    }
                    .padding(vertical = AuraDockSpacing.smd)
            )
        }
    }
}
