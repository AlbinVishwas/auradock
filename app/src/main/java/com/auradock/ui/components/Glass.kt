package com.auradock.ui.components

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import com.auradock.ui.theme.AuraDockSpacing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import kotlin.math.pow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.auradock.R
import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiDims

/**
 * True on the app's own screens, false on the dock. Only for the few controls both draw ([QuietPill], [GlassTextField],
 * [SecondaryButton]), so the dock keeps its look.
 */
val LocalAppUi = staticCompositionLocalOf { false }

/**
 * What the glass surfaces show through: a copy of the still background, blurred once, and where that background sits. A card draws its own
 * patch of it, so nothing is blurred while content scrolls. Null where there is no background.
 */
private class BlurredBackdrop(val image: ImageBitmap) {
    var origin by mutableStateOf(Offset.Zero)
    var size by mutableStateOf(Size.Zero)
}

private val LocalBackdrop = staticCompositionLocalOf<BlurredBackdrop?> { null }

/** Lets a debug build show the API 26 to 30 look (no blur) on a newer phone. */
object GlassConfig {
    var forceNoBlur by mutableStateOf(false)
}

/** The still image behind a screen, and how strongly it is darkened at the top and the bottom so text stays readable. */
enum class Backdrop(
    val image: Int, val dimTop: Float, val dimBottom: Float,
    val cardDimTop: Float = dimTop, val cardDimBottom: Float = dimBottom
) {
    /** Home and Focus. */
    DOTS(R.drawable.bg_dotmatrix_blue, AuraDockUiDims.DotsDimTop, AuraDockUiDims.DotsDimBottom),
    /** Every other app screen. */
    HERO(R.drawable.bg_aurora, AuraDockUiDims.HeroDimTop, AuraDockUiDims.HeroDimBottom, AuraDockUiDims.HeroCardDimTop, AuraDockUiDims.HeroCardDimBottom),
    /** Onboarding. */
    SWEEP(R.drawable.bg_sweep_blue, AuraDockUiDims.SweepDimTop, AuraDockUiDims.SweepDimBottom, AuraDockUiDims.SweepCardDimTop, AuraDockUiDims.SweepCardDimBottom)
}

private val BackdropCache = HashMap<Int, ImageBitmap>()

private fun backdropImage(resources: Resources, id: Int): ImageBitmap =
    BackdropCache.getOrPut(id) { BitmapFactory.decodeResource(resources, id).asImageBitmap() }

private val BlurCache = HashMap<Int, ImageBitmap>()

/** A few dozen pixels wide: drawn back at screen size, the smooth scaling is the blur. */
private fun blurredImage(backdrop: Backdrop, image: ImageBitmap): ImageBitmap = BlurCache.getOrPut(backdrop.image) {
    val width = AuraDockUiDims.BlurSampleWidth
    // Halved step by step, so every source pixel is averaged in: one big step would pick single dots of the dot matrix and show blocks.
    var step = image.asAndroidBitmap()
    while (step.width / 2 > width) step = Bitmap.createScaledBitmap(step, step.width / 2, step.height / 2, true)
    val small = Bitmap.createScaledBitmap(step, width, width * image.height / image.width, true).copy(Bitmap.Config.ARGB_8888, true)
    // The darkening is baked in, so a card draws one bitmap and nothing else.
    if (backdrop.cardDimBottom > 0f) {
        val base = AuraDockUi.SurfaceBase
        val paint = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, small.height.toFloat(), base.copy(alpha = backdrop.cardDimTop).toArgb(), base.copy(alpha = backdrop.cardDimBottom).toArgb(), Shader.TileMode.CLAMP)
        }
        android.graphics.Canvas(small).drawPaint(paint)
    }
    small.asImageBitmap()
}

/** Where [image] lands when it is cropped to cover [area] from the top. */
private fun DrawScope.drawCover(image: ImageBitmap, area: Size) {
    val scale = maxOf(area.width / image.width, area.height / image.height)
    val drawn = IntSize((image.width * scale).toInt(), (image.height * scale).toInt())
    drawImage(image, dstOffset = IntOffset(((area.width - drawn.width) / 2).toInt(), 0), dstSize = drawn)
}

