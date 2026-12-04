package com.auradock.dock.split

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.auradock.dock.DockActions
import com.auradock.dock.DockUiState
import com.auradock.dock.BoldStripLine
import com.auradock.dock.boldTimeString
import com.auradock.dock.dockTouch
import com.auradock.dock.world.dockIsNight
import com.auradock.motion.swipeCommit
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockSmart
import com.auradock.ui.theme.AuraDockSplit
import com.auradock.ui.theme.AuraDockSplitTones
import com.auradock.ui.theme.AuraDockStackDots
import com.auradock.ui.theme.AuraDockTypography
import com.auradock.ui.theme.dockCaps
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.min

/** Where one half's stack is: the widget showing, how far a swipe has got (-1..1), whether a finger is on it, and whether the dots are showing. */
@Stable
class StackState {
    var index by mutableIntStateOf(0)
    /** Held to one page either way so a spring started with a flick's speed can never carry the card past the next widget. */
    val progress = Animatable(0f).apply { updateBounds(-1f, 1f) }
    /** A finger is dragging this stack: its page dots show. */
    var touching by mutableStateOf(false)
    var indicatorOn by mutableStateOf(false)

    /** Where Smart Rotate is taking the stack while it moves (null: nothing is rotating, a swipe goes to the next widget as usual). */
    var arrivingIndex by mutableStateOf<Int?>(null)

    /** When a manual swipe last paused Smart Rotate on this stack (the dock's clock); the dock's owner keeps the same time for the stack across pages. */
    var pausedAt by mutableStateOf<Long?>(null)

    /**
     * A Smart Rotate: the card motion of a swipe (the old widget slides and fades out, the new one slides in), on a slower spring
     * ([AuraDockSmart.rotateSpring]). If it is cut short (a finger lands, edit mode opens) the stack keeps the widget it was nearer to.
     */
    suspend fun rotateTo(target: Int) {
        arrivingIndex = target
        try {
            progress.animateTo(1f, AuraDockSmart.rotateSpring())
        } finally {
            withContext(NonCancellable) {
                if (progress.value >= 0.5f) index = target
                arrivingIndex = null
                progress.snapTo(0f)
            }
        }
    }
}

/**
 * The Split dock: two independent stacks side by side, each 405 x 364 in the frames' 915 x 412. Swiping up or down on a half changes only that
 * half (the old widget slides and fades out, the new one slides in, loses its blur and fades in, and a column of dots shows where you are).
 * A long press opens the dock menu; its Edit widgets edits the half that was pressed. At least one half always shows the time; if neither does the
 * small corner time shows. By night the tones step down and the dial loses its second hand.
 */
