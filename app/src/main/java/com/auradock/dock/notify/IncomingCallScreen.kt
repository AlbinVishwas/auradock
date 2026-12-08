package com.auradock.dock.notify

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.util.lerp
import com.auradock.data.DEFAULT_CALL_SUBTITLE
import com.auradock.data.IncomingCall
import com.auradock.data.formatCallTime
import kotlinx.coroutines.delay
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockNotify
import kotlinx.coroutines.launch

/** What the call screen does outside itself. */
data class CallActions(
    val onAnswer: (IncomingCall) -> Unit = {},
    val onDecline: (IncomingCall) -> Unit = {},
    val onHangUp: (IncomingCall) -> Unit = {},
    val onMute: (IncomingCall) -> Unit = {},
    val onSpeaker: (IncomingCall) -> Unit = {},
    /** The call screen appeared for a new call (analytics only). */
    val onShown: (IncomingCall) -> Unit = {}
)

/**
 * The incoming call layer (Build 6), drawn by the dock above everything, the arrival included. While the phone rings it fills the screen;
 * a swipe up (or Back) minimises it to a pill at the top centre with the caller's name, and a tap on the pill brings it back. It goes when
 * the call notification goes or stops ringing, or at once after Answer or Decline.
 */
@Composable
fun IncomingCallLayer(call: IncomingCall?, accent: Color, modifier: Modifier = Modifier, actions: CallActions = CallActions()) {
    var handledKey by remember { mutableStateOf<String?>(null) }
    // The phone app reuses one notification key for every call, so a declined key is forgotten once the call is gone.
    LaunchedEffect(call == null) { if (call == null) handledKey = null }
    val live = call?.takeIf { it.key != handledKey }
    var last by remember { mutableStateOf<IncomingCall?>(null) }
    if (live != null && last != live) last = live
    var minimised by remember { mutableStateOf(false) }
    val appear = remember { Animatable(0f) }
    val shownAction by rememberUpdatedState(actions.onShown)
    LaunchedEffect(live?.key) {
        if (live != null) {
            minimised = false
            shownAction(live)
            appear.snapTo(0f)
            appear.animateTo(1f, AuraDockMotion.tween(AuraDockNotify.CallInMs, AuraDockMotion.EasingStandBy))
        } else if (last != null) {
            appear.animateTo(0f, AuraDockMotion.tween(AuraDockNotify.CallInMs, AuraDockMotion.EasingStandBy))
            last = null
        }
    }
    BackHandler(enabled = live != null && !minimised) { minimised = true }
    val shown = last ?: return
    Box(modifier.fillMaxSize()) {
        if (!minimised) {
            IncomingCallScreen(
                call = shown,
                accent = accent,
                // Answer keeps the screen: the same call carries on as an ongoing call with its own buttons.
                onAnswer = { actions.onAnswer(shown) },
                onDecline = { handledKey = shown.key; actions.onDecline(shown) },
                onHangUp = { handledKey = shown.key; actions.onHangUp(shown) },
                onMute = { actions.onMute(shown) },
                onSpeaker = { actions.onSpeaker(shown) },
                onMinimise = { minimised = true },
                appear = { appear.value }
            )
        } else {
            CallPill(
                shown.callerName,
                onClick = { minimised = false },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = AuraDockNotify.CallPillTop)
                    .graphicsLayer { alpha = appear.value }
            )
        }
    }
}

/**
 * The call screen (0.4.8): pure black, like StandBy's. The caller's photo is a large circle on the left (their initial on a deep blue circle
 * without one) with a slow breathing ring; on the right the name very large (up to two lines) and, under it in secondary text, what the phone
 * app wrote ("Mobile", the number) unless that is only the default "Incoming call". Round Decline and Answer buttons sit in a row at the
 * bottom. It comes in over 300 ms. A swipe up follows the finger and minimises it past a fifth of the height. The top is kept clear for the
 * phone app's own call banner.
 */
