package com.auradock.dock.live

import com.auradock.R
import androidx.compose.ui.res.stringResource
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.auradock.dock.DockData
import com.auradock.dock.split.MediaControls
import com.auradock.dock.split.NowPlayingState
import com.auradock.ui.theme.AuraDockLive
import com.auradock.ui.theme.AuraDockMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What the layer needs from the dock, as plain values: the track (null: nothing), when the focus session began on the hub's clock (null: none), and the setting. */
data class LiveInputs(val nowPlaying: NowPlayingState?, val sessionStartElapsed: Long?, val autoOpenMusic: Boolean)

/**
 * The live activity layer, drawn by [com.auradock.dock.DockScreen] above the pager and inside the burn-in drift (so the timer's fill drifts
 * with everything else). It reads the dock's own state and the shared [LiveActivities] hub.
 */
@Composable
fun LiveActivityLayer(dockData: DockData, modifier: Modifier = Modifier, hub: LiveActivityHub = LiveActivities.hub) {
    val nowPlaying by dockData.nowPlaying.collectAsState()
    val session by dockData.session.collectAsState()
    val autoOpen by dockData.nowPlayingAutoOpen.collectAsState()
    LiveActivityHost(
        inputs = LiveInputs(nowPlaying, session?.startElapsed, autoOpen),
        media = dockData.mediaControls,
        hub = hub,
        modifier = modifier
    )
}

/**
 * The layer itself. Running activities that are not full screen show as small pills at the top centre; tapping one grows it from the pill
 * into the full screen (a container transform, settling on `pageSpring`), and a swipe down or Back shrinks it into the pill again
 * ([AuraDockMotion.EditExit]). The grow and shrink are `graphicsLayer` and draw-phase reads: nothing recomposes while it moves.
 */