@Composable
fun SplitDock(
    state: DockUiState,
    use24Hour: Boolean,
    strip: List<String>,
    caption: String?,
    actions: DockActions,
    modifier: Modifier = Modifier,
    /** Ids of tasks ticked in the last 600 ms, and what a tap on a task circle does (null: nothing is tappable). */
    settling: Set<Long> = emptySet(),
    onToggle: ((com.auradock.tasks.TaskEntity) -> Unit)? = null
) {
    val stacks = state.split.stacks
    val zone = remember { ZoneId.systemDefault() }
    val night = dockIsNight(state.timeMillis, state.world.home, zone)
    val env = WidgetEnv(state, use24Hour, AuraDockSplitTones.of(night), actions = actions, settling = settling, onToggleTask = onToggle)
    val playing = state.split.nowPlaying != null
    val leftKinds = visibleStack(stacks.left, playing)
    val rightKinds = visibleStack(stacks.right, playing)
    val left = remember { StackState() }
    val right = remember { StackState() }
    val scope = rememberCoroutineScope()
    val splitActions = actions.split
    val latestNow = rememberUpdatedState(state.timeMillis)
    val latestSplitActions = rememberUpdatedState(splitActions)
    val density = LocalDensity.current
    val pitchPx = with(density) { AuraDockSplit.Pitch.toPx() }
    val stripShown = strip.isNotEmpty() || caption != null

    // Edit mode: the half being edited, its working copy (saved by "Done"), and whether the Add widget sheet is up.
    // The half being edited is held by the dock's owner (the menu's Edit widgets opens it); the working copy and the Add sheet are local.
    val editing = state.split.editing
    var draft by remember { mutableStateOf<List<WidgetKind>>(emptyList()) }
    var draftApp by remember { mutableStateOf<Int?>(null) }
    var draftSmart by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    // App widget ids allocated during this edit: freed if they are not saved (Back, a replaced widget, a removed one).
    val pendingApps = remember { mutableListOf<Int>() }
    LaunchedEffect(editing) {
        adding = false
        if (editing != null) {
            draft = stacks.of(editing); draftApp = stacks.appIdOf(editing); draftSmart = stacks.smartOf(editing)
        } else {
            pendingApps.forEach(splitActions.appWidgets.release)
            pendingApps.clear()
        }
    }
    // Back closes the Add widget sheet first, then edit mode (without saving; "Done" saves).
    androidx.activity.compose.BackHandler(enabled = adding) { adding = false }
    androidx.activity.compose.BackHandler(enabled = editing != null && !adding) { actions.onSplitEdit(null) }

    // Keep the shown index inside the stack when widgets are removed.
    if (left.index >= leftKinds.size) left.index = 0
    if (right.index >= rightKinds.size) right.index = 0

    // Smart Rotate (per stack, off by default): the widget that fits the moment comes forward, unless a manual swipe paused it.
    val smartInputs = smartInputsOf(state, zone)
    SmartRotate(stacks.smartLeft, leftKinds, left, smartInputs, state, SplitSide.LEFT, enabled = editing == null)
    SmartRotate(stacks.smartRight, rightKinds, right, smartInputs, state, SplitSide.RIGHT, enabled = editing == null)

    BoxWithConstraints(modifier.fillMaxSize()) {
        val screenW = maxWidth
        val halfW = (screenW - AuraDockSplit.SideInset * 2 - AuraDockSplit.Gap) / 2
        val halfH = maxHeight - AuraDockSplit.TopInset * 2
        val fit = min(min(halfW / AuraDockSplit.HalfWidth, halfH / AuraDockSplit.HalfHeight), 1f)

        /**
         * Release: [velocityPxPerSec] is the finger's speed along the stack, positive downward. Up is the next widget (progress grows as the finger
         * rises), so both the drag share and the speed are turned into "positive toward the next" and given to the shared commit rule; the spring then
         * starts at the same speed, in progress units (pitches) per second. A stack wraps, so every stack of two or more can go either way.
         */
        fun settle(side: StackState, size: Int, velocityPxPerSec: Float) {
            scope.launch {
                val p = side.progress.value
                val towardNext = -velocityPxPerSec
                val target = if (size > 1) swipeCommit(p, towardNext / density.density, canPrev = true, canNext = true) else 0
                side.progress.animateTo(target.toFloat(), AuraDockMotion.pageSpring(), initialVelocity = towardNext / pitchPx)
                if (target != 0) side.index = cycleIndex(side.index, size, forward = target > 0)
                side.progress.snapTo(0f)
            }
        }

        var dragging: StackState? = null
        var draggingSide = SplitSide.LEFT
        var draggingSize = 0
        val tracker = VelocityTracker()
        val gestures = if (editing != null) Modifier else Modifier
            .dockTouch(actions.touch)
            .pointerInput(leftKinds.size, rightKinds.size) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        val isLeft = offset.x < size.width / 2f
                        dragging = if (isLeft) left else right
                        draggingSide = if (isLeft) SplitSide.LEFT else SplitSide.RIGHT
                        draggingSize = if (isLeft) leftKinds.size else rightKinds.size
                        tracker.resetTracking()
                        dragging?.let { s ->
                            scope.launch { s.progress.stop() }
                            s.touching = true
                            // A manual swipe: Smart Rotate leaves this stack alone for 30 minutes.
                            s.pausedAt = latestNow.value
                            latestSplitActions.value.onSmartPause(draggingSide, latestNow.value)
                        }
                    },
                    onVerticalDrag = { change, dy ->
                        val s = dragging
                        if (s != null && draggingSize > 1) {
                            tracker.addPosition(change.uptimeMillis, change.position)
                            change.consume()
                            scope.launch { s.progress.snapTo((s.progress.value - dy / pitchPx).coerceIn(-1f, 1f)) }
                        }
                    },
                    onDragEnd = { dragging?.let { it.touching = false; settle(it, draggingSize, tracker.calculateVelocity().y) }; dragging = null },
                    onDragCancel = { dragging?.let { it.touching = false; settle(it, draggingSize, 0f) }; dragging = null }
                )
            }

        Box(Modifier.fillMaxSize().then(gestures)) {
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    if (stripShown) {
                        val s = AuraDockSplit.NotificationScale
                        scaleX = s; scaleY = s
                        translationY = -AuraDockSplit.NotificationRise.toPx()
                        transformOrigin = TransformOrigin(0.5f, 0f)
                    }
                }
            ) {
                StackHalf(leftKinds, left, env, halfW, halfH, fit, alignEnd = false, screenW = screenW, pitch = AuraDockSplit.Pitch, dimmed = editing == SplitSide.RIGHT, appWidgetId = stacks.leftApp)
                StackHalf(rightKinds, right, env, halfW, halfH, fit, alignEnd = true, screenW = screenW, pitch = AuraDockSplit.Pitch, dimmed = editing == SplitSide.LEFT, appWidgetId = stacks.rightApp)
            }

            StackDots(leftKinds.size, left, Alignment.CenterStart, smart = stacks.smartLeft)
            StackDots(rightKinds.size, right, Alignment.CenterEnd, smart = stacks.smartRight)

            // Neither half shows the time: a small one in the top margin, so the time is never missing.
            val shownLeft = leftKinds.getOrNull(left.index)
            val shownRight = rightKinds.getOrNull(right.index)
            if (needsCornerTime(shownLeft, shownRight)) {
                Text(
                    boldTimeString(state.timeMillis, use24Hour), style = AuraDockTypography.SplitCornerTime, color = env.tones.tertiary,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = AuraDockSplit.CornerTimeTop)
                )
            }

            editing?.let { side ->
                val panelX = if (side == SplitSide.LEFT) 28.dp else screenW - 28.dp - AuraDockSplit.EditPanelWidth
                SplitEditPanel(
                    side = side, draft = draft, showingNow = (if (side == SplitSide.LEFT) leftKinds.getOrNull(left.index) else rightKinds.getOrNull(right.index)),
                    env = env, onChange = { draft = it }, onAdd = { adding = true },
                    onDone = {
                        val saveApp = draftApp.takeIf { WidgetKind.APP_WIDGET in draft }
                        splitActions.onStackEdit(side, StackEdit(draft, saveApp, draftSmart))
                        pendingApps.remove(saveApp) // saved: the saver owns it now
                        if (side == SplitSide.LEFT) left.index = 0 else right.index = 0
                        actions.onSplitEdit(null)
                    },
                    modifier = Modifier.offset(x = panelX, y = 20.dp),
                    smart = draftSmart, onSmart = { draftSmart = it },
                    appLabel = draftApp?.let { splitActions.appWidgets.controller?.label(it) }
                )
                if (adding) {
                    SplitAddSheet(
                        sideName = if (side == SplitSide.LEFT) "left" else "right", inStack = draft,
                        offered = availableToAdd(stacks.with(side, draft), side), env = env,
                        onPick = { draft = addWidget(draft, it); adding = false }, onDismiss = { adding = false },
                        onPickApp = { choice ->
                            adding = false
                            splitActions.appWidgets.adder?.add(choice.provider) { id ->
                                if (id != null) {
                                    // One app widget per stack: a new pick replaces the one in the draft (an unsaved one is freed now).
                                    draftApp?.takeIf { it in pendingApps }?.let { pendingApps.remove(it); splitActions.appWidgets.release(it) }
                                    pendingApps.add(id)
                                    draftApp = id
                                    draft = addWidget(draft, WidgetKind.APP_WIDGET)
                                }
                            }
                        }
                    )
                }
            }

            if (stripShown) {
                Column(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = AuraDockSplit.TopInset),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    strip.forEachIndexed { i, line -> BoldStripLine(line, if (i == strip.lastIndex) caption else null) }
                    if (strip.isEmpty() && caption != null) Text(caption, color = AuraDockColors.HeldCaption, style = AuraDockTypography.BoldStrip, maxLines = 1)
                }
            }
        }
    }
}

