package com.auradock.dock.nav

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.auradock.dock.DockTemplate
import com.auradock.motion.swipeCommit
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockMotion
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sign

/**
 * The live dock's StandBy navigation: the Widgets, Photos and Clocks pages side by side (horizontal swipes), on the Clocks page the clock
 * faces stacked as cards (vertical swipes) and, the same way, the albums on the Photos page. [content] draws one template full size; it is
 * called for Split on the Widgets page and for each face that is on screen. [photos] draws the Photos page's album at an index.
 * [pages] are the pages on offer ([pagesOnOffer]): in red night mode Photos is not among them, and a dock saved on Photos shows Clocks.
 *
 * Gestures (see docs/specs/0.3.6/REDESIGN_PLAN.md, section 2): this detector runs on the Main pass at this level, so the controls inside
 * see every event first. A child that took the movement (a Split stack's vertical drag, Now playing's scrubber) or a long press (which
 * consumes the rest of its press) keeps it; the pager starts only on unconsumed movement past touch slop, locked to the larger axis.
 * Vertical drags on the Widgets page are never taken: they belong to the Split stacks. [enabled] false (edit mode, Split's widget
 * editor) turns all of it off.
 *
 * Motion (MOTION_STUDY §2–3, STANDBY_BUILDS Build 1): 1:1 with the finger, settled with [AuraDockMotion.pageSpring] from the release
 * velocity; every offset, scale, dim and corner is a function of position ([pageLook], [faceBrightness]), applied in `graphicsLayer`
 * lambdas so a drag or a settle never recomposes the pages.
 */
