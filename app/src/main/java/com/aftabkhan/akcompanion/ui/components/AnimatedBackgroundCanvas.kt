package com.aftabkhan.akcompanion.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.aftabkhan.akcompanion.core.model.BgStyle
import com.aftabkhan.akcompanion.core.model.EnvironmentTheme
import com.aftabkhan.akcompanion.ui.theme.paletteFor
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Fluid 60fps atmospheric backdrop with zero stray dots or glitch specks.
 */
@Composable
fun AnimatedBackgroundCanvas(
    theme: EnvironmentTheme,
    intensity: Float,
    lowPowerMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = paletteFor(theme)
    val lifecycleOwner = LocalLifecycleOwner.current
    var time by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(lifecycleOwner, lowPowerMode) {
        if (lowPowerMode) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var last = 0L
            while (true) {
                withFrameNanos { now ->
                    if (last != 0L) {
                        time += ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                    }
                    last = now
                }
            }
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val k = (if (lowPowerMode) intensity * 0.55f else intensity).coerceIn(0f, 1f)

        // Deep Obsidian Canvas
        drawRect(color = palette.voidBg)

        // Ambient Vignette Depth radial overhead spotlight
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(palette.ambientBg, palette.voidBg),
                center = Offset(w * 0.5f, h * 0.28f),
                radius = maxOf(w, h) * 0.78f
            )
        )
        if (k <= 0.01f) return@Canvas

        when (theme.bgStyle) {
            BgStyle.CHRONO -> {
                val breathe = 0.5f + 0.5f * sin(time * 0.45f)
                // Warm tungsten overhead & behind-core volumetric depth
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = (0.055f + 0.025f * breathe) * k),
                            palette.accentSecondary.copy(alpha = 0.025f * k),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, h * 0.34f),
                        radius = w * 0.85f
                    ),
                    radius = w * 0.85f,
                    center = Offset(w * 0.5f, h * 0.34f)
                )
                // Ultra-subtle machined vertical axis vignette
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f)),
                        startY = h * 0.55f,
                        endY = h
                    )
                )
            }

            BgStyle.VOID -> {
                val cx1 = w * (0.30f + sin(time * 0.16f) * 0.06f)
                val cy1 = h * (0.28f + cos(time * 0.14f) * 0.04f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(palette.accent.copy(alpha = 0.08f * k), Color.Transparent),
                        Offset(cx1, cy1),
                        w * 0.74f
                    ),
                    radius = w * 0.74f,
                    center = Offset(cx1, cy1)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(palette.accentSecondary.copy(alpha = 0.07f * k), Color.Transparent),
                        Offset(w * 0.74f, h * 0.56f),
                        w * 0.72f
                    ),
                    radius = w * 0.72f,
                    center = Offset(w * 0.74f, h * 0.56f)
                )
            }

            BgStyle.NOIR -> {
                val drift = sin(time * 0.18f) * 30f
                val shaft = Path().apply {
                    moveTo(w * 0.08f + drift, 0f)
                    lineTo(w * 0.36f + drift, 0f)
                    lineTo(w * 0.74f + drift, h * 0.88f)
                    lineTo(w * 0.22f + drift, h * 0.88f)
                    close()
                }
                drawPath(
                    shaft,
                    brush = Brush.linearGradient(
                        listOf(palette.accentSecondary.copy(alpha = 0.075f * k), Color.Transparent),
                        Offset(w * 0.2f, 0f),
                        Offset(w * 0.55f, h * 0.88f)
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(palette.accent.copy(alpha = 0.09f * k), Color.Transparent),
                        Offset(w * 0.5f, h * 0.94f),
                        w * 0.9f
                    ),
                    radius = w * 0.9f,
                    center = Offset(w * 0.5f, h * 0.94f)
                )
            }

            BgStyle.CIPHER -> {
                val horizonY = h * 0.64f
                val vpX = w * 0.5f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(palette.accent.copy(alpha = 0.12f * k), Color.Transparent),
                        Offset(vpX, horizonY),
                        w * 0.68f
                    ),
                    radius = w * 0.68f,
                    center = Offset(vpX, horizonY)
                )
                for (i in 0 until 12) {
                    if (i % 3 == 1) continue
                    val x = ((i + 0.5f) / 12f) * w
                    val frac = ((time * (0.09f + (i % 3) * 0.03f) + i * 0.21f) % 1.25f) - 0.2f
                    val y0 = (frac * horizonY).coerceIn(0f, horizonY)
                    val y1 = ((frac + 0.14f) * horizonY).coerceIn(0f, horizonY)
                    if (y1 > y0) {
                        drawLine(
                            brush = Brush.verticalGradient(listOf(Color.Transparent, palette.accent.copy(alpha = 0.18f * k)), y0, y1),
                            start = Offset(x, y0),
                            end = Offset(x, y1),
                            strokeWidth = 1.1f
                        )
                    }
                }
                clipRect(0f, horizonY, w, h) {
                    drawLine(palette.accent.copy(alpha = 0.26f * k), Offset(0f, horizonY), Offset(w, horizonY), 1f)
                    for (i in -8..8) {
                        drawLine(palette.accentSecondary.copy(alpha = 0.14f * k), Offset(vpX + i * 18f, horizonY), Offset(vpX + i * w * 0.17f, h + 16f), 0.9f)
                    }
                    val scroll = (time * 0.34f * (0.4f + 0.6f * k)) % 1f
                    for (r in 0..9) {
                        val p = ((r + scroll) / 10f).pow(2.25f)
                        val y = horizonY + p * (h - horizonY + 18f)
                        drawLine(palette.accent.copy(alpha = (0.03f + 0.18f * p) * k), Offset(0f, y), Offset(w, y), 0.9f)
                    }
                }
                val pulse = (time * 0.2f) % 1f
                val rx = 64f + pulse * w * 0.44f
                val ry = rx * 0.18f
                drawOval(palette.accent.copy(alpha = (1f - pulse) * 0.12f * k), Offset(vpX - rx, horizonY - ry), Size(rx * 2f, ry * 2f), style = Stroke(1f))
            }

            BgStyle.SWEEP -> {
                val sweepX = (((time * 0.08f) % 1.8f) - 0.4f) * w
                drawRect(
                    brush = Brush.linearGradient(
                        listOf(Color.Transparent, palette.accent.copy(alpha = 0.065f * k), Color.Transparent),
                        Offset(sweepX - w * 0.25f, 0f),
                        Offset(sweepX + w * 0.25f, h)
                    )
                )
            }

            BgStyle.AMBIENT -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(palette.accent.copy(alpha = 0.075f * k), Color.Transparent),
                        Offset(w * (0.3f + sin(time * 0.14f) * 0.08f), h * 0.32f),
                        w * 0.75f
                    ),
                    radius = w * 0.75f,
                    center = Offset(w * (0.3f + sin(time * 0.14f) * 0.08f), h * 0.32f)
                )
            }
        }
    }
}
