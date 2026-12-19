package com.auradock.dock.menu

import androidx.annotation.StringRes
import com.auradock.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import com.auradock.dock.FaceAccents
import com.auradock.dock.live.TimerPresetsMinutes
import com.auradock.ui.components.AccentDots
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockLive
import com.auradock.ui.theme.AuraDockEdit
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockRadii
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockTypography
import com.auradock.ui.theme.AuraDockVoice
import com.auradock.ui.theme.BoldPalette
import com.auradock.ui.theme.dockCaps
import kotlinx.coroutines.flow.first

/**
 * Edit mode's progress, 0 (the dock as usual) to 1 (edit mode at rest): in on [AuraDockMotion.editSpring] (critically damped, ~270 ms),
 * out over [AuraDockMotion.EditExit] on [AuraDockMotion.EasingStandBy] (MOTION_STUDY §5, STANDBY_BUILDS Build 1). The frame and the overlay
 * each run one, started by the same [open], so they move together. [onSettledClosed] is called when a close has finished.
 */
@Composable
private fun rememberEditProgress(open: Boolean, startSettled: Boolean = false, onSettledClosed: () -> Unit = {}): Animatable<Float, AnimationVector1D> {
    val progress = remember { Animatable(if (startSettled && open) 1f else 0f) }
    val latestClosed by rememberUpdatedState(onSettledClosed)
    var wasOpen by remember { mutableStateOf(startSettled && open) }
    LaunchedEffect(open) {
        if (open) {
            wasOpen = true
            progress.animateTo(1f, AuraDockMotion.editSpring())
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
 * [AuraDockMotion.EditScale] into a centred card with [AuraDockEdit.CardCorner] corners, and the ground behind it lifts from black to
 * [AuraDockColors.EditSurface]. Leaving reverses it, faster. Scale, corners and the ground are `graphicsLayer` and draw-phase reads: no
 * recomposition.
 */
@Composable
fun DockEditFrame(open: () -> Boolean, modifier: Modifier = Modifier, startSettled: Boolean = false, content: @Composable () -> Unit) {
    // [open] is read here, in the frame's own scope, so opening edit mode recomposes the frame and not the dock inside it.
    val progress = rememberEditProgress(open(), startSettled)
    Box(modifier.drawBehind { drawRect(AuraDockColors.EditSurface, alpha = progress.value) }) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = progress.value
                    val scale = lerp(1f, AuraDockMotion.EditScale, p)
                    scaleX = scale
                    scaleY = scale
                    // The shape is drawn before the scale, so the radius is divided by it to look CardCorner on screen.
                    shape = RoundedCornerShape(AuraDockEdit.CardCorner.toPx() * p / scale)
                    clip = p > 0f
                }
        ) { content() }
    }
}

/**
 * Edit mode's controls (stateless), drawn by the dock's owner on top of the dock and outside its burn-in drift (STANDBY_BUILDS Build 1):
 * - **Cancel** and **Done** pills in the top corners, and the face's name in caps between them, above the card;
 * - under the card, the actions as small text buttons: Start or End focus (by what is on) and Edit widgets (on the Widgets page).
 *   0.5.0: the colour dots are gone (colours are picked on the Templates page), and Exit dock and Timer moved to [DockControls], the small group a tap on the dock shows.
 *
 * Motion: the name, pills and actions fade in over the last 30% of the entry ([AuraDockMotion.EditLabelsFrom]). All of it in `graphicsLayer` reads.
 *
 * Contract: [onAction] for an action (it closes edit mode; the action runs when it has gone); [onDone] closes and keeps everything: Done,
 * Cancel, and a tap anywhere that is not a control (the card included). The mic button (Build 8) shows when [DockMenuState.voice] and [onVoice] is set; it reports
 * through [onVoice] (the controller closes edit mode and opens the assistant once it has gone). [onTouched] for any touch (watched, never consumed), [onGone] once the leave
 * animation has ended.
 */
