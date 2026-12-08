package com.auradock.robolectric

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.auradock.dock.DockTemplate
import com.auradock.ui.onboarding.OnboardingActions
import com.auradock.ui.onboarding.OnboardingScreen
import com.auradock.ui.onboarding.OnboardingUiState
import com.auradock.ui.preview.PreviewData
import com.auradock.ui.screens.TemplateGalleryUiState
import com.auradock.ui.theme.AuraDockTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** "Replay onboarding" (0.4.8): the same four pages from Settings, leaving from the first one, logging nothing. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class ReplayOnboardingTest {
    @get:Rule val rule = createComposeRule()

    private val gallery = TemplateGalleryUiState(DockTemplate.BOLD, PreviewData.dockFull)

    @Test fun `a replay has a way out on the first page and logs no step`() {
        val steps = mutableListOf<String>()
        var exits = 0
        rule.setContent {
            AuraDockTheme {
                OnboardingScreen(
                    OnboardingUiState(gallery = gallery, firstName = "Sam", replay = true),
                    OnboardingActions(onStep = { steps += it }, onExit = { exits++ })
                )
            }
        }
        rule.onNodeWithText("Get started").assertExists()
        rule.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, exits)
        assertEquals(emptyList<String>(), steps)
    }

    @Test fun `the first run has no back arrow on the first page and logs the step`() {
        val steps = mutableListOf<String>()
        rule.setContent {
            AuraDockTheme { OnboardingScreen(OnboardingUiState(gallery = gallery), OnboardingActions(onStep = { steps += it })) }
        }
        rule.onNodeWithContentDescription("Back").assertDoesNotExist()
        assertEquals(listOf("welcome"), steps)
    }
}
