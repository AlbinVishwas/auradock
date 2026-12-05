package com.auradock.dock.notify

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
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
import com.auradock.data.IncomingCall
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockNotify
import kotlinx.coroutines.launch

/** What the call screen does outside itself. */
data class CallActions(
    val onAnswer: (IncomingCall) -> Unit = {},
    val onDecline: (IncomingCall) -> Unit = {},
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
                onAnswer = { handledKey = shown.key; actions.onAnswer(shown) },
                onDecline = { handledKey = shown.key; actions.onDecline(shown) },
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
 * The call screen: a warm full-screen gradient from the caller's photo (or the face's accent), the round photo on the left at 40% of the
 * height with a slow breathing ring, then the small subtitle, the caller's name huge, and round Decline and Answer buttons. It comes in
 * over 300 ms (the gradient fades in, the photo scales from 0.9). A swipe up follows the finger and minimises it past a fifth of the height.
 */
@Composable
fun IncomingCallScreen(
    call: IncomingCall,
    accent: Color,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier,
    onMinimise: () -> Unit = {},
    appear: () -> Float = { 1f }
) {
    val gradient = remember(call.photo, accent) { call.photo?.let { runCatching { photoGradient(it) }.getOrNull() } ?: accentGradient(accent) }
    val top by animateColorAsState(gradient.top, AuraDockMotion.tween(AuraDockNotify.GradientFollowMs), label = "callTop")
    val bottom by animateColorAsState(gradient.bottom, AuraDockMotion.tween(AuraDockNotify.GradientFollowMs), label = "callBottom")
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
            .drawBehind {
                drawRect(Brush.linearGradient(listOf(top, bottom)))
                drawRect(AuraDockNotify.CallScrim)
            }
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
        val photo: @Composable () -> Unit = {
            CallPhoto(call, accent, photoSize, appear = appear, ring = { ring.value })
        }
        if (landscape) {
            Row(
                Modifier.fillMaxSize().padding(top = maxHeight * AuraDockNotify.CallTopClearShare).padding(horizontal = AuraDockNotify.CallInset),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AuraDockNotify.CallGap)
            ) {
                photo()
                Column(Modifier.weight(1f)) { CallText(call, TextAlign.Start, onAnswer, onDecline) }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(top = maxHeight * AuraDockNotify.CallTopClearShare).padding(horizontal = AuraDockNotify.CallInset),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                photo()
                Column(Modifier.padding(top = AuraDockNotify.CallGap), horizontalAlignment = Alignment.CenterHorizontally) {
                    CallText(call, TextAlign.Center, onAnswer, onDecline)
                }
            }
        }
    }
}

@Composable
private fun CallPhoto(call: IncomingCall, accent: Color, size: Dp, appear: () -> Float, ring: () -> Float) {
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
            call.photo, call.callerName, accent, size, AuraDockNotify.CallInitialStyle,
            modifier = Modifier.graphicsLayer {
                val s = lerp(AuraDockNotify.CallPhotoFrom, 1f, appear().coerceIn(0f, 1f))
                scaleX = s
                scaleY = s
            }
        )
    }
}

@Composable
private fun CallText(call: IncomingCall, align: TextAlign, onAnswer: () -> Unit, onDecline: () -> Unit) {
    Text(call.subtitle, style = AuraDockNotify.CallSubtitleStyle, color = AuraDockNotify.CallSubtitle, maxLines = 1, textAlign = align)
    Text(
        call.callerName, style = AuraDockNotify.CallNameStyle, color = AuraDockNotify.CallName, maxLines = 2,
        overflow = TextOverflow.Ellipsis, textAlign = align, modifier = Modifier.padding(top = AuraDockNotify.CallTextGap)
    )
    Row(Modifier.padding(top = AuraDockNotify.CallButtonsTop), horizontalArrangement = Arrangement.spacedBy(AuraDockNotify.CallButtonGap)) {
        CallButton(AuraDockNotify.Decline, Icons.Rounded.CallEnd, "Decline", onDecline)
        CallButton(AuraDockNotify.Answer, Icons.Rounded.Call, "Answer", onAnswer)
    }
}

@Composable
private fun CallButton(colour: Color, icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(AuraDockNotify.CallButton)
            .clip(CircleShape)
            .background(colour)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = AuraDockNotify.CallGlyph, modifier = Modifier.size(AuraDockNotify.CallButtonGlyph))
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
