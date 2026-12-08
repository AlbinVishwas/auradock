package com.auradock.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.auradock.ui.settings.SettingsPage
import com.auradock.ui.theme.AuraDockSpacing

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