@Composable
fun IncomingCallScreen(
    call: IncomingCall,
    accent: Color,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier,
    onHangUp: () -> Unit = {},
    onMute: () -> Unit = {},
    onSpeaker: () -> Unit = {},
    onMinimise: () -> Unit = {},
    appear: () -> Float = { 1f }
) {
    val drag = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val minimise by rememberUpdatedState(onMinimise)
    val ring = rememberInfiniteTransition(label = "callRing").animateFloat(
        initialValue = 1f,
        targetValue = AuraDockNotify.RingScale,
        animationSpec = infiniteRepeatable(
            AuraDockMotion.tween(AuraDockNotify.RingCycleMs / 2, AuraDockMotion.EasingStandBy), RepeatMode.Reverse
        ),
        label = "callRingScale"
    )
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = drag.value
                // Opacity follows the finger, not time.
                val away = if (size.height > 0f) -drag.value / size.height else 0f
                alpha = appear().coerceIn(0f, 1f) * (1f - away * 2f).coerceIn(0f, 1f)
            }
            .background(AuraDockNotify.CallGround)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (-drag.value > size.height * AuraDockNotify.MinimiseShare) {
                            minimise()
                            scope.launch { drag.snapTo(0f) }
                        } else {
                            scope.launch { drag.animateTo(0f, AuraDockMotion.pageSpring()) }
                        }
                    },
                    onDragCancel = { scope.launch { drag.animateTo(0f, AuraDockMotion.pageSpring()) } },
                    onVerticalDrag = { change, dy ->
                        change.consume()
                        scope.launch { drag.snapTo((drag.value + dy).coerceAtMost(0f)) }
                    }
                )
            }
    ) {
        val landscape = maxWidth > maxHeight
        val photoSize = if (landscape) maxHeight * AuraDockNotify.CallPhotoShare else min(maxHeight * AuraDockNotify.CallPhotoShare, maxWidth / 2)
        // On a call the subtitle is the running time; ringing it is what the phone app wrote, unless that is only "Incoming call".
        var seconds by remember(call.key) { mutableStateOf(0L) }
        LaunchedEffect(call.key, call.ongoing) {
            seconds = 0L
            while (call.ongoing) { delay(1000); seconds++ }
        }
        val subtitle = if (call.ongoing) formatCallTime(seconds) else call.subtitle.takeIf { it != DEFAULT_CALL_SUBTITLE }
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = maxHeight * AuraDockNotify.CallTopClearShare)
                .padding(horizontal = AuraDockNotify.CallInset)
                .padding(bottom = AuraDockNotify.CallButtonsBottom),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (landscape) {
                Row(
                    Modifier.weight(1f).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AuraDockNotify.CallGap)
                ) {
                    CallPhoto(call, photoSize, appear = appear, ring = { ring.value })
                    Column(Modifier.weight(1f)) { CallText(call.callerName, subtitle, TextAlign.Start) }
                }
            } else {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    CallPhoto(call, photoSize, appear = appear, ring = { ring.value })
                    Column(Modifier.padding(top = AuraDockNotify.CallGap), horizontalAlignment = Alignment.CenterHorizontally) {
                        CallText(call.callerName, subtitle, TextAlign.Center)
                    }
                }
            }
            if (call.ongoing) {
                // Only the buttons the phone app's own call notification offers; a toggle answers at once, then follows the phone app.
                var mutedLocal by remember(call.key) { mutableStateOf(false) }
                var speakerLocal by remember(call.key) { mutableStateOf(false) }
                val muted = call.muted ?: mutedLocal
                Row(Modifier.padding(top = AuraDockNotify.CallButtonsTop), horizontalArrangement = Arrangement.spacedBy(AuraDockNotify.CallButtonGap)) {
                    if (call.mute != null) {
                        CallButton(
                            if (muted) AuraDockNotify.InCallButtonOn else AuraDockNotify.InCallButton,
                            if (muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            if (muted) "Unmute" else "Mute",
                            { mutedLocal = !muted; onMute() },
                            glyph = if (muted) AuraDockNotify.InCallGlyphOn else AuraDockNotify.InCallGlyph
                        )
                    }
                    if (call.speaker != null) {
                        CallButton(
                            if (speakerLocal) AuraDockNotify.InCallButtonOn else AuraDockNotify.InCallButton,
                            Icons.Rounded.VolumeUp,
                            "Speaker",
                            { speakerLocal = !speakerLocal; onSpeaker() },
                            glyph = if (speakerLocal) AuraDockNotify.InCallGlyphOn else AuraDockNotify.InCallGlyph
                        )
                    }
                    if (call.hangUp != null) CallButton(AuraDockNotify.Decline, Icons.Rounded.CallEnd, "End call", onHangUp)
                }
            } else {
                Row(Modifier.padding(top = AuraDockNotify.CallButtonsTop), horizontalArrangement = Arrangement.spacedBy(AuraDockNotify.CallButtonGap)) {
                    CallButton(AuraDockNotify.Decline, Icons.Rounded.CallEnd, "Decline", onDecline)
                    CallButton(AuraDockNotify.Answer, Icons.Rounded.Call, "Answer", onAnswer)
                }
            }
        }
    }
}