/** The background of the app's screens: [backdrop]'s image cropped to cover the screen, darkened, with [content] over it. Nothing here moves. */
@Composable
fun ScreenBackground(backdrop: Backdrop = Backdrop.HERO, modifier: Modifier = Modifier, statusScrim: Boolean = true, content: @Composable BoxScope.() -> Unit) {
    val resources = LocalContext.current.resources
    val image = remember(backdrop) { backdropImage(resources, backdrop.image) }
    val blurred = remember(backdrop) { BlurredBackdrop(blurredImage(backdrop, image)) }
    Box(modifier.fillMaxSize().onGloballyPositioned { blurred.origin = it.positionInRoot(); blurred.size = Size(it.size.width.toFloat(), it.size.height.toFloat()) }) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(AuraDockUi.SurfaceBase)
            drawCover(image, size)
            if (backdrop.dimBottom > 0f) {
                drawRect(Brush.verticalGradient(listOf(AuraDockUi.SurfaceBase.copy(alpha = backdrop.dimTop), AuraDockUi.SurfaceBase.copy(alpha = backdrop.dimBottom))))
            }
        }
        CompositionLocalProvider(LocalBackdrop provides blurred) { content() }
        // Scrolled content fades out under the status bar instead of running through the clock and battery. Not over the dock (0.5.0): it hides the
        // bars and fills the screen, and this strip drew a blue-black band over its top edge.
        if (statusScrim) {
            val bar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            Box(Modifier.fillMaxWidth().height(bar + AuraDockSpacing.smd).background(Brush.verticalGradient(listOf(AuraDockUi.SurfaceBase, AuraDockUi.SurfaceBase, Color.Transparent))))
        }
    }
}

/** For surfaces that are not drawn straight over the background (a sheet): glass inside them must not show the background through. */
@Composable
fun NoBackdrop(content: @Composable () -> Unit) = CompositionLocalProvider(LocalBackdrop provides null, content = content)

val GlassShape: Shape = RoundedCornerShape(AuraDockUi.FrostedRadius)

/**
 * A glass surface: the blurred background behind it (API 31+; a translucent fill before that), a white sheen from top to bottom and a 1 dp
 * edge that is bright at the top left and nearly gone at the bottom right. No shadow. [overContent] is for surfaces that float over
 * scrolling content (the nav, a sheet): they are nearly opaque, since content is never blurred.
 */
fun Modifier.glass(shape: Shape = GlassShape, overContent: Boolean = false): Modifier = composed {
    val backdrop = LocalBackdrop.current
    val blur = !overContent && backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !GlassConfig.forceNoBlur
    val base = when {
        overContent -> Modifier.background(AuraDockUiDims.OverContent)
        blur -> {
            var position by remember { mutableStateOf(Offset.Zero) }
            Modifier.onGloballyPositioned { position = it.positionInRoot() }.drawBehind {
                val at = position - backdrop!!.origin
                translate(-at.x, -at.y) { drawCover(backdrop.image, backdrop.size) }
            }
        }
        else -> Modifier.background(AuraDockUi.FrostedFillNoBlur)
    }
    clip(shape)
        .then(base)
        .background(Brush.verticalGradient(listOf(AuraDockUiDims.FillTop, AuraDockUiDims.FillBottom)))
        .border(AuraDockUi.HairlineWidth, Brush.linearGradient(listOf(AuraDockUiDims.EdgeBright, AuraDockUiDims.EdgeFaint)), shape)
}

/**
 * A soft dark patch behind text that has no card, so it reaches 4.5:1 over the brightest part of the background. Evenly dark under the
 * words and fading out around them; drawn as a few faint rounded rectangles, so nothing is blurred while the page scrolls.
 */
fun Modifier.textScrim(): Modifier = drawBehind {
    val steps = AuraDockUiDims.TextScrimSteps
    val each = 1f - (1f - AuraDockUiDims.TextScrimAlpha).pow(1f / steps)
    val spread = AuraDockUiDims.TextScrimSpread.toPx()
    repeat(steps) { step ->
        val out = spread * step / steps
        drawRoundRect(
            AuraDockUi.SurfaceBase.copy(alpha = each),
            topLeft = Offset(-out, -out),
            size = Size(size.width + 2 * out, size.height + 2 * out),
            cornerRadius = CornerRadius(spread / 2 + out)
        )
    }
}
