package com.aftabkhan.akcompanion.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun Modifier.akGlassPanel(
    cornerRadius: Dp = 18.dp,
    borderColor: Color = akPalette().hairline,
    elevated: Boolean = false
): Modifier {
    val p = akPalette()
    val shape = RoundedCornerShape(cornerRadius)
    val topAlpha = if (elevated) 0.78f else 0.62f
    val botAlpha = if (elevated) 0.88f else 0.74f
    return this
        .clip(shape)
        .background(
            brush = Brush.linearGradient(
                colors = listOf(
                    p.elevatedBg.copy(alpha = topAlpha),
                    p.voidBg.copy(alpha = botAlpha)
                )
            )
        )
        .border(width = 1.dp, color = borderColor, shape = shape)
}
