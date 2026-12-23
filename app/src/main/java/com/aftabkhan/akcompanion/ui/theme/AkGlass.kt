package com.aftabkhan.akcompanion.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Machined ceramic panel surface (#11161F), crisp 1dp chamfered edge (#2E3B50),
 * and subtle inner top-edge highlight (#FFFFFF @ 6% alpha) for physical industrial depth.
 */
@Composable
fun Modifier.akGlassPanel(
    shape: Shape = AkShapes.Panel,
    borderColor: Color = akPalette().border,
    borderWidth: Dp = 1.dp,
    elevated: Boolean = false
): Modifier {
    val p = akPalette()
    val fill = if (elevated) p.chipFill else p.surface
    return this
        .clip(shape)
        .background(fill)
        .drawWithContent {
            drawContent()
            drawLine(
                color = p.topHighlight,
                start = Offset(0f, 1.dp.toPx()),
                end = Offset(size.width, 1.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
        }
        .border(width = borderWidth, color = borderColor, shape = shape)
}
