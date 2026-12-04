package com.auradock.dock.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.auradock.dock.split.WidgetEnv
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockPhotos
import com.auradock.ui.theme.AuraDockRadii
import com.auradock.ui.theme.AuraDockSizes

/**
 * The Photo widget for the Split dock (STANDBY_BUILDS Build 3): one photo of the album the Photos page shows, in a rounded square (28 dp corners),
 * centre-cropped, crossfading to another photo every five minutes. Without photos it is a quiet empty square (the dock cannot open the picker
 * from a Split half; photos are added from the Photos page or the app).
 */
@Composable
fun PhotoWidget(env: WidgetEnv, modifier: Modifier = Modifier) {
    val files = LocalPhotoFiles.current
    BoxWithConstraints(modifier.fillMaxSize().padding(AuraDockPhotos.WidgetInset), contentAlignment = Alignment.Center) {
        val side = if (maxWidth < maxHeight) maxWidth else maxHeight
        Box(
            Modifier.size(side).clip(RoundedCornerShape(AuraDockRadii.dockCard)).background(AuraDockColors.Surface),
            contentAlignment = Alignment.Center
        ) {
            if (files.isEmpty()) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = env.tones.tertiary, modifier = Modifier.size(AuraDockSizes.iconDisc))
            } else {
                PhotoSlideshow(files = files, intervalMs = AuraDockPhotos.WidgetMs.toLong(), kenBurns = false, modifier = Modifier.fillMaxSize())
            }
        }
    }
}
