package com.auradock.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.auradock.ui.settings.SettingsPage
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiType

/** What the Setup page shows. */
data class SetupUiState(
    /** The permissions that are currently allowed. */
    val granted: Set<SetupPermission>
)

/** What the user can do on the Setup page. */
data class SetupActions(val onAllowPermission: (SetupPermission) -> Unit = {})

/** Settings, Setup and permissions: every permission with its status, so ones skipped in the walkthrough can be allowed later. */
@Composable
fun SetupScreen(state: SetupUiState, actions: SetupActions, modifier: Modifier = Modifier) {
    SettingsPage("Setup and permissions", modifier) {
        Text(
            text = "${state.granted.count { it.inSetup }} of ${SetupPermission.entries.count { it.inSetup }} allowed. What they read stays on this phone unless a card says otherwise.",
            style = AuraDockUiType.Body,
            color = AuraDockUi.TextSecondary
        )
        Column(verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd)) {
            SetupPermission.entries.filter { it.inSetup }.forEach { permission ->
                PermissionCard(
                    permission = permission,
                    granted = permission in state.granted,
                    onAllow = { actions.onAllowPermission(permission) },
                    showStatus = true
                )
            }
        }
    }
}
