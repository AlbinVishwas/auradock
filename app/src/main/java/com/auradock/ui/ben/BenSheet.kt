package com.auradock.ui.ben

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.auradock.R
import com.auradock.ben.BenCard
import com.auradock.dock.night.nightRedMode
import com.auradock.ben.BenText
import com.auradock.ben.BenUiState
import com.auradock.ui.components.Chip
import com.auradock.ui.components.GlassSheet
import com.auradock.ui.components.GlassTextField
import com.auradock.ui.components.PrimaryButton
import com.auradock.ui.components.SecondaryButton
import com.auradock.ui.components.glass
import com.auradock.ui.theme.AuraDockBen
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockSizes
import com.auradock.ui.theme.AuraDockSpacing
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiType

/** What the sheet can ask of Ben's controller. */
data class BenActions(
    val onAsk: (String) -> Unit = {},
    val onMic: () -> Unit = {},
    val onConfirm: () -> Unit = {},
    val onCancelCard: () -> Unit = {},
    val onChoose: (Long) -> Unit = {},
    val onUndo: () -> Unit = {},
    val onClose: () -> Unit = {}
)

/**
 * Ben's glass sheet (0.5.0): the same sheet as the quick timer, on Home and on the dock. A header with the avatar, Ben's one line, a card when
 * something needs a tap (confirm, choose, undo, allow), and the text field with a mic and a send button. Stateless: [BenController] feeds it.
 * [onTouched] reports any touch, so the dock can keep its own timers calm while it is used.
 */
@Composable
fun BenSheet(state: BenUiState, actions: BenActions, modifier: Modifier = Modifier, maxWidth: Dp = Dp.Unspecified) {
    var text by remember { mutableStateOf("") }
    fun send() {
        val said = text.trim()
        if (said.isNotEmpty() && !state.busy) { actions.onAsk(said); text = "" }
    }
    GlassSheet(onDismiss = actions.onClose, maxWidth = maxWidth) {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AuraDockBen.Gap)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.md), modifier = Modifier.padding(top = AuraDockSpacing.xs)) {
                BenAvatar(listening = state.listening, size = AuraDockBen.Avatar)
                Text(text = stringResource(R.string.ben_title), style = AuraDockUiType.Title, color = AuraDockUi.TextPrimary)
            }
            state.heard?.let { Text(text = it, style = AuraDockUiType.Body, color = AuraDockUi.TextTertiary, maxLines = 2, overflow = TextOverflow.Ellipsis) }
            BenLine(state)
            state.card?.let { BenCardView(it, actions) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm)) {
                Box(Modifier.weight(1f)) { GlassTextField(value = text, onValueChange = { text = it }, hint = stringResource(R.string.ben_hint), onDone = ::send) }
                if (state.micAvailable) {
                    InputButton(
                        label = stringResource(if (state.listening) R.string.ben_mic_stop else R.string.ben_mic),
                        onClick = actions.onMic,
                        on = state.listening
                    ) { Icon(if (state.listening) Icons.Rounded.Stop else Icons.Rounded.Mic, null, tint = if (state.listening) AuraDockUi.OnAccent else AuraDockUi.TextPrimary, modifier = Modifier.size(AuraDockSizes.iconSmall)) }
                }
                InputButton(label = stringResource(R.string.ben_send), onClick = ::send, on = false) {
                    Icon(Icons.Rounded.ArrowUpward, null, tint = if (text.isBlank() || state.busy) AuraDockUi.TextTertiary else AuraDockUi.TextPrimary, modifier = Modifier.size(AuraDockSizes.iconSmall))
                }
            }
        }
    }
}

