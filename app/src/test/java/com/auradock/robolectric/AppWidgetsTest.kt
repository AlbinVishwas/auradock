package com.auradock.robolectric

import android.app.Activity
import android.app.Application
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.auradock.dock.DockActions
import com.auradock.dock.DockContent
import com.auradock.dock.DockTemplate
import com.auradock.dock.DockUiState
import com.auradock.dock.SplitUiState
import com.auradock.dock.split.APPS_SCREENSAVER_NOTE
import com.auradock.dock.split.APP_WIDGET_GONE_NOTE
import com.auradock.dock.split.APP_WIDGET_SCREENSAVER_NOTE
import com.auradock.dock.split.AppWidgetActions
import com.auradock.dock.split.AppWidgetAdder
import com.auradock.dock.split.AppWidgetCard
import com.auradock.dock.split.AppWidgetChoice
import com.auradock.dock.split.AppWidgetController
import com.auradock.dock.split.AppWidgetFlow
import com.auradock.dock.split.AppWidgetHostLauncher
import com.auradock.dock.split.SplitActions
import com.auradock.dock.split.SplitAddSheet
import com.auradock.dock.split.SplitStacks
import com.auradock.dock.split.WidgetEnv
import com.auradock.dock.split.WidgetKind
import com.auradock.ui.preview.PreviewData
import com.auradock.ui.theme.AuraDockSplitTones
import com.auradock.ui.theme.AuraDockTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers

