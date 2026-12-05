package com.auradock.dock.notify

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp
import com.auradock.data.NotificationArrival
import com.auradock.dock.split.LaunchPill
import com.auradock.dock.split.LaunchTarget
import com.auradock.ui.theme.AuraDockDockLayout
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockNotify
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * What the arrival layer shows: the pop-up ([current]) and the details view ([details]). The dock owns one and feeds it arrivals; the layer
 * reads it. At most one arrival shows: a newer one replaces it (and restarts its 4 s), so nothing queues up.
 */
@Stable
class ArrivalController {
    var current: NotificationArrival? by mutableStateOf(null)
        private set
    var details: NotificationArrival? by mutableStateOf(null)
        private set

    /** Bumped by each [show], so the 4 s start again for a newer arrival. */
    var token by mutableIntStateOf(0)
        private set

    fun show(arrival: NotificationArrival) {
        current = arrival
        token++
    }

    /** The pop-up shrinks into the strip. */
    fun collapse() { current = null }

    /** The pop-up (or the strip) opens the details view. The dock only calls this when message text is allowed. */
    fun openDetails(arrival: NotificationArrival) {
        current = null
        details = arrival
    }

    fun closeDetails() { details = null }

    /** Edit mode, the morning question or the timer took the screen: everything goes at once (the arrival still counts in the strip). */
    fun clear() {
        current = null
        details = null
    }
}

/** What the arrival layer can do outside itself. */
data class ArrivalActions(
    /** "Open" in the details view: fire the notification's own intent and leave the dock. */
    val onOpen: (NotificationArrival) -> Unit = {},
    /** A tap opened the details view (analytics only). */
    val onDetailsOpened: () -> Unit = {}
)

/**
 * The arrival layer (Build 6), drawn by the dock above everything but the call screen, inside the burn-in drift. A new notification's sender
 * pops up in the centre over a 70% black scrim; after 4 s it shrinks into the strip. A tap opens the details view when message text is
 * allowed, and otherwise just collapses it (iOS "Show previews: when unlocked" on a phone that never unlocks for strangers).
 */
@Composable
fun ArrivalLayer(
    controller: ArrivalController,
    showText: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    actions: ArrivalActions = ArrivalActions()
) {
    Box(modifier.fillMaxSize()) {
        ArrivalPopUp(controller, showText, accent, actions)
        ArrivalDetailsHost(controller, showText, accent, actions)
    }
}

@Composable
private fun ArrivalPopUp(controller: ArrivalController, showText: Boolean, accent: Color, actions: ArrivalActions) {
    val current = controller.current
    val visible = current != null
    var lastShown by remember { mutableStateOf<NotificationArrival?>(null) }
    if (current != null && lastShown != current) lastShown = current
    // 0 → 1: the pop. The collapse runs 0 → 1 too, toward the strip.
    val enter = remember { Animatable(0f) }
    val nameIn = remember { Animatable(0f) }
    val collapse = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            collapse.snapTo(0f)
            enter.snapTo(0f)
            nameIn.snapTo(0f)
            launch { enter.animateTo(1f, AuraDockMotion.pageSpring()) }
            delay(AuraDockNotify.NameDelayMs)
            nameIn.animateTo(1f, AuraDockMotion.pageSpring())
        } else if (lastShown != null) {
            if (controller.details == null) {
                collapse.animateTo(1f, AuraDockMotion.tween(AuraDockNotify.CollapseMs, AuraDockMotion.EasingStandBy))
            }
            lastShown = null
        }
    }
    // Shown for 4 s; a newer arrival bumps the token, which starts the 4 s again.
    LaunchedEffect(controller.token) {
        if (controller.current != null) {
            delay(AuraDockNotify.ShownMs)
            controller.collapse()
        }
    }
    val arrival = lastShown ?: return
    val tapShowText by rememberUpdatedState(showText)
    val tapped by rememberUpdatedState(arrival)
    var height by remember { mutableFloatStateOf(0f) }
    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { height = it.height.toFloat() }
            .drawBehind { drawRect(AuraDockNotify.Scrim, alpha = enter.value.coerceIn(0f, 1f) * (1f - collapse.value)) }
            .then(
                if (visible) Modifier.pointerInput(Unit) {
                    detectTapGestures {
                        if (tapShowText) {
                            controller.openDetails(tapped)
                            actions.onDetailsOpened()
                        } else {
                            controller.collapse()
                        }
                    }
                } else Modifier
            )
    ) {
        Crossfade(
            targetState = arrival,
            animationSpec = AuraDockMotion.tween(AuraDockNotify.SwapMs, AuraDockMotion.EasingStandBy),
            label = "arrival",
            modifier = Modifier.align(Alignment.Center).graphicsLayer {
                // The container transform: down to a dot at the strip's place, bottom centre.
                val c = collapse.value
                val s = lerp(1f, AuraDockNotify.CollapseScale, c)
                scaleX = s
                scaleY = s
                val stripCentre = (AuraDockDockLayout.stripVertical + AuraDockNotify.Chip / 2).toPx()
                translationY = c * (height / 2f - stripCentre)
                alpha = (1f - c).coerceIn(0f, 1f)
            }
        ) { shown ->
            ArrivalCard(shown, accent, enter = { enter.value }, nameIn = { nameIn.value })
        }
    }
}

