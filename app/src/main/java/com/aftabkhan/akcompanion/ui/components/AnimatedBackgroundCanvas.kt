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
 * Clean atmospheric backdrop — strictly zero stray floating dots.
 * Automatically pauses frame updates when the app moves below Lifecycle.State.STARTED.
 */
@Composable
fun AnimatedBackgroundCanvas(
    theme: EnvironmentTheme,
    intensity: Float,
    lowPowerMode: Boolean,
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
        val k = (if (lowPowerMode) intensity * 0.45f else intensity).coerceIn(0f, 1f)

        // Pure obsidian foundation
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(palette.voidBg, palette.surface.copy(alpha = 0.28f), palette.voidBg)
            )
        )
        if (k <= 0.01f) return@Canvas

        when (theme.bgStyle) {
            BgStyle.VOID -> {
                // Deep OLED center depth wash with subtle cyan & violet atmospheric planes
                val cx1 = w * (0.28f + sin(time * 0.14f) * 0.06f)
                val cy1 = h * (0.30f + cos(time * 0.11f) * 0.04f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.accent.copy(alpha = 0.065f * k), Color.Transparent),
                        center = Offset(cx1, cy1),
                        radius = w * 0.72f
                    ),
                    radius = w * 0.72f,
                    center = Offset(cx1, cy1)
                )
                val cx2 = w * (0.76f + cos(time * 0.12f) * 0.06f)
                val cy2 = h * (0.58f + sin(time * 0.13f) * 0.05f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.accentSecondary.copy(alpha = 0.06f * k), Color.Transparent),
                        center = Offset(cx2, cy2),
                        radius = w * 0.72f
                    ),
                    radius = w * 0.72f,
                    center = Offset(cx2, cy2)
                )
                // Precision horizon line fading at edges
                val hy = h * 0.68f
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, palette.accent.copy(alpha = 0.11f * k), Color.Transparent)
                    ),
                    start = Offset(0f, hy),
                    end = Offset(w, hy),
                    strokeWidth = 1f
                )
            }

            BgStyle.NOIR -> {
                // Cinematic angled light shaft + soft bottom rim horizon
                val drift = sin(time * 0.16f) * 30f
                val shaft = Path().apply {
                    moveTo(w * 0.08f + drift, 0f)
                    lineTo(w * 0.34f + drift, 0f)
                    lineTo(w * 0.74f + drift, h * 0.88f)
                    lineTo(w * 0.24f + drift, h * 0.88f)
                    close()
                }
                drawPath(
                    shaft,
                    brush = Brush.linearGradient(
                        colors = listOf(palette.accentSecondary.copy(alpha = 0.075f * k), Color.Transparent),
                        start = Offset(w * 0.2f, 0f),
                        end = Offset(w * 0.55f, h * 0.88f)
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.accent.copy(alpha = 0.09f * k), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.96f),
                        radius = w * 0.9f
                    ),
                    radius = w * 0.9f,
                    center = Offset(w * 0.5f, h * 0.96f)
                )
            }

            BgStyle.CIPHER -> {
                val horizonY = h * 0.64f
                val vpX = w * 0.5f

                // Horizon volumetric wash
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.accent.copy(alpha = 0.11f * k), Color.Transparent),
                        center = Offset(vpX, horizonY),
                        radius = w * 0.68f
                    ),
                    radius = w * 0.68f,
                    center = Offset(vpX, horizonY)
                )

                // Restrained encrypted depth lines (clean vertical bars, zero noisy specks)
                val lanes = 12
                for (i in 0 until lanes) {
                    if (i % 3 == 1) continue
                    val x = ((i + 0.5f) / lanes) * w
                    val frac = ((time * (0.09f + (i % 3) * 0.03f) + i * 0.21f) % 1.25f) - 0.2f
                    val yStart = (frac * horizonY).coerceIn(0f, horizonY)
                    val yEnd = ((frac + 0.14f) * horizonY).coerceIn(0f, horizonY)
                    if (yEnd > yStart) {
                        drawLine(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, palette.accent.copy(alpha = 0.18f * k)),
                                startY = yStart,
                                endY = yEnd
                            ),
                            start = Offset(x, yStart),
                            end = Offset(x, yEnd),
                            strokeWidth = 1.1f
                        )
                    }
                }

                // 3D perspective holographic floor grid
                clipRect(left = 0f, top = horizonY, right = w, bottom = h) {
                    drawLine(
                        palette.accent.copy(alpha = 0.26f * k),
                        Offset(0f, horizonY),
                        Offset(w, horizonY),
                        strokeWidth = 1f
                    )
                    for (i in -8..8) {
                        drawLine(
                            palette.accentSecondary.copy(alpha = 0.14f * k),
                            Offset(vpX + i * 18f, horizonY),
                            Offset(vpX + i * w * 0.17f, h + 16f),
                            strokeWidth = 0.9f
                        )
                    }
                    val scroll = (time * 0.32f * (0.35f + 0.65f * k)) % 1f
                    for (r in 0..9) {
                        val t = (r + scroll) / 10f
                        val p = t.pow(2.25f)
                        val y = horizonY + p * (h - horizonY + 18f)
                        drawLine(
                            palette.accent.copy(alpha = (0.03f + 0.18f * p) * k),
                            Offset(0f, y),
                            Offset(w, y),
                            strokeWidth = 0.9f
                        )
                    }
                }

                // Subtle expanding horizon ring
                val pulse = (time * 0.18f) % 1f
                val rx = 64f + pulse * w * 0.44f
                val ry = rx * 0.18f
                drawOval(
                    color = palette.accent.copy(alpha = (1f - pulse) * 0.12f * k),
                    topLeft = Offset(vpX - rx, horizonY - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = 1f)
                )
            }

            BgStyle.SWEEP -> {
                val sweepX = (((time * 0.08f) % 1.8f) - 0.4f) * w
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, palette.accent.copy(alpha = 0.065f * k), Color.Transparent),
                        start = Offset(sweepX - w * 0.25f, 0f),
                        end = Offset(sweepX + w * 0.25f, h)
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.accentSecondary.copy(alpha = 0.06f * k), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.44f),
                        radius = w * 0.72f
                    ),
                    radius = w * 0.72f,
                    center = Offset(w * 0.5f, h * 0.44f)
                )
            }

            BgStyle.AMBIENT -> {
                val mx1 = w * (0.3f + sin(time * 0.12f) * 0.08f)
                val my1 = h * (0.32f + cos(time * 0.10f) * 0.05f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.accent.copy(alpha = 0.075f * k), Color.Transparent),
                        center = Offset(mx1, my1),
                        radius = w * 0.75f
                    ),
                    radius = w * 0.75f,
                    center = Offset(mx1, my1)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.accentSecondary.copy(alpha = 0.055f * k), Color.Transparent),
                        center = Offset(w * 0.72f, h * 0.65f),
                        radius = w * 0.75f
                    ),
                    radius = w * 0.75f,
                    center = Offset(w * 0.72f, h * 0.65f)
                )
            }
        }
    }
}