@Composable
fun LiveActivityHost(
    inputs: LiveInputs,
    media: MediaControls,
    hub: LiveActivityHub,
    modifier: Modifier = Modifier,
    autoOpenArmMs: Long = AuraDockLive.AutoOpenArm
) {
    val fullKind by hub.fullScreen.collectAsState()
    val timer by hub.timer.state.collectAsState()
    val pinned by hub.focusPinned.collectAsState()
    val track = inputs.nowPlaying
    val musicPlaying = track?.playing == true
    val running = runningActivities(timer.phase, musicPlaying, pinned, inputs.sessionStartElapsed != null)

    // Music starting while docked opens Now playing, if the user switched that on. Music that was already playing when the dock appeared does not.
    var armed by remember { mutableStateOf(false) }
    var wasPlaying by remember { mutableStateOf(musicPlaying) }
    val autoOpen by rememberUpdatedState(inputs.autoOpenMusic)
    val full by rememberUpdatedState(fullKind)
    LaunchedEffect(Unit) { delay(autoOpenArmMs); armed = true }
    LaunchedEffect(musicPlaying, armed) {
        if (armed && shouldAutoOpenMusic(wasPlaying, musicPlaying, autoOpen, full)) hub.openFullScreen(LiveKind.MUSIC)
        wasPlaying = musicPlaying
    }

    // An activity that has nothing to show any more leaves.
    LaunchedEffect(fullKind, track == null, inputs.sessionStartElapsed == null) {
        if (fullKind == LiveKind.MUSIC && track == null) hub.closeFullScreen()
        if (inputs.sessionStartElapsed == null && (fullKind == LiveKind.FOCUS || pinned)) hub.hideFocus()
    }

    BackHandler(enabled = fullKind != null) { hub.closeFullScreen() }

    // While this layer is on screen (started, not stopped) the timer's end rings here and the notification stays quiet: see Ringer.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(hub, lifecycleOwner) {
        var visible = false
        fun show(now: Boolean) {
            if (now != visible) { visible = now; hub.setLayerVisible(now) }
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) show(true) else if (event == Lifecycle.Event.ON_STOP) show(false)
        }
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) show(true)
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer); show(false) }
    }

    // 0 = the pill, 1 = full screen. [shown] is what the container holds, and stays until the close has finished.
    val progress = remember { Animatable(0f) }
    var shown by remember { mutableStateOf<LiveKind?>(null) }
    LaunchedEffect(fullKind) {
        val kind = fullKind
        if (kind != null) {
            shown = kind
            progress.animateTo(1f, AuraDockMotion.pageSpring())
        } else if (shown != null) {
            progress.animateTo(0f, AuraDockMotion.tween(AuraDockMotion.EditExit, AuraDockMotion.EasingStandBy))
            shown = null
        }
    }

    // Where each pill is, in this layer's own coordinates: where the full screen grows from and shrinks back to.
    var host by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val pillBounds = remember { mutableMapOf<LiveKind, Rect>() }

    Box(modifier.fillMaxSize().onGloballyPositioned { host = it }) {
        Row(
            Modifier.align(Alignment.TopCenter).padding(top = AuraDockLive.PillTop),
            horizontalArrangement = Arrangement.spacedBy(AuraDockLive.PillGap)
        ) {
            for (kind in running) {
                if (kind == fullKind) continue
                key(kind) {
                    LivePill(
                        kind = kind,
                        timer = timer,
                        clock = hub::now,
                        onClick = { hub.openFullScreen(kind) },
                        modifier = Modifier.onGloballyPositioned { c ->
                            val h = host
                            if (h != null && h.isAttached && c.isAttached) pillBounds[kind] = h.localBoundingBoxOf(c)
                        }
                    )
                }
            }
        }

        val container = shown
        if (container != null) {
            val scope = rememberCoroutineScope()
            val density = LocalDensity.current
            val fallback = remember(density) {
                with(density) { AuraDockLive.PillDefaultWidth.toPx() to AuraDockLive.PillHeight.toPx() }
            }
            val pillRadius = with(density) { AuraDockLive.PillHeight.toPx() / 2f }
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = progress.value
                        val pillTop = AuraDockLive.PillTop.toPx()
                        val pill = pillBounds[container] ?: Rect(
                            (size.width - fallback.first) / 2f, pillTop, (size.width + fallback.first) / 2f, pillTop + fallback.second
                        )
                        val grown = Rect(
                            lerp(pill.left, 0f, p), lerp(pill.top, 0f, p), lerp(pill.right, size.width, p), lerp(pill.bottom, size.height, p)
                        )
                        // A new shape each time: the layer redraws its clip only when the shape it is given is not equal to the last one.
                        this.shape = GrowingShape(grown, lerp(pillRadius, 0f, p))
                        clip = true
                    }
                    .drawBehind { drawRect(lerp(AuraDockLive.PillSurface, AuraDockLive.Stage, progress.value.coerceIn(0f, 1f))) }
                    .pointerInput(Unit) {
                        // A swipe down follows the finger 1:1 (the container shrinks toward the pill) and closes when it goes far enough.
                        var travel = 0f
                        detectVerticalDragGestures(
                            onDragStart = { travel = 0f },
                            onDragEnd = {
                                if (progress.value < 1f - AuraDockLive.CloseShare) hub.closeFullScreen()
                                else scope.launch { progress.animateTo(1f, AuraDockMotion.pageSpring()) }
                            },
                            onDragCancel = { scope.launch { progress.animateTo(1f, AuraDockMotion.pageSpring()) } },
                            onVerticalDrag = { change, dy ->
                                travel = (travel + dy).coerceAtLeast(0f)
                                change.consume()
                                scope.launch { progress.snapTo((1f - travel / (size.height * AuraDockLive.DragRange)).coerceIn(0f, 1f)) }
                            }
                        )
                    }
            ) {
                Box(Modifier.fillMaxSize().graphicsLayer {
                    alpha = ((progress.value - AuraDockLive.ContentFadeFrom) / (1f - AuraDockLive.ContentFadeFrom)).coerceIn(0f, 1f)
                }) {
                    when (container) {
                        LiveKind.TIMER -> TimerLiveScreen(timer, hub::now, onTogglePause = hub::togglePause, onCancel = hub::cancelTimer)
                        LiveKind.FOCUS -> inputs.sessionStartElapsed?.let { FocusLiveScreen(it, hub::now, onRemove = hub::hideFocus) }
                        LiveKind.MUSIC -> track?.let { NowPlayingLiveScreen(it, media) }
                    }
                }
            }
        }
    }
}

/** The container's outline while it grows from the pill: a rounded rectangle set by the draw phase, so no recomposition moves it. */
private data class GrowingShape(val rect: Rect, val radius: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(rect, CornerRadius(radius)))
}

/** The pill: 28dp tall and fully round, a coloured dot and a tiny label. */
@Composable
private fun LivePill(kind: LiveKind, timer: TimerSnapshot, clock: () -> Long, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val dot: Color
    val description: String
    when (kind) {
        LiveKind.TIMER -> { dot = AuraDockLive.TimerFill; description = "Open timer" }
        LiveKind.FOCUS -> { dot = AuraDockLive.FocusFill; description = stringResource(R.string.dock_open_focus_session) }
        LiveKind.MUSIC -> { dot = AuraDockLive.MusicDot; description = "Open now playing" }
    }
    val timerText by rememberTimerText(timer, clock)
    val label = when (kind) {
        LiveKind.TIMER -> timerText
        LiveKind.FOCUS -> "FOCUS"
        LiveKind.MUSIC -> "PLAYING"
    }
    Row(
        modifier
            .height(AuraDockLive.PillHeight)
            .clip(CircleShape)
            .background(AuraDockLive.PillSurface)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = AuraDockLive.PillPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AuraDockLive.PillGap)
    ) {
        Box(Modifier.size(AuraDockLive.PillDot).clip(CircleShape).background(dot))
        BasicText(text = label, style = AuraDockLive.PillStyle.copy(color = AuraDockLive.PillLabel), maxLines = 1)
    }
}
