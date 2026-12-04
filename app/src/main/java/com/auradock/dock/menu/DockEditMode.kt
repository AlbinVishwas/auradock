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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.util.lerp
import com.auradock.dock.DockTemplate
import com.auradock.ui.screens.PaletteDots
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockRadii
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockTypography
import com.auradock.ui.theme.BoldPalette

/**
 * Edit mode's progress, 0 (the dock as usual) to 1 (edit mode at rest): [AuraDockMotion.EditEnter] in, [AuraDockMotion.EditExit] out,
 * on [AuraDockMotion.EasingStandBy] (MOTION_STUDY §5). The frame and the overlay each run one, started by the same [open], so they
 * move together. [onSettledClosed] is called when a close has finished.
 */
@Composable
private fun rememberEditProgress(open: Boolean, startSettled: Boolean = false, onSettledClosed: () -> Unit = {}): Animatable<Float, *> {
    val progress = remember { Animatable(if (startSettled && open) 1f else 0f) }
    val latestClosed by rememberUpdatedState(onSettledClosed)
    var wasOpen by remember { mutableStateOf(startSettled && open) }
    LaunchedEffect(open) {
        if (open) {
            wasOpen = true
            progress.animateTo(1f, AuraDockMotion.tween(AuraDockMotion.EditEnter, AuraDockMotion.EasingStandBy))
        } else if (wasOpen) {
            progress.animateTo(0f, AuraDockMotion.tween(AuraDockMotion.EditExit, AuraDockMotion.EasingStandBy))
            wasOpen = false
            latestClosed()
        }
    }
    return progress
}

/**
 * The dock as edit mode sees it (drawn by [com.auradock.dock.DockScreen], inside the burn-in drift): while [open], the face scales to
 * [AuraDockMotion.EditScale] into a centred card with [AuraDockMotion.PageCornerMax] corners, and the ground behind it lifts from black to
 * the raised surface. Leaving reverses it, faster. Scale, corners and the ground are `graphicsLayer` and draw-phase reads: no recomposition.
 */
@Composable
fun DockEditFrame(open: () -> Boolean, modifier: Modifier = Modifier, startSettled: Boolean = false, content: @Composable () -> Unit) {
    // [open] is read here, in the frame's own scope, so opening edit mode recomposes the frame and not the dock inside it.
    val progress = rememberEditProgress(open(), startSettled)
    Box(modifier.drawBehind { drawRect(AuraDockColors.SurfaceRaised, alpha = progress.value) }) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = progress.value
                    val scale = lerp(1f, AuraDockMotion.EditScale, p)
                    scaleX = scale
                    scaleY = scale
                    // The shape is drawn before the scale, so the radius is divided by it to look PageCornerMax on screen.
                    shape = RoundedCornerShape(AuraDockMotion.PageCornerMax.toPx() * p / scale)
                    clip = p > 0f
                }
        ) { content() }
    }
}

/**
 * Edit mode's controls (stateless), drawn by the dock's owner on top of the dock and outside its burn-in drift: the template's name above
 * the card; below it, Bold's colour dots (MOTION_STUDY §6) and the actions row (Exit dock, Undo focus or Edit widgets when offered, and
 * Done). The labels fade in during the last third of the entry and the dots also slide up into place.
 *
 * Contract: [onAction] for an action pill (it closes edit mode; the action runs when it has gone), [onDone] for Done and for a tap anywhere
 * that is not a control (the card included), [onTouched] for any touch (watched, never consumed), [onGone] once the leave animation has
 * ended. [palette] null hides the dots (previews, tests).
 */
@Composable
fun DockEditOverlay(
    state: DockMenuState,
    onAction: (DockMenuAction) -> Unit,
    onDone: () -> Unit,
    onTouched: () -> Unit,
    onGone: () -> Unit,
    modifier: Modifier = Modifier,
    palette: BoldPalette? = null,
    onPickPalette: (BoldPalette) -> Unit = {},
    startSettled: Boolean = false
) {
    var composed by remember { mutableStateOf(startSettled && state.open) }
    if (state.open) composed = true
    val progress = rememberEditProgress(state.open, startSettled) { composed = false; onGone() }
    if (!composed) return
    val open by rememberUpdatedState(state.open)
    val latestTouched by rememberUpdatedState(onTouched)
    // The labels come in last: 0 until two thirds of the way, then up to 1.
    val labels = { ((progress.value - LABELS_FROM) / (1f - LABELS_FROM)).coerceIn(0f, 1f) }
    val band = (1f - AuraDockMotion.EditScale) / 2f

    Column(
        modifier
            .fillMaxSize()
            // Any touch restarts the idle time. Watched first, never consumed.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.any { it.changedToDown() }) latestTouched()
                    }
                }
            }
            // A tap that is not on a control (the card included) closes edit mode, like Done.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (open) onDone() }
    ) {
        Box(Modifier.fillMaxWidth().weight(band), contentAlignment = Alignment.Center) {
            Text(
                text = state.template.label,
                style = AuraDockTypography.CardTitle,
                color = AuraDockColors.DockText,
                modifier = Modifier.graphicsLayer { alpha = labels() }
            )
        }
        Spacer(Modifier.weight(AuraDockMotion.EditScale))
        Row(
            Modifier
                .fillMaxWidth()
                .weight(band)
                // Taps between the controls (and in the row's margins) stay here: they do not close edit mode.
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(horizontal = AuraDockSpacing.lg)
                .graphicsLayer {
                    val l = labels()
                    alpha = l
                    translationY = (1f - l) * size.height // the row slides up from the bottom edge as it fades in, over PickerIn (§6)
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.smd, Alignment.CenterHorizontally)
        ) {
            if (palette != null && state.template == DockTemplate.BOLD) {
                PaletteDots(current = palette, visible = true, onPick = { onTouched(); onPickPalette(it) })
                Spacer(Modifier.weight(1f))
            }
            state.actions.forEach { action ->
                DockMenuPill(text = action.label(), primary = action == DockMenuAction.EXIT, onClick = { onAction(action) })
            }
            DockMenuPill(text = "Done", primary = false, onClick = onDone)
        }
    }
}

/**
 * Labels and the colour dots come in during the last [AuraDockMotion.PickerIn] of the entry (§5: "the labels fade in at the end";
 * §6: the dots slide up with a fade in about 130 ms).
 */
private val LABELS_FROM = 1f - AuraDockMotion.PickerIn.toFloat() / AuraDockMotion.EditEnter

internal fun DockMenuAction.label(): String = when (this) {
    DockMenuAction.EXIT -> "Exit dock"
    DockMenuAction.UNDO_FOCUS -> "Undo focus"
    DockMenuAction.EDIT_WIDGETS -> "Edit widgets"
}

/**
 * A pill in edit mode's row: the style guide's small pill (36 dp) inside a 48 dp touch target, as wide as its label. [primary] is the
 * accent one (Exit dock); the rest are quiet.
 */
@Composable
fun DockMenuPill(text: String, primary: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(AuraDockSizes.touchTarget)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .height(AuraDockSizes.smallPill)
                .clip(RoundedCornerShape(AuraDockRadii.pill))
                .background(if (primary) AuraDockColors.Accent else AuraDockColors.QuietPill)
                .padding(horizontal = AuraDockSpacing.md),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = AuraDockTypography.SmallAction,
                color = if (primary) AuraDockColors.OnAccent else AuraDockColors.OnBackground,
                maxLines = 1
            )
        }
    }
}