/** The pop-up's content: the avatar with its badge, the sender, the app. The animations are read in the draw phase. */
@Composable
fun ArrivalCard(arrival: NotificationArrival, accent: Color, enter: () -> Float = { 1f }, nameIn: () -> Float = { 1f }) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = AuraDockNotify.DetailsInset)) {
        SenderAvatar(
            arrival.avatar, arrival.title, arrival.packageName, arrival.appName, accent,
            modifier = Modifier.graphicsLayer {
                val e = enter()
                val s = lerp(AuraDockNotify.AvatarScaleFrom, 1f, e)
                scaleX = s
                scaleY = s
                alpha = e.coerceIn(0f, 1f)
            }
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                val n = nameIn()
                translationY = (1f - n) * AuraDockNotify.NameRise.toPx()
                alpha = n.coerceIn(0f, 1f)
            }
        ) {
            NameAndApp(arrival)
        }
    }
}

@Composable
private fun NameAndApp(arrival: NotificationArrival) {
    Text(
        arrival.title, style = AuraDockNotify.NameStyle, color = AuraDockNotify.Name, maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = AuraDockNotify.NameTop)
    )
    Text(
        arrival.appName, style = AuraDockNotify.AppStyle, color = AuraDockNotify.App, maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = AuraDockNotify.AppTop)
    )
}

@Composable
private fun ArrivalDetailsHost(controller: ArrivalController, showText: Boolean, accent: Color, actions: ArrivalActions) {
    val details = controller.details
    var last by remember { mutableStateOf<NotificationArrival?>(null) }
    if (details != null && last != details) last = details
    val progress = remember { Animatable(0f) }
    LaunchedEffect(details != null) {
        if (details != null) {
            progress.animateTo(1f, AuraDockMotion.pageSpring())
        } else if (last != null) {
            progress.animateTo(0f, AuraDockMotion.tween(AuraDockMotion.EditExit, AuraDockMotion.EasingStandBy))
            last = null
        }
    }
    // Closes by itself after 10 s.
    LaunchedEffect(details?.key) {
        if (details != null) {
            delay(AuraDockNotify.DetailsShownMs)
            controller.closeDetails()
        }
    }
    // Message text turned off while it shows: it goes.
    LaunchedEffect(showText) { if (!showText) controller.closeDetails() }
    BackHandler(enabled = details != null) { controller.closeDetails() }
    val shown = last ?: return
    ArrivalDetails(
        arrival = shown,
        showText = showText,
        accent = accent,
        progress = { progress.value },
        onOpen = { controller.clear(); actions.onOpen(it) },
        onClose = controller::closeDetails
    )
}

/**
 * The details view: the arrival expands to the whole screen (a container transform from the avatar), with the avatar, the sender, the app
 * and the message text large (at most five lines). "Open" goes through the launch pill. A tap anywhere else closes it.
 */
@Composable
fun ArrivalDetails(
    arrival: NotificationArrival,
    showText: Boolean,
    accent: Color,
    onOpen: (NotificationArrival) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    progress: () -> Float = { 1f }
) {
    val icon = rememberAppIcon(arrival.packageName)
    val close by rememberUpdatedState(onClose)
    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = progress()
                val half = AuraDockNotify.Avatar.toPx() / 2f
                val cx = size.width / 2f
                val cy = size.height / 2f
                shape = GrowShape(
                    Rect(lerp(cx - half, 0f, p), lerp(cy - half, 0f, p), lerp(cx + half, size.width, p), lerp(cy + half, size.height, p)),
                    lerp(half, 0f, p.coerceIn(0f, 1f))
                )
                clip = true
            }
            .background(AuraDockNotify.DetailsGround)
            .pointerInput(Unit) { detectTapGestures { close() } }
    ) {
        BoxWithConstraints(
            Modifier.fillMaxSize().graphicsLayer {
                alpha = ((progress() - AuraDockNotify.DetailsFadeFrom) / (1f - AuraDockNotify.DetailsFadeFrom)).coerceIn(0f, 1f)
            },
            contentAlignment = Alignment.Center
        ) {
            val text = arrival.content.trim().takeIf { showText && it.isNotEmpty() }
            val pill: @Composable () -> Unit = {
                LaunchPill(
                    LaunchTarget(arrival.packageName, icon?.asAndroidBitmap()),
                    onOpen = { onOpen(arrival) },
                    onGone = {},
                    shownMs = null,
                    modifier = Modifier.padding(top = AuraDockNotify.DetailsPillTop)
                )
            }
            val whoWidth = maxWidth / 3
            if (maxWidth > maxHeight) {
                // Landscape (the usual dock): who on the left, what they said on the right.
                Row(
                    Modifier.padding(horizontal = AuraDockNotify.DetailsInset),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AuraDockNotify.DetailsGap)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(max = whoWidth)) {
                        SenderAvatar(arrival.avatar, arrival.title, arrival.packageName, arrival.appName, accent)
                        NameAndApp(arrival)
                    }
                    Column(Modifier.weight(1f, fill = false)) {
                        if (text != null) {
                            Text(
                                text, style = AuraDockNotify.BodyStyle, color = AuraDockNotify.Body,
                                maxLines = AuraDockNotify.DetailsMaxLines, overflow = TextOverflow.Ellipsis
                            )
                        }
                        pill()
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = AuraDockNotify.DetailsInset)) {
                    SenderAvatar(arrival.avatar, arrival.title, arrival.packageName, arrival.appName, accent)
                    NameAndApp(arrival)
                    if (text != null) {
                        Text(
                            text, style = AuraDockNotify.BodyStyle, color = AuraDockNotify.Body, textAlign = TextAlign.Center,
                            maxLines = AuraDockNotify.DetailsMaxLines, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = AuraDockNotify.DetailsTextTop)
                        )
                    }
                    pill()
                }
            }
        }
    }
}

/** The details view's outline while it grows from the avatar: set in the draw phase, so nothing recomposes as it moves. */
private data class GrowShape(val rect: Rect, val radius: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(rect, CornerRadius(radius)))
}