/** One half: the shown widget, and during a swipe the one arriving. Clipped to its side of the screen, full height, as the frames clip it. */
@Composable
private fun StackHalf(
    kinds: List<WidgetKind>,
    stack: StackState,
    env: WidgetEnv,
    halfW: Dp,
    halfH: Dp,
    fit: Float,
    alignEnd: Boolean,
    screenW: Dp,
    pitch: Dp,
    dimmed: Boolean = false,
    appWidgetId: Int? = null
) {
    val p = stack.progress.value
    val n = kinds.size
    val shown = kinds[stack.index.coerceIn(0, n - 1)]
    val arriving = when {
        p > 0f -> kinds[stack.arrivingIndex?.takeIf { it in 0 until n } ?: cycleIndex(stack.index, n, true)]
        p < 0f -> kinds[cycleIndex(stack.index, n, false)]
        else -> null
    }
    val look = swipeLook(abs(p), AuraDockSplit.OutgoingSlope, AuraDockSplit.IncomingSlope, AuraDockSplit.BlurMax.value)
    val slotX = if (alignEnd) screenW / 2 - AuraDockSplit.SideInset - halfW else AuraDockSplit.SideInset
    Box(
        Modifier
            .offset(x = if (alignEnd) screenW / 2 else 0.dp)
            .width(screenW / 2)
            .fillMaxHeight()
            .alpha(if (dimmed) AuraDockSplit.EditOtherAlpha else 1f)
            .clipToBounds()
    ) {
        Slot(shown, env, slotX, AuraDockSplit.TopInset - pitch * p, look.outgoingAlpha, 0.dp, halfW, halfH, fit, appWidgetId)
        if (arriving != null) {
            val sign = if (p > 0f) 1f else -1f
            Slot(arriving, env, slotX, AuraDockSplit.TopInset + pitch * ((1f - abs(p)) * sign), look.incomingAlpha, look.incomingBlurDp.dp, halfW, halfH, fit, appWidgetId)
        }
    }
}

