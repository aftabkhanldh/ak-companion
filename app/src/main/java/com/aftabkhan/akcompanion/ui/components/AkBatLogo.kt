package com.aftabkhan.akcompanion.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.aftabkhan.akcompanion.ui.theme.akPalette

/**
 * Custom architectural AK + ragged-winged stealth bat monogram rendered via Compose Canvas.
 * Matches the Web Preview SVG 1:1.
 */
@Composable
fun AkBatLogo(
    modifier: Modifier = Modifier,
    showScanAxes: Boolean = true
) {
    val palette = akPalette()

    Canvas(modifier = modifier) {
        val sx = size.width / 240f
        val sy = size.height / 112f

        withTransform({ scale(sx, sy, Offset.Zero) }) {
            // Outer ragged stealth bat silhouette
            val batPath = Path().apply {
                moveTo(120f, 17f)
                lineTo(112f, 31f); lineTo(106f, 23f); lineTo(100f, 39f)
                cubicTo(76f, 36f, 45f, 27f, 12f, 16f)
                cubicTo(26f, 36f, 33f, 50f, 18f, 67f)
                cubicTo(37f, 61f, 52f, 65f, 59f, 80f)
                cubicTo(69f, 68f, 83f, 68f, 92f, 84f)
                cubicTo(101f, 72f, 111f, 79f, 120f, 97f)
                cubicTo(129f, 79f, 139f, 72f, 148f, 84f)
                cubicTo(157f, 68f, 171f, 68f, 181f, 80f)
                cubicTo(188f, 65f, 203f, 61f, 222f, 67f)
                cubicTo(207f, 50f, 214f, 36f, 228f, 16f)
                cubicTo(195f, 27f, 164f, 36f, 140f, 39f)
                lineTo(134f, 23f); lineTo(128f, 31f)
                close()
            }

            drawPath(
                path = batPath,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF1B212A), Color(0xFF0A0D12), Color(0xFF181C24)),
                    start = Offset(18f, 18f),
                    end = Offset(222f, 96f)
                )
            )
            drawPath(
                path = batPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        palette.accentSecondary.copy(alpha = 0.88f),
                        palette.accent.copy(alpha = 0.98f),
                        palette.accentSecondary.copy(alpha = 0.85f)
                    ),
                    start = Offset(10f, 24f),
                    end = Offset(230f, 86f)
                ),
                style = Stroke(width = 1.6f, join = StrokeJoin.Miter)
            )

            // Wing rib telemetry hairlines
            val ribColor = palette.accentSecondary.copy(alpha = 0.24f)
            drawLine(ribColor, Offset(40f, 31f), Offset(67f, 53f), strokeWidth = 0.9f)
            drawLine(ribColor, Offset(67f, 53f), Offset(59f, 80f), strokeWidth = 0.9f)
            drawLine(ribColor, Offset(200f, 31f), Offset(173f, 53f), strokeWidth = 0.9f)
            drawLine(ribColor, Offset(173f, 53f), Offset(181f, 80f), strokeWidth = 0.9f)

            // Angular A glyph (left center)
            val glyphA = Path().apply {
                moveTo(84f, 71f); lineTo(108f, 33f); lineTo(116f, 33f)
                lineTo(116f, 71f); lineTo(107.5f, 71f); lineTo(107.5f, 47f)
                lineTo(93.5f, 71f); close()
            }
            drawPath(glyphA, color = Color(0xFFE6EDF4).copy(alpha = 0.94f))
            val cutoutA = Path().apply {
                moveTo(99f, 57f); lineTo(109f, 57f); lineTo(109f, 62.5f); lineTo(96f, 62.5f); close()
            }
            drawPath(cutoutA, color = Color(0xFF07090D))

            // Angular K glyph (right center)
            val glyphK = Path().apply {
                moveTo(123.5f, 33f); lineTo(131.5f, 33f); lineTo(131.5f, 50.5f)
                lineTo(149f, 33f); lineTo(158.5f, 33f); lineTo(139.5f, 52f)
                lineTo(160f, 71f); lineTo(148.5f, 71f); lineTo(131.5f, 54.5f)
                lineTo(131.5f, 71f); lineTo(123.5f, 71f); close()
            }
            drawPath(glyphK, color = palette.accent.copy(alpha = 0.96f))

            if (showScanAxes) {
                drawLine(palette.accent.copy(alpha = 0.6f), Offset(120f, 7f), Offset(120f, 17f), 1.2f)
                drawLine(palette.accent.copy(alpha = 0.6f), Offset(120f, 97f), Offset(120f, 107f), 1.2f)
                drawCircle(palette.accent, radius = 1.6f, center = Offset(119.5f, 24f))
            }
        }
    }
}
