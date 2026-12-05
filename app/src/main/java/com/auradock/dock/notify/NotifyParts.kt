package com.auradock.dock.notify

import android.content.pm.PackageManager
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.core.graphics.drawable.toBitmap
import com.auradock.ui.theme.AuraDockNotify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Other apps' icons, in memory only (never written to disk): what the strip's chips and the arrival's badge draw. */
interface AppIcons {
    /** The icon if it is already loaded (no waiting). */
    fun peek(packageName: String): ImageBitmap?

    /** Loads the icon (slow: call it off the main thread). Null when the app has none or is gone. */
    fun load(packageName: String): ImageBitmap?

    companion object {
        /** Previews and thumbnails: no icons, so the chips draw the app's initial. */
        val None = object : AppIcons {
            override fun peek(packageName: String): ImageBitmap? = null
            override fun load(packageName: String): ImageBitmap? = null
        }
    }
}

/** Icons from the [PackageManager], kept in a small in-memory cache. */
class PackageAppIcons(private val packageManager: PackageManager, private val sidePx: Int = ICON_PX) : AppIcons {
    private val cache = LruCache<String, ImageBitmap>(CACHE_SIZE)

    override fun peek(packageName: String): ImageBitmap? = cache.get(packageName)

    override fun load(packageName: String): ImageBitmap? = cache.get(packageName) ?: runCatching {
        packageManager.getApplicationIcon(packageName).toBitmap(sidePx, sidePx).asImageBitmap()
    }.getOrNull()?.also { cache.put(packageName, it) }

    private companion object {
        const val ICON_PX = 96
        const val CACHE_SIZE = 24
    }
}

/** The dock provides the real icons; anything else draws initials. */
val LocalAppIcons = staticCompositionLocalOf { AppIcons.None }

/** [packageName]'s icon, loaded off the main thread the first time (null meanwhile, and when there is none). */
@Composable
fun rememberAppIcon(packageName: String): ImageBitmap? {
    val icons = LocalAppIcons.current
    val icon by produceState(icons.peek(packageName), packageName, icons) {
        if (value == null) value = withContext(Dispatchers.IO) { icons.load(packageName) }
    }
    return icon
}

/** The first letter of [name], upper case, for a circle with no photo ("?" when there is none). */
fun initialOf(name: String): String = name.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "?"

/** An app's icon in a circle with a thin dark ring, or its initial on a raised circle. */
@Composable
fun AppChip(packageName: String, size: Dp, ring: Dp, modifier: Modifier = Modifier, label: String = packageName.substringAfterLast('.')) {
    val icon = rememberAppIcon(packageName)
    Box(
        modifier.size(size).clip(CircleShape).background(AuraDockNotify.Ring).border(ring, AuraDockNotify.Ring, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Image(icon, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size).clip(CircleShape))
        } else {
            Box(Modifier.size(size).clip(CircleShape).background(AuraDockNotify.ChipFallback), contentAlignment = Alignment.Center) {
                Text(initialOf(label), style = AuraDockNotify.ChipInitialStyle, color = AuraDockNotify.ChipInitial)
            }
        }
        // The ring on top, so an icon with a square edge still reads as a circle.
        Box(Modifier.size(size).border(ring, AuraDockNotify.Ring, CircleShape))
    }
}

/** A round photo, or the [name]'s initial on the [accent] circle. */
@Composable
fun PersonCircle(photo: ImageBitmap?, name: String, accent: Color, size: Dp, initialStyle: TextStyle, modifier: Modifier = Modifier) {
    if (photo != null) {
        Image(photo, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier.size(size).clip(CircleShape))
    } else {
        Box(modifier.size(size).clip(CircleShape).background(accent), contentAlignment = Alignment.Center) {
            Text(initialOf(name), style = initialStyle, color = AuraDockNotify.Initial)
        }
    }
}

/** The arrival's avatar: the sender's 96dp circle with the app's icon as a 28dp badge at its bottom right. */
@Composable
fun SenderAvatar(photo: ImageBitmap?, name: String, packageName: String, appName: String, accent: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(AuraDockNotify.Avatar)) {
        PersonCircle(photo, name, accent, AuraDockNotify.Avatar, AuraDockNotify.InitialStyle)
        AppChip(
            packageName = packageName,
            size = AuraDockNotify.Badge,
            ring = AuraDockNotify.BadgeRing,
            label = appName,
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = AuraDockNotify.BadgeRing, y = AuraDockNotify.BadgeRing)
        )
    }
}
