package com.auradock.dock.menu

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockDockLayout
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockRadii
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockTypography
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * The dock menu sheet (stateless): a compact sheet at the bottom centre of the dock with one row of pills, over a 60% black scrim. It only
 * draws [state] and reports what happens; the logic is [DockMenuController]'s.
 *
 * Contract: drawn by the dock's owner outside the burn-in drift (in the screensaver inside RotatedContent). [onAction] for a pill,
 * [onDismiss] for a tap on the scrim, [onTouched] for any touch on the sheet (watched, never consumed), [onGone] once the leave
 * animation has ended after [DockMenuState.open] turned false. The sheet stays composed while it leaves.
 *
 * Motion: it rises from below its own bottom edge on the sheet spring while it goes from blur 12 to sharp and from clear to opaque
 * (Blur to focus; no blur below Android 12). Leaving reverses that.
 *
 * [startSettled] is for previews only: it draws an open sheet at rest, with no entry animation, so a static preview is not blank.
 */
@Composable
fun DockMenuSheet(
    state: DockMenuState,
    onAction: (DockMenuAction) -> Unit,
    onDismiss: () -> Unit,
    onTouched: () -> Unit,
    onGone: () -> Unit,
    modifier: Modifier = Modifier,
    startSettled: Boolean = false
) {
    val settledAtStart = startSettled && state.open
    var composed by remember { mutableStateOf(settledAtStart) }
    // 0 = not there, 1 = there: the scrim's opacity, and (with the blur) the sheet's opacity.
    val scrim = remember { Animatable(if (settledAtStart) 1f else 0f) }
    val focus = remember { Animatable(if (settledAtStart) 1f else 0f) }
    // 1 = fully below its bottom edge, 0 = in place (a fraction of the sheet's own height).
    val below = remember { Animatable(if (settledAtStart) 0f else 1f) }
    val open by rememberUpdatedState(state.open)

    LaunchedEffect(state.open) {
        if (state.open) {
            composed = true
            coroutineScope {
                launch { scrim.animateTo(1f, AuraDockMotion.tween(AuraDockMotion.Slow)) }
                launch { below.animateTo(0f, AuraDockMotion.softSpring()) }
                launch { focus.animateTo(1f, AuraDockMotion.tween(AuraDockMotion.BlurToFocus, AuraDockMotion.EasingEmphasized)) }
            }
        } else if (composed) {
            coroutineScope {
                launch { scrim.animateTo(0f, AuraDockMotion.tween(AuraDockMotion.Slow)) }
                launch { below.animateTo(1f, AuraDockMotion.softSpring()) }
                launch { focus.animateTo(0f, AuraDockMotion.tween(AuraDockMotion.BlurToFocus, AuraDockMotion.EasingEmphasized)) }
            }
            composed = false
            onGone()
        }
    }

    if (composed) {
        Box(modifier = modifier.fillMaxSize()) {
            // A tap outside the sheet closes the menu; while it is leaving the scrim still takes the touch but does nothing.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = scrim.value }
                    .background(AuraDockColors.Scrim)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (open) onDismiss() }
            )
            val latestTouched by rememberUpdatedState(onTouched)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = AuraDockDockLayout.menuMaxWidth)
                    .wrapContentWidth()
                    .graphicsLayer {
                        translationY = below.value * size.height
                        alpha = focus.value
                    }
                    .then(
                        if (focus.value < 1f) Modifier.blur((AuraDockMotion.BlurToFocusRadiusDp * (1f - focus.value)).dp) else Modifier
                    )
                    .clip(RoundedCornerShape(topStart = AuraDockRadii.sheet, topEnd = AuraDockRadii.sheet))
                    .background(AuraDockColors.SurfaceRaised)
                    // Any touch down on the sheet restarts the idle time. Watched first, never consumed, so the pills still get it.
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.changes.any { it.changedToDown() }) latestTouched()
                            }
                        }
                    }
                    // A tap that misses a pill stops here: it never reaches the scrim under the sheet.
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(
                        start = AuraDockSpacing.lg,
                        end = AuraDockSpacing.lg,
                        top = AuraDockSpacing.smd,
                        bottom = AuraDockSpacing.lg
                    ),
                verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.mdl),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Decorative: the sheet is not draggable.
                Box(
                    Modifier
                        .size(AuraDockSizes.handleWidth, AuraDockSizes.handleHeight)
                        .clip(RoundedCornerShape(AuraDockSizes.lineThick))
                        .background(AuraDockColors.SheetHandle)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd)) {
                    state.actions.forEach { action ->
                        DockMenuPill(text = action.label(), primary = action == DockMenuAction.EXIT, onClick = { onAction(action) })
                    }
                }
            }
        }
    }
}

private fun DockMenuAction.label(): String = when (this) {
    DockMenuAction.EXIT -> "Exit dock"
    DockMenuAction.UNDO_FOCUS -> "Undo focus"
    DockMenuAction.EDIT_WIDGETS -> "Edit widgets"
}

/**
 * A pill of the dock menu: 56 dp high and as wide as its label. [primary] is the accent one (Exit dock); the rest are quiet.
 * (The style guide's PrimaryPill is full width and its QuietPill is 40 dp with a caption, so neither fits a row of three.)
 */
@Composable
fun DockMenuPill(text: String, primary: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(AuraDockSizes.pill)
            .clip(RoundedCornerShape(AuraDockRadii.pill))
            .background(if (primary) AuraDockColors.Accent else AuraDockColors.QuietPill)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = AuraDockSpacing.lg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = AuraDockTypography.Button,
            color = if (primary) AuraDockColors.OnAccent else AuraDockColors.OnBackground,
            maxLines = 1
        )
    }
}
