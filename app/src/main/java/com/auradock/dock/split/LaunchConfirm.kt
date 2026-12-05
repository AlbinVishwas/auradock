package com.auradock.dock.split

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.core.graphics.drawable.toBitmap
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockLaunchPill
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockRadii
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** The app a tapped widget opens: its package, and its icon for the pill (null: a plain "open" symbol is drawn). */
data class LaunchTarget(val packageName: String, val icon: Bitmap? = null)

/**
 * Launch confirm: what a tap on a widget can do. [resolve] says which app the widget opens right now (null: none, so no pill); [open] starts
 * it and leaves the dock (the dock's owner finishes the screensaver or closes the in-app dock, as Exit dock does).
 */
data class LaunchActions(
    val resolve: (WidgetKind, NowPlayingState?) -> LaunchTarget? = { _, _ -> null },
    val open: (LaunchTarget) -> Unit = {}
)

/**
 * The widgets that open an app when tapped (with a confirm): Up next opens the calendar app, Now playing the app that is playing.
 * Weather opens nothing, and nor does any other widget.
 */
fun opensApp(kind: WidgetKind): Boolean = kind == WidgetKind.UP_NEXT || kind == WidgetKind.NOW_PLAYING

/** Finds and starts the app behind a widget. A singleton: the app dock and the screensaver share it. */
@Singleton
class AppLauncher @Inject constructor(@ApplicationContext private val context: Context) {
    fun resolve(kind: WidgetKind, nowPlaying: NowPlayingState?): LaunchTarget? {
        val pm = context.packageManager
        val pkg = when (kind) {
            WidgetKind.UP_NEXT -> calendarPackage(pm)
            WidgetKind.NOW_PLAYING -> nowPlaying?.packageName
            else -> null
        } ?: return null
        if (pm.getLaunchIntentForPackage(pkg) == null) return null
        val icon = runCatching { pm.getApplicationIcon(pkg).toBitmap(ICON_PX, ICON_PX) }.getOrNull()
        return LaunchTarget(pkg, icon)
    }

    /** Starts the app's launcher activity. Returns false if it cannot be started (the dock then stays). */
    fun open(target: LaunchTarget): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(target.packageName)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ?: return false
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    private fun calendarPackage(pm: PackageManager): String? {
        val intent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
        return runCatching { pm.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
            .map { it.activityInfo.packageName }.firstOrNull { it != "android" }
    }

    private companion object { const val ICON_PX = 96 }
}

/**
 * Wraps a widget that opens an app: a tap on it shows the [LaunchPill] over it (and nothing else happens), so a stray touch on the stand never
 * leaves the dock. Other widgets are drawn as they are. Not active while Split's edit mode is open.
 */
@Composable
fun LaunchConfirm(kind: WidgetKind, env: WidgetEnv, content: @Composable () -> Unit) {
    if (!opensApp(kind)) {
        content()
        return
    }
    val launch = env.actions.split.launch
    val nowPlaying by rememberUpdatedState(env.state.split.nowPlaying)
    val resolve by rememberUpdatedState(launch.resolve)
    val open by rememberUpdatedState(launch.open)
    val editing = env.state.split.editing != null
    var shown by remember(kind) { mutableStateOf<LaunchTarget?>(null) }
    var token by remember { mutableIntStateOf(0) }
    Box(
        Modifier.fillMaxSize().pointerInput(kind, editing) {
            if (!editing) detectTapGestures { shown = resolve(kind, nowPlaying)?.also { token++ } }
        }
    ) {
        content()
        shown?.let { target ->
            // A new tap starts a new pill (and its 3 seconds).
            key(token) {
                LaunchPill(
                    target, onOpen = { shown = null; open(target) }, onGone = { shown = null },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = AuraDockLaunchPill.Inset)
                )
            }
        }
    }
}

/**
 * The small pill over a widget: the app's icon and "Open". It scales from 0.9 to 1 while it fades in over [AuraDockMotion.PickerIn], stays
 * until 3 s after it appeared, then fades out in 200 ms and calls [onGone]. Tapping it calls [onOpen].
 */
@Composable
fun LaunchPill(
    target: LaunchTarget,
    onOpen: () -> Unit,
    onGone: () -> Unit,
    modifier: Modifier = Modifier,
    /** How long it stays after appearing; null: it stays until its owner removes it (the notification details view, which closes itself). */
    shownMs: Int? = AuraDockLaunchPill.Shown
) {
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(AuraDockLaunchPill.ScaleFrom) }
    val gone by rememberUpdatedState(onGone)
    LaunchedEffect(Unit) {
        coroutineScope {
            launch { scale.animateTo(1f, AuraDockMotion.tween(AuraDockMotion.PickerIn, AuraDockMotion.EasingStandBy)) }
            alpha.animateTo(1f, AuraDockMotion.tween(AuraDockMotion.PickerIn, AuraDockMotion.EasingStandBy))
        }
        if (shownMs == null) return@LaunchedEffect
        delay((shownMs - AuraDockMotion.PickerIn).toLong())
        alpha.animateTo(0f, AuraDockMotion.tween(AuraDockLaunchPill.FadeOut, AuraDockMotion.EasingStandBy))
        gone()
    }
    Row(
        modifier
            .graphicsLayer { this.alpha = alpha.value; scaleX = scale.value; scaleY = scale.value }
            .height(AuraDockLaunchPill.Height)
            .clip(CircleShape)
            .background(AuraDockColors.QuietPill)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(start = AuraDockLaunchPill.PaddingStart, end = AuraDockLaunchPill.PaddingEnd),
        horizontalArrangement = Arrangement.spacedBy(AuraDockLaunchPill.IconGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val icon = target.icon
        if (icon != null) {
            Image(icon.asImageBitmap(), contentDescription = null, modifier = Modifier.size(AuraDockLaunchPill.Icon).clip(RoundedCornerShape(AuraDockRadii.tile)))
        } else {
            Box(Modifier.size(AuraDockLaunchPill.Icon), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = AuraDockColors.DockText, modifier = Modifier.size(AuraDockLaunchPill.IconGlyph))
            }
        }
        Text("Open", style = AuraDockLaunchPill.Label, color = AuraDockColors.DockText)
    }
}
