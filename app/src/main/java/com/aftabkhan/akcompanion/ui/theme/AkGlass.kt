package com.aftabkhan.akcompanion.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Chamfered precision panel with 0.75dp–1dp structural border (primary accent @ 20% alpha by default).
 */
@Composable
fun Modifier.akGlassPanel(
    shape: Shape = AkShapes.Panel,
    borderColor: Color = akPalette().border,
    borderWidth: Dp = 0.85.dp,
    elevated: Boolean = false
): Modifier {
    val p = akPalette()
    val topAlpha = if (elevated) 0.94f else 0.78f
    val botAlpha = if (elevated) 0.98f else 0.86f
    return this
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    p.surface.copy(alpha = topAlpha),
                    p.voidBg.copy(alpha = botAlpha)
                )
            )
        )
        .border(width = borderWidth, color = borderColor, shape = shape)
}