@Composable
private fun CallPhoto(call: IncomingCall, size: Dp, appear: () -> Float, ring: () -> Float) {
    Box(contentAlignment = Alignment.Center) {
        // The breathing ring: a scale in the draw phase, so ringing never recomposes.
        Box(
            Modifier
                .size(size + AuraDockNotify.CallRingGap * 2)
                .graphicsLayer {
                    val s = ring()
                    scaleX = s
                    scaleY = s
                }
                .border(AuraDockNotify.CallRingWidth, AuraDockNotify.CallRing, CircleShape)
        )
        PersonCircle(
            call.photo, call.callerName, AuraDockNotify.CallInitialCircle, size, AuraDockNotify.CallInitialStyle,
            modifier = Modifier.graphicsLayer {
                val s = lerp(AuraDockNotify.CallPhotoFrom, 1f, appear().coerceIn(0f, 1f))
                scaleX = s
                scaleY = s
            }
        )
    }
}

@Composable
private fun CallText(name: String, subtitle: String?, align: TextAlign) {
    Text(
        name, style = AuraDockNotify.CallNameStyle, color = AuraDockNotify.CallName, maxLines = 2,
        overflow = TextOverflow.Ellipsis, textAlign = align, modifier = Modifier.fillMaxWidth()
    )
    if (subtitle != null) {
        Text(
            subtitle, style = AuraDockNotify.CallSubtitleStyle, color = AuraDockNotify.CallSubtitle, maxLines = 1,
            overflow = TextOverflow.Ellipsis, textAlign = align, modifier = Modifier.fillMaxWidth().padding(top = AuraDockNotify.CallTextGap)
        )
    }
}

@Composable
private fun CallButton(colour: Color, icon: ImageVector, label: String, onClick: () -> Unit, glyph: Color = AuraDockNotify.CallGlyph) {
    Box(
        Modifier
            .size(AuraDockNotify.CallButton)
            .clip(CircleShape)
            .background(colour)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = glyph, modifier = Modifier.size(AuraDockNotify.CallButtonGlyph))
    }
}

/** The minimised call: a pill at the top centre with a green dot and the caller's name. A tap brings the call screen back. */
@Composable
fun CallPill(callerName: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .height(AuraDockNotify.CallPillHeight)
            .clip(CircleShape)
            .background(AuraDockNotify.CallPillSurface)
            .clickable(role = Role.Button, onClickLabel = "Show call", onClick = onClick)
            .semantics { contentDescription = "Show call" }
            .padding(horizontal = AuraDockNotify.CallPillPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AuraDockNotify.CallPillGap)
    ) {
        Box(Modifier.size(AuraDockNotify.CallPillDot).clip(CircleShape).background(AuraDockNotify.Answer))
        Text(
            callerName, style = AuraDockNotify.CallPillStyle, color = AuraDockNotify.CallPillText, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = AuraDockNotify.CallPillMaxText)
        )
    }
}
