package com.aftabkhan.akcompanion.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.aftabkhan.akcompanion.ui.theme.akPalette

/**
 * Custom geometric AK emblem — precision chamfered frame with angular A & K blades.
 * Strictly zero bat motifs.
 */
@Composable
fun AkLogo(
    modifier: Modifier = Modifier,
    showFrame: Boolean = true
) {
    val palette = akPalette()

    Canvas(modifier = modifier) {
        val sx = size.width / 108f
        val sy = size.height / 108f

        withTransform({ scale(sx, sy, Offset.Zero) }) {
            if (showFrame) {
                val frame = Path().apply {
                    moveTo(26f, 16f); lineTo(82f, 16f); lineTo(94f, 28f)
                    lineTo(94f, 80f); lineTo(82f, 92f); lineTo(26f, 92f)
                    lineTo(14f, 80f); lineTo(14f, 28f); close()
                }
                drawPath(frame, color = palette.surface.copy(alpha = 0.92f))
                drawPath(
                    frame,
                    color = palette.accent.copy(alpha = 0.45f),
                    style = Stroke(width = 1.6f, join = StrokeJoin.Miter)
                )
                // Precision opposite corner accents
                val tl = Path().apply {
                    moveTo(14f, 38f); lineTo(14f, 28f); lineTo(26f, 16f); lineTo(36f, 16f)
                }
                val br = Path().apply {
                    moveTo(94f, 70f); lineTo(94f, 80f); lineTo(82f, 92f); lineTo(72f, 92f)
                }
                drawPath(tl, color = palette.accentSecondary.copy(alpha = 0.85f), style = Stroke(width = 2.0f))
                drawPath(br, color = palette.accentSecondary.copy(alpha = 0.85f), style = Stroke(width = 2.0f))
            }

            // Sculpted geometric A blade
            val glyphA = Path().apply {
                moveTo(25f, 74f); lineTo(42.5f, 34f); lineTo(50f, 34f)
                lineTo(50f, 74f); lineTo(43.2f, 74f); lineTo(43.2f, 50.5f)
                lineTo(32.8f, 74f); close()
            }
            drawPath(glyphA, color = palette.textPrimary)

            // Crossbar accent slash on A
            val slashA = Path().apply {
                moveTo(35.2f, 61.5f); lineTo(47.2f, 61.5f)
                lineTo(45.5f, 66.2f); lineTo(33.2f, 66.2f); close()
            }
            drawPath(slashA, color = palette.accent)

            // Sculpted geometric K blade
            val glyphK = Path().apply {
                moveTo(56f, 34f); lineTo(62.8f, 34f); lineTo(62.8f, 51.8f)
                lineTo(76.4f, 34f); lineTo(84.4f, 34f); lineTo(69.2f, 53.6f)
                lineTo(85f, 74f); lineTo(76.2f, 74f); lineTo(62.8f, 56.4f)
                lineTo(62.8f, 74f); lineTo(56f, 74f); close()
            }
            drawPath(glyphK, color = palette.accent)

            // Hairline vertical index mark between A and K
            drawRect(
                color = palette.accentSecondary.copy(alpha = 0.9f),
                topLeft = Offset(52.2f, 30f),
                size = Size(1.6f, 7.5f)
            )
            drawRect(
                color = palette.textPrimary.copy(alpha = 0.3f),
                topLeft = Offset(52.2f, 70f),
                size = Size(1.6f, 6f)
            )
        }
    }
}
