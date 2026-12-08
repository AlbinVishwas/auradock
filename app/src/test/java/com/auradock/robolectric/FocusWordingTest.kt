package com.auradock.robolectric

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.auradock.ui.focus.FocusSettingsActions
import com.auradock.ui.focus.FocusSettingsScreen
import com.auradock.ui.focus.FocusSettingsUiState
import com.auradock.ui.focus.NotificationSettingsScreen
import com.auradock.ui.onboarding.SetupPermission
import com.auradock.ui.preview.PreviewData
import com.auradock.ui.theme.AuraDockTheme
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The Focus page and onboarding say what picked apps and VIPs really do: picked apps show on the dock but Android keeps them silent under
 * Do Not Disturb; only calls ring through. Nothing may promise that an app or a message "can reach you".
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w412dp-h915dp-xhdpi")
class FocusWordingTest {
    @get:Rule val rule = createComposeRule()

    private val state = FocusSettingsUiState(
        hasDndAccess = true, hasNotificationAccess = true, apps = PreviewData.apps,
        pickedApps = listOf("pkg.chat"), showMessageText = false
    )

    @Test fun `the picked apps card is called Show on dock and promises nothing more`() {
        rule.setContent { AuraDockTheme { NotificationSettingsScreen(state, FocusSettingsActions()) } }
        rule.onNodeWithText("Show on dock").assertExists()
        rule.onNodeWithText("Apps that can reach you").assertDoesNotExist()
        rule.onNodeWithText("count as let through", substring = true).assertDoesNotExist()
    }

    @Test fun `the VIPs card says their calls ring, not that they can reach you`() {
        rule.setContent { AuraDockTheme { FocusSettingsScreen(state, FocusSettingsActions()) } }
        rule.onNodeWithText("VIPs").assertExists()
        rule.onNodeWithText("Their calls ring during Focus. Messages stay silent.").assertExists()
        rule.onNodeWithText("People who can always reach you").assertDoesNotExist()
        rule.onNodeWithText("count as let through", substring = true).assertDoesNotExist()
    }

    @Test fun `onboarding does not promise people can always reach you`() {
        val contacts = SetupPermission.CONTACTS
        val app = ApplicationProvider.getApplicationContext<Application>()
        assertFalse(app.getString(contacts.why).contains("reach you"))
        assertFalse(app.getString(contacts.sheetTitle).contains("reach you"))
    }
}