@Composable
private fun Slot(kind: WidgetKind, env: WidgetEnv, x: Dp, y: Dp, alpha: Float, blur: Dp, halfW: Dp, halfH: Dp, fit: Float, appWidgetId: Int?) {
    Box(
        Modifier
            .offset(x = x, y = y)
            .size(halfW, halfH)
            .alpha(alpha)
            .then(if (blur > 0.dp) Modifier.blur(blur) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.requiredSize(AuraDockSplit.HalfWidth, AuraDockSplit.HalfHeight).graphicsLayer { scaleX = fit; scaleY = fit }) {
            // A tap on a widget that opens an app shows the "Open" pill first (Up next, Now playing).
            LaunchConfirm(kind, env) { SplitWidget(kind, env, appWidgetId = appWidgetId) }
        }
    }
}

/**
 * The page dots (STANDBY_BUILDS shared rules): a vertical column on the outer edge of the half, [AuraDockStackDots.Dot] each, the current
 * widget near-white and the others at [AuraDockStackDots.OtherAlpha]. They show only while a finger is on the stack and fade out
 * [AuraDockMotion.PageDotsHold] after it lifts.
 */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.StackDots(count: Int, stack: StackState, side: Alignment, smart: Boolean = false) {
    LaunchedEffect(stack.touching) {
        if (stack.touching) {
            stack.indicatorOn = true
        } else if (stack.indicatorOn) {
            delay(AuraDockMotion.PageDotsHold.toLong())
            stack.indicatorOn = false
        }
    }
    val visible by animateFloatAsState(if (count > 1 && stack.indicatorOn) 1f else 0f, AuraDockMotion.tween(), label = "stackDots")
    if (visible <= 0f) return
    val current = if (stack.progress.value > 0f) (stack.arrivingIndex?.takeIf { it in 0 until count } ?: cycleIndex(stack.index, count, true)) else if (stack.progress.value < 0f) cycleIndex(stack.index, count, false) else stack.index
    Column(
        Modifier.align(side).padding(horizontal = AuraDockSplit.IndicatorInset).alpha(visible),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AuraDockSplit.IndicatorGap)
    ) {
        // The small "Smart" mark shows with the dots, only on a stack with Smart Rotate on.
        if (smart) Text(dockCaps("Smart"), style = AuraDockSmart.MarkStyle, color = AuraDockColors.DockLabel)
        repeat(count) { i ->
            Box(Modifier.size(AuraDockStackDots.Dot).clip(CircleShape).background(if (i == current) AuraDockColors.PageDotCurrent else AuraDockColors.PageDotOther))
        }
    }
}

/**
 * Smart Rotate for one stack: when [smart] is on, nothing paused it and no finger is on it, the rules ([smartTarget]) name a widget that is not
 * showing, and the stack rotates to it. Otherwise the stack stays where it is. [pausedAt] combines the stack's own record of a swipe with the
 * one the dock's owner keeps across pages.
 */
@Composable
private fun SmartRotate(smart: Boolean, kinds: List<WidgetKind>, stack: StackState, inputs: SmartInputs, state: DockUiState, side: SplitSide, enabled: Boolean) {
    val pausedAt = listOfNotNull(stack.pausedAt, state.split.smartPausedAt[side]).maxOrNull()
    val target = if (enabled && !stack.touching && kinds.isNotEmpty()) {
        smartTarget(kinds, stack.index.coerceIn(0, kinds.lastIndex), smart, smartPaused(state.timeMillis, pausedAt), inputs)
    } else null
    LaunchedEffect(target) { if (target != null) stack.rotateTo(target) }
}
