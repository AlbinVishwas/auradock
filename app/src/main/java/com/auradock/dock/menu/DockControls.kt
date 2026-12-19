package com.auradock.dock.menu

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.auradock.R
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockRadii
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiDims
import com.auradock.ui.theme.AuraDockUiType

/**
 * The room kept clear of the system bars and the camera cutout under the control group, on top of whatever those insets are (0.5.0). The two buttons
 * used to sit on the bottom edge, where the gesture bar and the 3-button bar take the touch; this is [AuraDockSpacing.xxl] (24 dp) at least.
 */
val DockControlsClearance = AuraDockSpacing.xxl

/**
 * The small glass control group a tap on the dock shows: **Exit dock** and **Timer**, side by side, bottom centre, fully above the navigation bar
 * or gesture area (and the cutout) by [DockControlsClearance]. It fades in with the dock's fade and out after [AuraDockMotion.DockControlsShown].
 * With a timer already on, "Timer" says "Show timer" and brings it full screen. [onTouched] keeps it up while a finger is on it.
 * Stateless: the controller decides when it shows.
 */
@Composable
fun DockControls(
    visible: Boolean,
    timerRunning: Boolean,
    onExit: () -> Unit,
    onTimer: (() -> Unit)?,
    onTouched: () -> Unit,
    onBen: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // Read from the window the dock is in. The bars are hidden on the dock, so their insets are 0 until they are swiped in; the cutout and any
    // bar still there are still respected, and the clearance is added to the larger of them.
    val insets = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()
    Box(modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(AuraDockMotion.DockFade)),
            exit = fadeOut(tween(AuraDockMotion.DockFade)),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = insets.calculateBottomPadding() + DockControlsClearance)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(AuraDockRadii.pill))
                    .background(AuraDockUiDims.OverContent)
                    .border(AuraDockSpacing.hairline, AuraDockUi.Hairline, RoundedCornerShape(AuraDockRadii.pill))
                    .padding(horizontal = AuraDockSpacing.xs)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.changes.any { it.changedToDown() }) onTouched()
                            }
                        }
                    },
                horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ControlButton(text = stringResource(R.string.dock_controls_exit), icon = { Icon(Icons.Rounded.Close, null, tint = AuraDockUi.TextPrimary, modifier = Modifier.size(AuraDockSizes.iconSmall)) }, onClick = onExit)
                if (onBen != null) {
                    ControlButton(
                        text = stringResource(R.string.dock_controls_ben),
                        icon = { Icon(Icons.Outlined.AutoAwesome, null, tint = AuraDockUi.TextPrimary, modifier = Modifier.size(AuraDockSizes.iconSmall)) },
                        onClick = onBen
                    )
                }
                if (onTimer != null) {
                    ControlButton(
                        text = stringResource(if (timerRunning) R.string.dock_controls_timer_running else R.string.dock_controls_timer),
                        icon = { Icon(Icons.Rounded.Timer, null, tint = AuraDockUi.TextPrimary, modifier = Modifier.size(AuraDockSizes.iconSmall)) },
                        onClick = onTimer
                    )
                }
            }
        }
    }
}

@Composable
private fun ControlButton(text: String, icon: @Composable () -> Unit, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = AuraDockSizes.touchTarget)
            .clip(RoundedCornerShape(AuraDockRadii.pill))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = AuraDockSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Text(text = text, style = AuraDockUiType.Button, color = AuraDockUi.TextPrimary, maxLines = 1)
    }
}
