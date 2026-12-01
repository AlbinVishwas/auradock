package com.auradock.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockMotion
import com.auradock.ui.theme.AuraDockSizes

/**
 * The task tick circle on the dock: an empty ring, an overdue ring, or filled with a check. The circle is [size] across, at the start of a
 * [tapArea] box (48 dp unless a whole row is the target), and that box is what takes the tap. A null [onClick] is not tappable (thumbnails,
 * or a row that takes the tap itself) but lays out the same. The look is the in-app task row's: [AuraDockColors.DoneCircle] fill, white check.
 * [description] is read out by TalkBack only; it stays on the phone.
 */
@Composable
fun DockTaskCheck(
    done: Boolean,
    overdue: Boolean,
    size: Dp,
    stroke: Dp,
    checkSize: Dp,
    overdueColor: Color,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    tapArea: Dp = AuraDockSizes.touchTarget,
    description: String? = null
) {
    val fill by animateColorAsState(
        targetValue = if (done) AuraDockColors.DoneCircle else Color.Transparent,
        animationSpec = AuraDockMotion.tween(AuraDockMotion.Check),
        label = "dockCheckFill"
    )
    val tick by animateFloatAsState(if (done) 1f else 0f, AuraDockMotion.tween(AuraDockMotion.Check), label = "dockCheckTick")
    val ring = when {
        done -> AuraDockColors.DoneCircle
        overdue -> overdueColor
        else -> AuraDockColors.Outline
    }
    val box = maxOf(size, tapArea)
    val tappable = if (onClick == null) Modifier else Modifier
        .semantics {
            if (description != null) contentDescription = description
            stateDescription = if (done) "Done" else "Not done"
        }
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Checkbox, onClick = onClick)
    Box(modifier.size(box).then(tappable), contentAlignment = Alignment.CenterStart) {
        Box(
            Modifier.size(size).clip(CircleShape).background(fill).border(stroke, ring, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (tick > 0f) Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = AuraDockColors.OnBackground.copy(alpha = tick),
                modifier = Modifier.size(checkSize)
            )
        }
    }
}
