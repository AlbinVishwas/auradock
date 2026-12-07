package com.auradock.ui.components

import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import com.auradock.ui.theme.AuraDockUi

/**
 * True on the app's own screens (docs/specs/0.4.3/UI_RULES.md), false on the dock. Only for the few controls both draw
 * ([QuietPill], [AuraTextField]), so the dock keeps its look.
 */
val LocalAppUi = staticCompositionLocalOf { false }

private val FrostedShape = RoundedCornerShape(AuraDockUi.FrostedRadius)

/** A frosted surface: the translucent warm fill and the 1 dp peach hairline. Clips its content to [shape]. */
fun Modifier.frosted(shape: Shape = FrostedShape): Modifier = this
    .clip(shape)
    .background(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) AuraDockUi.FrostedFill else AuraDockUi.FrostedFillNoBlur)
    .border(AuraDockUi.HairlineWidth, AuraDockUi.Hairline, shape)

/**
 * The background of an app screen: warm charcoal with one static coral glow behind the header. The glow is off with "Remove animations"
 * and with the battery saver on. It is a smooth gradient and never moves, so no blur pass is needed under the frosted surfaces.
 */
fun Modifier.screenBackground(): Modifier = composed {
    val glow = rememberGlowAllowed()
    background(AuraDockUi.SurfaceBase).drawBehind {
        if (glow) {
            val centre = Offset(size.width / 2f, 0f)
            drawRect(Brush.radialGradient(listOf(AuraDockUi.AuraTint, Color.Transparent), center = centre, radius = size.width))
        }
    }
}

@Composable
private fun rememberGlowAllowed(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val animations = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
        val saver = (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
        animations && !saver
    }
}