/** Ben's line: what he is doing, or what he said, or (before anything) what he can do. */
@Composable
private fun BenLine(state: BenUiState) {
    val (text, color) = when {
        state.listening -> stringResource(R.string.ben_listening) to AuraDockUi.TextSecondary
        state.busy -> stringResource(R.string.ben_thinking) to AuraDockUi.TextSecondary
        state.reply != null -> state.reply.asString() to AuraDockUi.TextPrimary
        state.card != null -> return
        else -> stringResource(R.string.ben_intro) to AuraDockUi.TextSecondary
    }
    Text(text = text, style = AuraDockUiType.Body, color = color, maxLines = AuraDockBen.ReplyMaxLines, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BenCardView(card: BenCard, actions: BenActions) {
    Column(
        Modifier.fillMaxWidth().glass(androidx.compose.foundation.shape.RoundedCornerShape(com.auradock.ui.theme.AuraDockRadii.card)).padding(AuraDockSpacing.md),
        verticalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm)
    ) {
        when (card) {
            is BenCard.Confirm -> {
                Text(card.question.asString(), style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    SecondaryButton(stringResource(R.string.ben_cancel), actions.onCancelCard)
                    PrimaryButton(card.confirm.asString(), actions.onConfirm)
                }
            }
            is BenCard.Allow -> {
                Text(card.question.asString(), style = AuraDockUiType.Body, color = AuraDockUi.TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    SecondaryButton(stringResource(R.string.call_permission_not_now), actions.onCancelCard)
                    PrimaryButton(card.allow.asString(), actions.onConfirm)
                }
            }
            is BenCard.Choose -> {
                Text(card.question.asString(), style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AuraDockSpacing.sm)) {
                    card.options.forEach { Chip(label = it.label, selected = false, onClick = { actions.onChoose(it.id) }) }
                }
            }
            is BenCard.Undo -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(card.message.asString(), style = AuraDockUiType.CardTitle, color = AuraDockUi.TextPrimary, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                SecondaryButton(stringResource(R.string.ben_undo), actions.onUndo)
            }
        }
    }
}

@Composable
private fun InputButton(label: String, onClick: () -> Unit, on: Boolean, icon: @Composable () -> Unit) {
    Box(
        Modifier.size(AuraDockBen.InputButton)
            .clip(CircleShape)
            .then(if (on) Modifier.background(AuraDockUi.Accent) else Modifier.glass(CircleShape))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) { icon() }
}

/**
 * Ben's face, for now a placeholder: a blue gradient circle that swells slowly while he listens and sits still otherwise. It is **the one composable to
 * swap** when there is a real avatar: everything else only calls `BenAvatar(listening, size)`. The swell is a smooth tween read in the draw phase (no
 * bounce, no recomposition per frame).
 */
@Composable
fun BenAvatar(listening: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val pulse = if (listening) {
        rememberInfiniteTransition(label = "benAvatar").animateFloat(
            initialValue = 1f,
            targetValue = AuraDockBen.PulseScale,
            animationSpec = infiniteRepeatable(tween(AuraDockMotion.BenPulse, easing = AuraDockMotion.EasingStandBy), RepeatMode.Reverse),
            label = "benPulse"
        ).value
    } else 1f
    val description = stringResource(R.string.ben_avatar)
    Box(modifier.size(size).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(size)
                .graphicsLayer { scaleX = pulse; scaleY = pulse }
                .drawBehind { if (listening) drawCircle(AuraDockUi.AccentLight.copy(alpha = AuraDockBen.HaloAlpha), radius = this.size.minDimension / 2f * 1.35f) }
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(AuraDockUi.Blue300, AuraDockUi.Blue600, AuraDockUi.Blue800)))
        )
    }
}

@Composable
internal fun BenText.asString(): String = when {
    literal != null -> literal
    res != null -> stringResource(res, *args.toTypedArray())
    else -> ""
}

/**
 * Ben's sheet where a screen shows it (Home, the dock in the app, the screensaver): drawn only while Ben is open, last in a Box that fills the
 * screen. [nightRed] puts it in the dock's red at night, like the other dock sheets.
 */
@Composable
fun BenLayer(ben: com.auradock.ben.BenController, maxWidth: Dp = Dp.Unspecified, nightRed: Boolean = false) {
    val state by ben.state.collectAsState()
    if (!state.open) return
    val actions = remember(ben) {
        BenActions(
            onAsk = ben::ask, onMic = ben::onMic, onConfirm = ben::confirm, onCancelCard = ben::dismissCard,
            onChoose = ben::choose, onUndo = ben::undo, onClose = ben::close
        )
    }
    Box(Modifier.fillMaxSize().then(if (nightRed) Modifier.nightRedMode(true) else Modifier)) { BenSheet(state, actions, maxWidth = maxWidth) }
}
