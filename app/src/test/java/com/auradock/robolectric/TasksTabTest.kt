package com.auradock.robolectric

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.auradock.tasks.TaskEntity
import com.auradock.ui.tasks.TasksActions
import com.auradock.ui.tasks.TasksScreen
import com.auradock.ui.tasks.TasksUiState
import com.auradock.ui.theme.AuraDockTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** The Tasks tab (0.4.4): the plan count, and picking another day. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class TasksTabTest {
    @get:Rule val rule = createComposeRule()

    private val now = 1_700_000_000_000L
    private val tasks = listOf(
        TaskEntity(id = 1, title = "One", createdAt = now),
        TaskEntity(id = 2, title = "Two", done = true, createdAt = now, completedAt = now),
        TaskEntity(id = 3, title = "Three", createdAt = now)
    )

    @Test fun `another day is empty and says whose plan it is`() {
        rule.setContent { AuraDockTheme { TasksScreen(TasksUiState(now, tasks), TasksActions()) } }
        rule.onNodeWithText("1 of 3 done").assertExists()
        val tomorrow = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate().plusDays(1)
        rule.onNodeWithText(tomorrow.format(DateTimeFormatter.ofPattern("dd"))).performClick()
        rule.onNodeWithText(tomorrow.format(DateTimeFormatter.ofPattern("EEEE")) + "'s plan").assertExists()
        rule.onNodeWithText("No tasks yet. Add one with +.").assertDoesNotExist()
        rule.onNodeWithText("One").assertDoesNotExist()
    }
}
