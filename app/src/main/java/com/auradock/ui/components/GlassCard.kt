package com.auradock.ui.components

import com.auradock.ui.theme.AuraDockUi
import com.auradock.ui.theme.AuraDockUiDims
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A glass card (see [glass]): 28 dp corners and 16 dp of padding. */
@Composable
fun GlassCard(
    modifier     : Modifier  = Modifier,
    cornerRadius : Dp        = AuraDockUi.FrostedRadius,
    padding      : Dp        = AuraDockUiDims.CardPadding,
    content      : @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.glass(RoundedCornerShape(cornerRadius)).padding(padding), content = content)
}
