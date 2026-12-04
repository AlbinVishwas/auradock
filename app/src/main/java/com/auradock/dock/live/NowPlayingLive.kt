package com.auradock.dock.live

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.auradock.dock.split.MediaControls
import com.auradock.dock.split.NowPlayingState
import com.auradock.ui.theme.AuraDockLive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The side of the small bitmap an art's average colour is taken from. */
private const val SAMPLE_SIDE = 8

/**
 * The average colour of [bitmap], from an 8 x 8 copy of it (androidx.palette is not a dependency, and a plain average is what a blurred
 * background wants anyway). Opaque.
 */
fun averageArtColor(bitmap: Bitmap): Color {
    val small = Bitmap.createScaledBitmap(bitmap, SAMPLE_SIDE, SAMPLE_SIDE, true)
    val pixels = IntArray(SAMPLE_SIDE * SAMPLE_SIDE)
    small.getPixels(pixels, 0, SAMPLE_SIDE, 0, 0, SAMPLE_SIDE, SAMPLE_SIDE)
    if (small !== bitmap) small.recycle()
    var r = 0L; var g = 0L; var b = 0L
    for (p in pixels) {
        r += (p shr 16) and 0xFF
        g += (p shr 8) and 0xFF
        b += p and 0xFF
    }
    val n = pixels.size
    return Color(red = (r / n).toInt(), green = (g / n).toInt(), blue = (b / n).toInt())
}

/**
 * Now playing, full screen: the album art blurred (radius [AuraDockLive.NowBlur] on Android 12+, where `blur` works; older Androids get the
 * plain darkening) and darkened 40% as the background, the art as a rounded square 70% of the height on the left, and on the right the title,
 * the artist and the big previous / play-pause / next controls. A new track's art crossfades in over 300 ms and the colour behind it follows
 * the art over 600 ms.
 */
@Composable
fun NowPlayingLiveScreen(state: NowPlayingState, controls: MediaControls, modifier: Modifier = Modifier) {
    val average by produceState(AuraDockLive.ArtFallback, state.art) {
        value = state.art?.let { art -> withContext(Dispatchers.Default) { runCatching { averageArtColor(art) }.getOrNull() } } ?: AuraDockLive.ArtFallback
    }
    val ground by animateColorAsState(average, tween(AuraDockLive.BackgroundFollow), label = "nowPlayingGround")

    Box(modifier.fillMaxSize().background(ground)) {
        Crossfade(targetState = state.art, animationSpec = tween(AuraDockLive.ArtCrossfade), label = "nowPlayingBackground", modifier = Modifier.fillMaxSize()) { art ->
            if (art != null) {
                val image = remember(art) { art.asImageBitmap() }
                Image(
                    bitmap = image,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().blur(AuraDockLive.NowBlur, BlurredEdgeTreatment.Unbounded)
                )
            }
        }
        Box(Modifier.fillMaxSize().background(AuraDockLive.ArtScrim))

        Row(Modifier.fillMaxSize().padding(horizontal = AuraDockLive.NowInset), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.fillMaxHeight(AuraDockLive.ArtHeightShare).aspectRatio(1f).clip(RoundedCornerShape(AuraDockLive.ArtRadius)).background(AuraDockLive.ArtFallback)) {
                Crossfade(targetState = state.art, animationSpec = tween(AuraDockLive.ArtCrossfade), label = "nowPlayingArt", modifier = Modifier.fillMaxSize()) { art ->
                    if (art != null) {
                        val image = remember(art) { art.asImageBitmap() }
                        Image(bitmap = image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = AuraDockLive.NowArtist, modifier = Modifier.size(AuraDockLive.TransportIconCentre))
                        }
                    }
                }
            }
            Column(Modifier.weight(1f).padding(start = AuraDockLive.ArtGap), verticalArrangement = Arrangement.Center) {
                BasicText(text = state.title, style = AuraDockLive.NowTitleStyle.copy(color = AuraDockLive.NowTitle), maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (state.artist.isNotBlank()) {
                    Spacer(Modifier.height(AuraDockLive.NowGap))
                    BasicText(text = state.artist, style = AuraDockLive.NowArtistStyle.copy(color = AuraDockLive.NowArtist), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(
                    Modifier.padding(top = AuraDockLive.NowControlsTop),
                    horizontalArrangement = Arrangement.spacedBy(AuraDockLive.TransportGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TransportButton(Icons.Rounded.SkipPrevious, "Previous track", AuraDockLive.TransportSide, AuraDockLive.TransportIconSide, controls.previous)
                    TransportButton(
                        if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        if (state.playing) "Pause" else "Play",
                        AuraDockLive.TransportCentre, AuraDockLive.TransportIconCentre, controls.playPause
                    )
                    TransportButton(Icons.Rounded.SkipNext, "Next track", AuraDockLive.TransportSide, AuraDockLive.TransportIconSide, controls.next)
                }
            }
        }
    }
}

@Composable
private fun TransportButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, side: Dp, iconSide: Dp, onClick: () -> Unit) {
    Box(
        Modifier
            .size(side)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = AuraDockLive.NowControl, modifier = Modifier.size(iconSide))
    }
}