/**
 * Other apps' widgets on the Split dock (Build 5): the Apps section lists what the phone offers (Robolectric's AppWidgetManager), adding goes
 * through the bind and settings steps, and the screensaver, which cannot run them, shows a quiet placeholder.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35], qualifiers = "w915dp-h412dp-land-xhdpi")
class AppWidgetsTest {
    @get:Rule val rule = createComposeRule()

    private val context: Application = ApplicationProvider.getApplicationContext()
    private val manager: AppWidgetManager get() = AppWidgetManager.getInstance(context)
    private lateinit var controller: AppWidgetController

    private fun provider(pkg: String, cls: String, label: String, configure: ComponentName? = null): AppWidgetProviderInfo {
        val info = AppWidgetProviderInfo()
        info.provider = ComponentName(pkg, cls)
        info.configure = configure
        // providerInfo is not public API: the label the phone shows for the widget comes from it.
        ReflectionHelpers.setField(info, "providerInfo", ActivityInfo().apply {
            packageName = pkg; name = cls; nonLocalizedLabel = label
            applicationInfo = ApplicationInfo().apply { packageName = pkg }
        })
        return info
    }

    private val clock = provider("com.example.clock", "com.example.clock.ClockWidget", "Alarm clock")
    private val notes = provider("com.example.notes", "com.example.notes.NotesWidget", "Quick notes")

    @Before fun setUp() {
        shadowOf(manager).addInstalledProvider(notes)
        shadowOf(manager).addInstalledProvider(clock)
        shadowOf(manager).addInstalledProvider(provider(context.packageName, "com.auradock.ui.widgets.OwnWidget", "AuraDock own"))
        controller = AppWidgetController(context)
    }

    private fun env(actions: AppWidgetActions, state: DockUiState = PreviewData.dockFull) =
        WidgetEnv(state, use24Hour = true, tones = AuraDockSplitTones.Day, actions = DockActions(split = SplitActions(appWidgets = actions)))

    private fun sheet(actions: AppWidgetActions, onPick: (AppWidgetChoice) -> Unit = {}) {
        rule.setContent {
            AuraDockTheme {
                Box(Modifier.fillMaxSize()) {
                    SplitAddSheet("left", inStack = listOf(WidgetKind.DIAL), offered = listOf(WidgetKind.WEATHER), env = env(actions), onPick = {}, onDismiss = {}, onPickApp = onPick)
                }
            }
        }
    }

    // ── the Apps section ────────────────────────────────────────────────────────────────────────────────────────────

    @Test fun `the Apps section lists the widgets other apps offer, by name, and not AuraDock's own`() {
        sheet(AppWidgetActions(controller, live = true, adder = AppWidgetAdder { _, _ -> }))
        rule.onNodeWithText("Apps").assertIsDisplayed()
        rule.waitUntil(5_000) { rule.onAllNodesWithTextCount("Alarm clock") > 0 }
        rule.onNodeWithText("Alarm clock").assertIsDisplayed()
        rule.onNodeWithText("Quick notes").assertIsDisplayed()
        assertEquals(0, rule.onAllNodesWithTextCount("AuraDock own"))
        assertEquals(listOf("Alarm clock", "Quick notes"), controller.choices().map { it.label }) // by name
    }

    @Test fun `tapping a widget in the Apps section picks it`() {
        var picked: AppWidgetChoice? = null
        sheet(AppWidgetActions(controller, live = true, adder = AppWidgetAdder { _, _ -> })) { picked = it }
        rule.waitUntil(5_000) { rule.onAllNodesWithTextCount("Quick notes") > 0 }
        rule.onNodeWithText("Quick notes").performClick()
        assertEquals(ComponentName("com.example.notes", "com.example.notes.NotesWidget"), picked?.provider)
    }

    @Test fun `the Apps section no longer says Coming soon`() {
        sheet(AppWidgetActions(controller, live = true, adder = AppWidgetAdder { _, _ -> }))
        assertEquals(0, rule.onAllNodesWithTextCount("Coming soon"))
    }

    @Test fun `in the screensaver adding is not offered, and the section says so`() {
        sheet(AppWidgetActions(controller, live = false, adder = null))
        rule.onNodeWithText(APPS_SCREENSAVER_NOTE).assertIsDisplayed()
        assertEquals(0, rule.onAllNodesWithTextCount("Alarm clock"))
    }

    // ── drawing ─────────────────────────────────────────────────────────────────────────────────────────────────────

    @Test fun `in the screensaver an app widget is a quiet placeholder`() {
        rule.setContent {
            AuraDockTheme { Box(Modifier.fillMaxSize()) { AppWidgetCard(7, env(AppWidgetActions(controller, live = false))) } }
        }
        rule.onNodeWithText(APP_WIDGET_SCREENSAVER_NOTE).assertIsDisplayed()
    }

    @Test fun `the placeholder shows inside the Split dock when the stack holds an app widget`() {
        val state = PreviewData.dockFull.copy(split = SplitUiState(stacks = SplitStacks(left = listOf(WidgetKind.APP_WIDGET), leftApp = 7, right = listOf(WidgetKind.MONTH))))
        rule.setContent {
            AuraDockTheme {
                Box(Modifier.fillMaxSize()) {
                    DockContent(DockTemplate.SPLIT, state, actions = DockActions(split = SplitActions(appWidgets = AppWidgetActions(controller, live = false))))
                }
            }
        }
        rule.onNodeWithText(APP_WIDGET_SCREENSAVER_NOTE).assertIsDisplayed()
    }

    @Test fun `in the app dock a widget whose app is gone shows that it is gone`() {
        rule.setContent {
            AuraDockTheme { Box(Modifier.fillMaxSize()) { AppWidgetCard(7, env(AppWidgetActions(controller, live = true))) } } // 7 was never bound
        }
        rule.onNodeWithText(APP_WIDGET_GONE_NOTE).assertIsDisplayed()
    }

    // ── adding: allocate, bind, configure ──────────────────────────────────────────────────────────────────────────

    private class FakeHost : AppWidgetHostLauncher {
        var bindAsked: Int? = null
        var configureAsked: Int? = null
        override fun askToBind(id: Int, provider: ComponentName, requestCode: Int) { bindAsked = id }
        override fun configure(id: Int, requestCode: Int) { configureAsked = id }
    }

    @Test fun `an add the system allows straight away gives back an id, with nothing asked`() {
        shadowOf(manager).setAllowedToBindAppWidgets(true)
        val host = FakeHost()
        var result: Int? = null
        var called = false
        AppWidgetFlow(controller, host).add(clock.provider) { result = it; called = true }
        assertTrue(called)
        assertNotNull(result)
        assertNull(host.bindAsked)
        assertNull(host.configureAsked)
    }

    @Test fun `when the system asks, the answer decides`() {
        shadowOf(manager).setAllowedToBindAppWidgets(false)
        val host = FakeHost()
        val flow = AppWidgetFlow(controller, host)
        var result: Int? = -1
        flow.add(clock.provider) { result = it }
        assertNotNull(host.bindAsked)
        assertEquals(-1, result) // waiting for the prompt
        assertTrue(flow.onActivityResult(AppWidgetFlow.REQUEST_BIND, Activity.RESULT_CANCELED, null))
        assertNull(result) // refused: nothing added, the id is given back
    }

    @Test fun `a granted bind completes the add`() {
        shadowOf(manager).setAllowedToBindAppWidgets(false)
        val host = FakeHost()
        val flow = AppWidgetFlow(controller, host)
        var result: Int? = null
        flow.add(clock.provider) { result = it }
        flow.onActivityResult(AppWidgetFlow.REQUEST_BIND, Activity.RESULT_OK, null)
        assertEquals(host.bindAsked, result)
    }

    @Test fun `a widget with a settings screen is configured before it is added, and cancelling that adds nothing`() {
        shadowOf(manager).setAllowedToBindAppWidgets(true)
        val configurable = provider("com.example.cal", "com.example.cal.Widget", "Calendar", configure = ComponentName("com.example.cal", "com.example.cal.Settings"))
        shadowOf(manager).addInstalledProvider(configurable)
        val host = FakeHost()
        val flow = AppWidgetFlow(controller, host)
        var result: Int? = -1
        flow.add(configurable.provider) { result = it }
        assertNotNull(host.configureAsked)
        assertEquals(-1, result)
        flow.onActivityResult(AppWidgetFlow.REQUEST_CONFIGURE, Activity.RESULT_CANCELED, null)
        assertNull(result)

        var second: Int? = null
        flow.add(configurable.provider) { second = it }
        flow.onActivityResult(AppWidgetFlow.REQUEST_CONFIGURE, Activity.RESULT_OK, null)
        assertNotNull(second)
    }

    @Test fun `only one add runs at a time`() {
        shadowOf(manager).setAllowedToBindAppWidgets(false)
        val flow = AppWidgetFlow(controller, FakeHost())
        flow.add(clock.provider) { }
        var second: Int? = -1
        flow.add(notes.provider) { second = it }
        assertNull(second)
    }
}

private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTextCount(text: String): Int =
    onAllNodesWithText(text).fetchSemanticsNodes().size