@Composable
fun DockPager(
    nav: DockNavState,
    faces: List<DockTemplate>,
    /** Read at the start of each gesture (not in composition), so edit mode opening never recomposes the pages. */
    enabled: () -> Boolean,
    onPage: (DockPage) -> Unit,
    onFace: (DockTemplate) -> Unit,
    modifier: Modifier = Modifier,
    pages: List<DockPage> = DockPage.entries.toList(),
    albumCount: Int = 0,
    albumIndex: Int = 0,
    onAlbum: (Int) -> Unit = {},
    photos: @Composable (albumIndex: Int) -> Unit = {},
    content: @Composable (DockTemplate) -> Unit
) {
    val face = faceOrFirst(nav.face, faces)
    val faceIndex = faces.indexOf(face)
    val shown = shownPage(nav.page, pages)
    // Continuous positions: the place in [pages] (the full set: 0 = Widgets, 1 = Photos, 2 = Clocks); faces and albums 0..n-1. At rest they sit on whole numbers.
    val pagePos = remember { Animatable(pages.indexOf(shown).toFloat()) }
    val facePos = remember { Animatable(faceIndex.toFloat()) }
    val albumPos = remember { Animatable(albumIndex.toFloat()) }
    val scope = rememberCoroutineScope()
    val latestNav by rememberUpdatedState(nav)
    val latestPages by rememberUpdatedState(pages)
    val latestAlbums by rememberUpdatedState(albumCount)
    val latestAlbumIndex by rememberUpdatedState(albumIndex)
    val latestOnAlbum by rememberUpdatedState(onAlbum)
    val latestFaces by rememberUpdatedState(faces)
    val latestEnabled by rememberUpdatedState(enabled)
    val latestOnPage by rememberUpdatedState(onPage)
    val latestOnFace by rememberUpdatedState(onFace)

    // A change from elsewhere (the gallery, the other dock) moves the pager at once, unless a gesture or settle is in flight.
    LaunchedEffect(shown, pages) { if (!pagePos.isRunning) pagePos.snapTo(pages.indexOf(shown).toFloat()) }
    LaunchedEffect(faceIndex) { if (!facePos.isRunning) facePos.snapTo(faceIndex.toFloat()) }
    LaunchedEffect(albumIndex) { if (!albumPos.isRunning) albumPos.snapTo(albumIndex.toFloat()) }

    // Which pages and faces need composing: only what is on screen (recomposes when that set changes, not every frame).
    fun pageVisible(page: DockPage): Boolean {
        val at = latestPages.indexOf(page)
        return at >= 0 && abs(pagePos.value - at) < 1f - VISIBLE_EPS
    }
    val showWidgets by remember { derivedStateOf { pageVisible(DockPage.WIDGETS) } }
    val showPhotos by remember { derivedStateOf { pageVisible(DockPage.PHOTOS) } }
    val showClocks by remember { derivedStateOf { pageVisible(DockPage.CLOCKS) } }
    val faceLow by remember { derivedStateOf { floor(facePos.value + VISIBLE_EPS).toInt() } }
    val faceHigh by remember { derivedStateOf { ceil(facePos.value - VISIBLE_EPS).toInt() } }
    val albumLow by remember { derivedStateOf { floor(albumPos.value + VISIBLE_EPS).toInt() } }
    val albumHigh by remember { derivedStateOf { ceil(albumPos.value - VISIBLE_EPS).toInt() } }

    Box(
        modifier
            .fillMaxSize()
            .background(AuraDockColors.Background)
            .testTag(PAGER_TAG)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!latestEnabled()) return@awaitEachGesture
                    val tracker = VelocityTracker().apply { addPosition(down.uptimeMillis, down.position) }
                    var total = Offset.Zero
                    var axis: DragAxis? = null
                    val current = shownPage(latestNav.page, latestPages)
                    while (axis == null) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                        if (!change.pressed || event.changes.size > 1 || change.isConsumed) return@awaitEachGesture
                        total += change.positionChange()
                        tracker.addPosition(change.uptimeMillis, change.position)
                        if (total.getDistance() > viewConfiguration.touchSlop) {
                            val locked = dragAxis(total.x, total.y)
                            // Vertical on the Widgets page belongs to the Split stacks; on Photos it moves albums (needs two), on Clocks faces.
                            if (locked == DragAxis.VERTICAL && current == DockPage.WIDGETS) return@awaitEachGesture
                            if (locked == DragAxis.VERTICAL && current == DockPage.PHOTOS && latestAlbums < 2) return@awaitEachGesture
                            if (locked == DragAxis.VERTICAL && current == DockPage.CLOCKS && latestFaces.size < 2) return@awaitEachGesture
                            axis = locked
                            change.consume()
                        }
                    }
                    val horizontal = axis == DragAxis.HORIZONTAL
                    val extent = if (horizontal) size.width.toFloat() else size.height * (1f + AuraDockMotion.FaceGap)
                    val onPhotos = current == DockPage.PHOTOS
                    val anim = if (horizontal) pagePos else if (onPhotos) albumPos else facePos
                    val max = if (horizontal) (latestPages.size - 1).toFloat() else if (onPhotos) (latestAlbums - 1).toFloat() else (latestFaces.size - 1).toFloat()
                    val start = (if (horizontal) latestPages.indexOf(current) else if (onPhotos) latestAlbumIndex else latestFaces.indexOf(faceOrFirst(latestNav.face, latestFaces))).toFloat()
                    // The position is tracked here, not read back from the Animatable, so a snap still queued never loses a delta.
                    var pos = anim.value
                    scope.launch { anim.stop() }
                    drag(down.id) { change ->
                        val d = change.positionChange()
                        tracker.addPosition(change.uptimeMillis, change.position)
                        change.consume()
                        // Dragging left (or up) moves toward the next page (or face).
                        pos = (pos - (if (horizontal) d.x else d.y) / extent).coerceIn(0f, max)
                        val to = pos
                        scope.launch { anim.snapTo(to) }
                    }
                    val velocity = tracker.calculateVelocity()
                    val towardNextPx = -(if (horizontal) velocity.x else velocity.y)
                    val step = swipeCommit(
                        offset = pos - start,
                        velocityDp = towardNextPx / density,
                        canPrev = start > 0f,
                        canNext = start < max
                    )
                    val target = start + step
                    scope.launch {
                        anim.animateTo(target, AuraDockMotion.pageSpring(), initialVelocity = towardNextPx / extent)
                        if (step != 0) {
                            if (horizontal) latestOnPage(latestPages[target.toInt()])
                            else if (onPhotos) latestOnAlbum(target.toInt())
                            else latestOnFace(latestFaces[target.toInt()])
                        }
                    }
                }
            }
    ) {
        // The page the gesture started from is drawn over the one coming in (zIndex keyed on the settled page).
        val settled = shown
        // The place of the settled page in the pages on offer (read in the layer, so the pages themselves are not recomposed for it).
        fun settledAt() = latestPages.indexOf(shownPage(latestNav.page, latestPages))
        if (showWidgets) {
            Box(Modifier.fillMaxSize().zIndex(if (settled == DockPage.WIDGETS) 1f else 0f).graphicsLayer { pageLayer(index = latestPages.indexOf(DockPage.WIDGETS), pos = pagePos.value, settled = settledAt()) }) {
                content(DockTemplate.SPLIT)
            }
        }
        if (showPhotos) {
            Box(Modifier.fillMaxSize().zIndex(if (settled == DockPage.PHOTOS) 1f else 0f).graphicsLayer { pageLayer(index = latestPages.indexOf(DockPage.PHOTOS), pos = pagePos.value, settled = settledAt()) }) {
                for (i in albumLow.coerceAtLeast(0)..albumHigh.coerceAtMost((albumCount - 1).coerceAtLeast(0))) {
                    key(i) {
                        Box(Modifier.fillMaxSize().graphicsLayer { faceLayer(index = i, pos = albumPos.value) }) {
                            photos(i)
                        }
                    }
                }
            }
        }
        if (showClocks) {
            Box(Modifier.fillMaxSize().zIndex(if (settled == DockPage.CLOCKS) 1f else 0f).graphicsLayer { pageLayer(index = latestPages.indexOf(DockPage.CLOCKS), pos = pagePos.value, settled = settledAt()) }) {
                for (i in faceLow.coerceAtLeast(0)..faceHigh.coerceAtMost(faces.lastIndex)) {
                    key(faces[i]) {
                        Box(Modifier.fillMaxSize().graphicsLayer { faceLayer(index = i, pos = facePos.value) }) {
                            content(faces[i])
                        }
                    }
                }
            }
        }
    }
}

