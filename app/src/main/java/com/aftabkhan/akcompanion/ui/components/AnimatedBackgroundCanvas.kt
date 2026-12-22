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
import androidx.compose.ui.graphics.drawscope.rotate
import com.aftabkhan.akcompanion.core.model.BgStyle
import com.aftabkhan.akcompanion.core.model.EnvironmentTheme
import com.aftabkhan.akcompanion.ui.theme.paletteFor
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private data class DustMote(
    val x: Float,
    val y: Float,
    val r: Float,
    val speedX: Float,
    val speedY: Float,
    val alpha: Float,
    val phase: Float,
    val warm: Boolean
)

private data class DataStream(
    val xFrac: Float,
    val speed: Float,
    val length: Int,
    val phase: Float,
    val alpha: Float
)

@Composable
fun AnimatedBackgroundCanvas(
    theme: EnvironmentTheme,
    intensity: Float,
    modifier: Modifier = Modifier
) {
    val palette = paletteFor(theme)
    var time by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                    time += dt
                }
                last = now
            }
        }
    }

    val dust = remember {
        val rng = Random(2050)
        List(44) {
            DustMote(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                r = 0.8f + rng.nextFloat() * 1.8f,
                speedX = (rng.nextFloat() - 0.35f) * 0.008f,
                speedY = -0.004f - rng.nextFloat() * 0.008f,
                alpha = 0.14f + rng.nextFloat() * 0.45f,
                phase = rng.nextFloat() * 6.28f,
                warm = rng.nextFloat() > 0.55f
            )
        }
    }

    val streams = remember {
        val rng = Random(4049)
        List(20) { idx ->
            DataStream(
                xFrac = (idx + 0.5f) / 20f,
                speed = 0.08f + rng.nextFloat() * 0.14f,
                length = 7 + rng.nextInt(9),
                phase = rng.nextFloat(),
                alpha = 0.08f + rng.nextFloat() * 0.28f
            )
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val k = intensity.coerceIn(0f, 1f)

        // Base crushed obsidian vertical gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(palette.baseBg, palette.voidBg, Color(0xFF020304))
            )
        )
        if (k <= 0.01f) return@Canvas

        when (theme.bgStyle) {
            BgStyle.HOLLYWOOD -> {
                // Volumetric moonlight shafts from upper-left
                val drift1 = sin(time * 0.18f) * 40f
                val shaft1 = Path().apply {
                    moveTo(w * 0.06f + drift1, 0f)
                    lineTo(w * 0.28f + drift1, 0f)
                    lineTo(w * 0.72f + drift1, h * 0.92f)
                    lineTo(w * 0.26f + drift1, h * 0.92f)
                    close()
                }
                drawPath(
                    shaft1,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            palette.accentSecondary.copy(alpha = 0.09f * k),
                            Color.Transparent
                        ),
                        start = Offset(w * 0.15f, 0f),
                        end = Offset(w * 0.55f, h * 0.9f)
                    )
                )

                // Drifting volumetric dark mist pockets
                for (i in 0..3) {
                    val mx = (0.2f + i * 0.22f + sin(time * 0.12f + i * 1.7f) * 0.1f) * w
                    val my = (0.28f + (i % 2) * 0.35f + cos(time * 0.1f + i) * 0.07f) * h
                    val c = if (i % 2 == 0) palette.accentSecondary else palette.accent
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(c.copy(alpha = 0.075f * k), Color.Transparent),
                            center = Offset(mx, my),
                            radius = w * 0.55f
                        ),
                        radius = w * 0.55f,
                        center = Offset(mx, my)
                    )
                }

                // Antique bronze bottom horizon rim
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.accent.copy(alpha = 0.12f * k), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.98f),
                        radius = w * 0.85f
                    ),
                    radius = w * 0.85f,
                    center = Offset(w * 0.5f, h * 0.98f)
                )
            }

            BgStyle.MATRIX -> {
                val horizonY = h * 0.62f
                val vpX = w * 0.5f

                // Horizon cyan/emerald volumetric glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.accent.copy(alpha = 0.16f * k), Color.Transparent),
                        center = Offset(vpX, horizonY),
                        radius = w * 0.7f
                    ),
                    radius = w * 0.7f,
                    center = Offset(vpX, horizonY)
                )

                // Cascading encrypted vertical telemetry bars/segments
                streams.forEachIndexed { idx, s ->
                    if (idx % 3 == 1) return@forEachIndexed
                    val x = s.xFrac * w
                    val headFrac = (s.phase + time * s.speed * (0.4f + k * 0.6f)) % 1.35f - 0.25f
                    for (j in 0 until s.length) {
                        val y = (headFrac - j * 0.022f) * horizonY
                        if (y < 0f || y > horizonY) continue
                        val fade = (1f - j.toFloat() / s.length) * s.alpha * k
                        val segColor = if (j == 0) Color(0xFFD8FFF7).copy(alpha = fade * 2.1f)
                        else palette.accent.copy(alpha = fade)
                        drawLine(
                            color = segColor,
                            start = Offset(x, y),
                            end = Offset(x, y + 6f + (j % 3) * 2f),
                            strokeWidth = if (j == 0) 2.2f else 1.3f
                        )
                    }
                }

                // 3D perspective holographic grid floor
                clipRect(left = 0f, top = horizonY, right = w, bottom = h) {
                    drawLine(
                        palette.accent.copy(alpha = 0.30f * k),
                        Offset(0f, horizonY),
                        Offset(w, horizonY),
                        strokeWidth = 1.2f
                    )
                    for (i in -10..10) {
                        drawLine(
                            palette.accentSecondary.copy(alpha = 0.17f * k),
                            Offset(vpX + i * 16f, horizonY),
                            Offset(vpX + i * w * 0.16f, h + 16f),
                            strokeWidth = 1f
                        )
                    }
                    val scroll = (time * 0.42f * (0.4f + 0.6f * k)) % 1f
                    for (r in 0..11) {
                        val t = (r + scroll) / 12f
                        val p = t.pow(2.3f)
                        val y = horizonY + p * (h - horizonY + 18f)
                        drawLine(
                            palette.accent.copy(alpha = (0.04f + 0.20f * p) * k),
                            Offset(0f, y),
                            Offset(w, y),
                            strokeWidth = 1f
                        )
                    }
                }

                // Subtle expanding pulse ring at horizon
                val pulse = (time * 0.2f) % 1f
                drawOval(
                    color = palette.accent.copy(alpha = (1f - pulse) * 0.16f * k),
                    topLeft = Offset(vpX - (60f + pulse * w * 0.45f), horizonY - (14f + pulse * w * 0.1f)),
                    size = Size((60f + pulse * w * 0.45f) * 2f, (14f + pulse * w * 0.1f) * 2f),
                    style = Stroke(width = 1f)
                )

                // Optical micro-scanlines
                var sy = 0f
                while (sy < h) {
                    drawLine(Color.Black.copy(alpha = 0.10f * k), Offset(0f, sy), Offset(w, sy), strokeWidth = 1f)
                    sy += 6f
                }
            }

            BgStyle.RADAR -> {
                val center = Offset(w * 0.5f, h * 0.46f)
                val maxR = w * 0.65f
                for (i in 1..4) {
                    drawCircle(
                        palette.accent.copy(alpha = 0.08f * k),
                        radius = (maxR / 4f) * i,
                        center = center,
                        style = Stroke(1f)
                    )
                }
                rotate(degrees = (time * 20f) % 360f, pivot = center) {
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, palette.accent.copy(alpha = 0.16f * k)),
                            start = center,
                            end = Offset(center.x + maxR, center.y)
                        ),
                        start = center,
                        end = Offset(center.x + maxR, center.y),
                        strokeWidth = 2f
                    )
                }
            }

            BgStyle.STARFIELD, BgStyle.MIST -> {
                for (i in 0..3) {
                    val mx = (0.18f + i * 0.24f + sin(time * 0.14f + i * 1.4f) * 0.11f) * w
                    val my = (0.24f + (i % 2) * 0.4f + cos(time * 0.11f + i) * 0.08f) * h
                    val c = if (i % 2 == 0) palette.accent else palette.accentSecondary
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(c.copy(alpha = 0.09f * k), Color.Transparent),
                            center = Offset(mx, my),
                            radius = w * 0.62f
                        ),
                        radius = w * 0.62f,
                        center = Offset(mx, my)
                    )
                }
            }
        }

        // Floating atmospheric dust motes (except matrix pure stream look)
        if (theme.bgStyle != BgStyle.MATRIX) {
            dust.forEach { m ->
                val dx = ((m.x + time * m.speedX) % 1f + 1f) % 1f
                val dy = ((m.y + time * m.speedY) % 1f + 1f) % 1f
                val twinkle = 0.5f + 0.5f * sin(time * 1.5f + m.phase)
                val c = if (m.warm) palette.accent else palette.accentSecondary
                drawCircle(
                    color = c.copy(alpha = m.alpha * twinkle * k),
                    radius = m.r * density,
                    center = Offset(dx * w, dy * h)
                )
            }
        }

        // Filmic radial vignette for focus depth
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)),
                center = Offset(w * 0.5f, h * 0.42f),
                radius = maxOf(w, h) * 0.72f
            )
        )
    }
}