@Composable
fun DockEditOverlay(
    state: DockMenuState,
    onAction: (DockMenuAction) -> Unit,
    onDone: () -> Unit,
    onTouched: () -> Unit,
    onGone: () -> Unit,
    modifier: Modifier = Modifier,
    startSettled: Boolean = false,
    onVoice: (() -> Unit)? = null
) {
    var composed by remember { mutableStateOf(startSettled && state.open) }
    if (state.open) composed = true
    val progress = rememberEditProgress(state.open, startSettled) { composed = false; onGone() }
    if (!composed) return
    val open by rememberUpdatedState(state.open)
    val latestTouched by rememberUpdatedState(onTouched)
    // The labels come in last: 0 until EditLabelsFrom of the way, then up to 1 (they follow the card's position, not time).
    val labels = { ((progress.value - AuraDockMotion.EditLabelsFrom) / (1f - AuraDockMotion.EditLabelsFrom)).coerceIn(0f, 1f) }
    val cancel = { if (open) onDone() }

    BoxWithConstraints(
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
        // The card is EditScale of the height, centred: a band of this height above and below it.
        val band = maxHeight * ((1f - AuraDockMotion.EditScale) / 2f)
        val rowsHeight = AuraDockEdit.ActionHeight
        // Just under the card, or higher on a short screen so the actions are never cut off.
        val rowsTop = minOf(maxHeight - band + AuraDockEdit.RowsGap, maxHeight - rowsHeight)

        Box(
            Modifier
                .fillMaxWidth()
                .height(band)
                .padding(horizontal = AuraDockEdit.CornerInset)
                .graphicsLayer { alpha = labels() }
        ) {
            EditPill(text = "Cancel", onClick = cancel, modifier = Modifier.align(Alignment.CenterStart))
            Text(
                text = dockCaps(if (state.photos) PHOTOS_LABEL else state.template.label),
                style = AuraDockTypography.EditFaceName,
                color = AuraDockColors.EditText,
                maxLines = 1,
                modifier = Modifier.align(Alignment.Center)
            )
            // The mic (Build 8) sits just left of Done, only when the phone has an assistant ([DockMenuState.voice]) and the owner handles it.
            Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.xs)) {
                if (state.voice && onVoice != null) EditMic(onClick = { if (open) onVoice() })
                EditPill(text = "Done", onClick = { if (open) onDone() })
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .offset(y = rowsTop)
                .height(maxHeight - rowsTop)
                // Taps between the controls (and anywhere under the card) stay here: they do not close edit mode.
                .pointerInput(Unit) { detectTapGestures { } },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                Modifier.height(AuraDockEdit.ActionHeight).graphicsLayer { alpha = labels() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AuraDockEdit.ActionGap)
            ) {
                state.actions.forEach { action -> EditAction(text = stringResource(action.labelRes()), onClick = { onAction(action) }) }
            }
        }
    }
}

@StringRes
internal fun DockMenuAction.labelRes(): Int = when (this) {
    DockMenuAction.EXIT -> R.string.dock_action_exit
    DockMenuAction.START_FOCUS -> R.string.dock_action_start_focus
    DockMenuAction.UNDO_FOCUS -> R.string.dock_end_focus
    DockMenuAction.EDIT_WIDGETS -> R.string.dock_action_edit_widgets
}

/** Cancel or Done: a fully round [AuraDockSizes.smallPill] pill in [AuraDockColors.EditPill] with near-white text, in a 48 dp touch target. */
@Composable
private fun EditPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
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
                .background(AuraDockColors.EditPill)
                .padding(horizontal = AuraDockSpacing.md),
            contentAlignment = Alignment.Center
        ) {
            Text(text = text, style = AuraDockTypography.EditPill, color = AuraDockColors.EditText, maxLines = 1)
        }
    }
}

/** The mic: a round [AuraDockSizes.smallPill] button in [AuraDockColors.EditPill] with a near-white mic, in a 48 dp touch target. Opens the phone's assistant. */
@Composable
private fun EditMic(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(AuraDockSizes.touchTarget)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(AuraDockSizes.smallPill).clip(CircleShape).background(AuraDockColors.EditPill),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Mic, contentDescription = VOICE_BUTTON_DESCRIPTION, tint = AuraDockColors.EditText, modifier = Modifier.size(AuraDockVoice.MicIcon))
        }
    }
}

/** The mic button's accessibility label (tests find it by this). */
const val VOICE_BUTTON_DESCRIPTION = "Ask the assistant"

/** An action under the card: small text, no fill, [AuraDockEdit.ActionHeight] high. */
@Composable
private fun EditAction(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(AuraDockEdit.ActionHeight)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = AuraDockSpacing.xs),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, style = AuraDockTypography.EditAction, color = AuraDockColors.EditAction, maxLines = 1)
    }
}

/** Edit mode's title on the Photos page. */
private const val PHOTOS_LABEL = "Photos"