/** Test tag of the pager's touch area. */
const val PAGER_TAG = "dock_pager"

private const val VISIBLE_EPS = 0.001f

/**
 * How a horizontal page looks at one moment (MOTION_STUDY §3, STANDBY_BUILDS Build 1): [translation] in widths, [scale], [alpha],
 * [corner] as a share of [AuraDockMotion.PageCornerMax], and whether it is drawn [onTop].
 */
data class PageLook(val translation: Float, val scale: Float, val alpha: Float, val corner: Float, val onTop: Boolean)

/**
 * A horizontal page at [index] while the pager is at [pos], having started from page [settled]. The page being left follows the finger
 * 1:1, shrinks toward [AuraDockMotion.PageScaleAway], rounds its corners to [AuraDockMotion.PageCornerMax], dims to
 * [AuraDockMotion.PageDimMin] and is drawn on top. The page coming in sits underneath: it starts [AuraDockMotion.PageEnterOffset] of the
 * width away and slides into place, brightening from [AuraDockMotion.PageDimMin] to 1 as it lands. All of it follows position.
 */
fun pageLook(index: Int, pos: Float, settled: Int): PageLook {
    val d = index - pos // 0 at rest; +1 one page to the right
    val t = min(abs(d), 1f)
    val alpha = lerp(1f, AuraDockMotion.PageDimMin, t)
    return if (index == settled) {
        PageLook(translation = d, scale = lerp(1f, AuraDockMotion.PageScaleAway, t), alpha = alpha, corner = min(1f, t * CORNER_RAMP), onTop = true)
    } else {
        PageLook(translation = sign(d) * t * AuraDockMotion.PageEnterOffset, scale = 1f, alpha = alpha, corner = 0f, onTop = false)
    }
}

private fun androidx.compose.ui.graphics.GraphicsLayerScope.pageLayer(index: Int, pos: Float, settled: Int) {
    val look = pageLook(index, pos, settled)
    translationX = look.translation * size.width
    scaleX = look.scale
    scaleY = look.scale
    alpha = look.alpha
    shape = RoundedCornerShape(AuraDockMotion.PageCornerMax.toPx() * look.corner)
    clip = look.corner > 0f
}

/**
 * A clock face's brightness at [index] while the face stack is at [pos] (MOTION_STUDY §2, STANDBY_BUILDS Build 1): 1 at rest, down to
 * [AuraDockMotion.FaceDimMin] one face away, so the incoming face starts at 40% and reaches 100% only when it stops.
 */
fun faceBrightness(index: Int, pos: Float): Float = lerp(1f, AuraDockMotion.FaceDimMin, min(abs(index - pos), 1f))

/**
 * A clock face at [index] while the face stack is at [pos] (MOTION_STUDY §2): cards one screen high with a [AuraDockMotion.FaceGap]
 * dark gap, 1:1 with the finger, dimmed by [faceBrightness]. Corners round while the stack moves and are square at rest.
 */
private fun androidx.compose.ui.graphics.GraphicsLayerScope.faceLayer(index: Int, pos: Float) {
    val d = index - pos
    translationY = d * size.height * (1f + AuraDockMotion.FaceGap)
    alpha = faceBrightness(index, pos)
    val moving = min(abs(pos - floor(pos)), abs(ceil(pos) - pos)) // 0 at rest, 0.5 half way
    val corner = AuraDockMotion.PageCornerMax.toPx() * min(1f, moving * CORNER_RAMP)
    shape = RoundedCornerShape(corner)
    clip = moving > 0f
}

/** Corners reach their full radius after this fraction of a page (a quarter of the way). */
private const val CORNER_RAMP = 4f
