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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.aftabkhan.akcompanion.core.model.AvatarType
import com.aftabkhan.akcompanion.core.model.VoiceState
import com.aftabkhan.akcompanion.ui.theme.AkPalette
import com.aftabkhan.akcompanion.ui.theme.akPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MorphAvatarCanvas(
    avatarType: AvatarType,
    voiceState: VoiceState,
    audioLevel: Float,
    withVisualizerRing: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = akPalette()
    var time by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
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

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = minOf(size.width, size.height) * 0.48f
        val s = if (withVisualizerRing) outerR * 0.72f else outerR * 0.90f

        val breath = 0.5f + 0.5f * sin(time * if (voiceState == VoiceState.SUKOON) 1.1f else 1.9f)
        val synthAmp = when (voiceState) {
            VoiceState.SPEAKING -> (0.35f + abs(sin(time * 9f)) * 0.45f + audioLevel * 0.5f).coerceIn(0f, 1.2f)
            VoiceState.LISTENING -> (0.35f + audioLevel * 0.95f).coerceIn(0f, 1.2f)
            VoiceState.THINKING -> 0.30f + abs(sin(time * 4.2f)) * 0.38f
            VoiceState.SUKOON -> breath * 0.25f
            VoiceState.IDLE -> breath * 0.22f
        }
        val speed = when (voiceState) {
            VoiceState.THINKING -> 2.1f
            VoiceState.SPEAKING -> 1.7f
            VoiceState.LISTENING -> 1.4f
            VoiceState.SUKOON -> 0.55f
            VoiceState.IDLE -> 1.0f
        }

        if (withVisualizerRing) {
            drawAudioRing(cx, cy, outerR, time, palette, voiceState, synthAmp)
        }

        val eyeColor = if (voiceState == VoiceState.LISTENING) Color(0xFF7EF0D6) else palette.accent

        when (avatarType) {
            AvatarType.BAT_MECH_CORE -> drawBatMechCore(cx, cy, s, time, palette, voiceState, synthAmp, eyeColor)
            AvatarType.HOLOGRAM_ENTITY -> drawHologramEntity(cx, cy, s, time, palette, synthAmp, speed, eyeColor)
            AvatarType.SENTIENT_ORB -> drawSentientOrb(cx, cy, s, time, palette, voiceState, synthAmp, speed, eyeColor)
            AvatarType.HOLOGRAPHIC_PRISM -> drawPrism(cx, cy, s, time, palette, synthAmp, speed)
            AvatarType.STEALTH_POD -> drawStealthPod(cx, cy, s, time, palette, voiceState, synthAmp, eyeColor)
            AvatarType.QUANTUM_SINGULARITY -> drawSingularity(cx, cy, s, time, palette, synthAmp, speed)
            AvatarType.CHRONOS_HELIX -> drawChronosHelix(cx, cy, s, time, palette, synthAmp, speed)
        }
    }
}

private fun DrawScope.drawAudioRing(
    cx: Float,
    cy: Float,
    outerR: Float,
    t: Float,
    p: AkPalette,
    state: VoiceState,
    amp: Float
) {
    val baseR = outerR * 0.86f
    drawCircle(p.accentSecondary.copy(alpha = 0.14f), radius = baseR, center = Offset(cx, cy), style = Stroke(1.2f))

    rotate(degrees = t * if (state == VoiceState.THINKING) 110f else 14f, pivot = Offset(cx, cy)) {
        drawArc(
            color = p.accent.copy(alpha = if (state == VoiceState.THINKING) 0.58f else 0.30f),
            startAngle = -25f,
            sweepAngle = 78f,
            useCenter = false,
            topLeft = Offset(cx - baseR - 6f, cy - baseR - 6f),
            size = Size((baseR + 6f) * 2f, (baseR + 6f) * 2f),
            style = Stroke(1.5f)
        )
    }

    val bars = 56
    for (i in 0 until bars) {
        val a = (i.toFloat() / bars) * (2f * PI.toFloat()) - (PI.toFloat() / 2f)
        val wave = (sin(a * 6f + t * 4f) * 0.5f + sin(a * 11f - t * 2.5f) * 0.35f + 0.5f).coerceIn(0f, 1.3f)
        val len = 3f + wave * 18f * (0.22f + amp * 0.9f)
        val r0 = baseR + 10f
        val r1 = r0 + len
        drawLine(
            color = (if (i % 2 == 0) p.accent else p.accentSecondary).copy(alpha = 0.18f + wave * 0.42f * (0.3f + amp)),
            start = Offset(cx + cos(a) * r0, cy + sin(a) * r0),
            end = Offset(cx + cos(a) * r1, cy + sin(a) * r1),
            strokeWidth = 1.6f
        )
    }
}

private fun DrawScope.drawBatMechCore(
    cx: Float,
    cy: Float,
    s: Float,
    t: Float,
    p: AkPalette,
    state: VoiceState,
    amp: Float,
    eyeColor: Color
) {
    val hoverY = sin(t * 1.5f) * s * 0.03f
    val flapDeg = sin(t * if (state == VoiceState.SPEAKING) 5.2f else 1.7f) * (2.5f + amp * 4f)

    withTransform({ translate(cx, cy + hoverY) }) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(p.accent.copy(alpha = 0.18f + amp * 0.12f), Color.Transparent),
                center = Offset.Zero,
                radius = s * 0.92f
            ),
            radius = s * 0.92f,
            center = Offset.Zero
        )

        for (side in listOf(-1f, 1f)) {
            withTransform({
                scale(side, 1f, Offset.Zero)
                rotate(flapDeg, Offset.Zero)
            }) {
                val wing = Path().apply {
                    moveTo(s * 0.14f, -s * 0.13f)
                    lineTo(s * 0.44f, -s * 0.26f)
                    lineTo(s * 0.88f, -s * 0.42f)
                    lineTo(s * 0.72f, -s * 0.10f)
                    lineTo(s * 0.82f, s * 0.09f)
                    lineTo(s * 0.56f, s * 0.05f)
                    lineTo(s * 0.48f, s * 0.24f)
                    lineTo(s * 0.28f, s * 0.14f)
                    lineTo(s * 0.16f, s * 0.28f)
                    close()
                }
                drawPath(
                    wing,
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF1E242F), Color(0xFF0B0E14), Color(0xFF141922)),
                        Offset.Zero,
                        Offset(s * 0.85f, s * 0.25f)
                    )
                )
                drawPath(wing, p.accent.copy(alpha = 0.58f + amp * 0.25f), style = Stroke(maxOf(1.2f, s * 0.016f)))
                drawLine(p.accentSecondary.copy(alpha = 0.35f), Offset(s * 0.19f, -s * 0.04f), Offset(s * 0.62f, -s * 0.19f), 1.2f)
            }
        }

        val cowl = Path().apply {
            moveTo(0f, -s * 0.28f)
            lineTo(-s * 0.11f, -s * 0.44f)
            lineTo(-s * 0.20f, -s * 0.16f)
            lineTo(-s * 0.22f, s * 0.10f)
            lineTo(-s * 0.10f, s * 0.30f)
            lineTo(0f, s * 0.44f)
            lineTo(s * 0.10f, s * 0.30f)
            lineTo(s * 0.22f, s * 0.10f)
            lineTo(s * 0.20f, -s * 0.16f)
            lineTo(s * 0.11f, -s * 0.44f)
            close()
        }
        drawPath(
            cowl,
            brush = Brush.verticalGradient(listOf(Color(0xFF262D3A), Color(0xFF0C0F15), Color(0xFF1A1F29)))
        )
        drawPath(cowl, p.accentSecondary.copy(alpha = 0.55f), style = Stroke(maxOf(1.2f, s * 0.014f)))

        // Minimal curved light-eyes
        for (side in listOf(-1f, 1f)) {
            val eye = Path().apply {
                moveTo(side * s * 0.045f, -s * 0.035f)
                val midY = if (state == VoiceState.SUKOON) -s * 0.015f else -s * (0.07f + amp * 0.015f)
                quadraticTo(side * s * 0.095f, midY, side * s * 0.15f, -s * 0.06f)
            }
            drawPath(eye, eyeColor.copy(alpha = 0.94f), style = Stroke(maxOf(2f, s * 0.036f), cap = StrokeCap.Round))
        }

        // Reactor slit
        drawRect(
            color = p.accent.copy(alpha = 0.55f + amp * 0.4f),
            topLeft = Offset(-s * 0.018f, s * 0.12f),
            size = Size(s * 0.036f, s * (0.14f + amp * 0.04f))
        )
    }
}

private fun DrawScope.drawHologramEntity(
    cx: Float,
    cy: Float,
    s: Float,
    t: Float,
    p: AkPalette,
    amp: Float,
    speed: Float,
    holoColor: Color
) {
    val hoverY = sin(t * 1.7f) * s * 0.03f
    withTransform({ translate(cx, cy + hoverY) }) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(holoColor.copy(alpha = 0.24f + amp * 0.14f), Color.Transparent),
                Offset.Zero,
                s * 0.85f
            ),
            radius = s * 0.85f,
            center = Offset.Zero
        )

        // Orbital data rings
        for (r in 0..1) {
            val tilt = (if (r == 0) 14f else -18f) + sin(t * 0.5f + r) * 5f
            val rx = s * (0.68f + r * 0.10f)
            val ry = s * (0.16f + r * 0.04f)
            rotate(tilt, Offset.Zero) {
                drawOval(
                    color = (if (r == 0) holoColor else p.accentSecondary).copy(alpha = 0.34f + amp * 0.2f),
                    topLeft = Offset(-rx, s * 0.04f - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(1.3f)
                )
                val a = t * (if (r == 0) 1.4f else -1.1f) * speed
                drawCircle(
                    Color(0xFFE6FFFA),
                    radius = maxOf(2f, s * 0.025f),
                    center = Offset(cos(a) * rx, s * 0.04f + sin(a) * ry)
                )
            }
        }

        // Volumetric horizontal scan-line head silhouette
        val slices = 20
        val top = -s * 0.54f
        val h = s * 1.06f
        for (i in 0 until slices) {
            val u = i.toFloat() / (slices - 1)
            val y = top + u * h
            val w = when {
                u < 0.12f -> sin((u / 0.12f) * (PI / 2f).toFloat()) * 0.28f
                u < 0.42f -> 0.28f + sin(((u - 0.12f) / 0.30f) * PI.toFloat()) * 0.11f
                u < 0.68f -> 0.36f - ((u - 0.42f) / 0.26f) * 0.19f
                u < 0.78f -> 0.17f + ((u - 0.68f) / 0.10f) * 0.04f
                else -> 0.21f + ((u - 0.78f) / 0.22f) * 0.28f
            }
            val rx = w * s * (1f + sin(t * 5f + i * 0.5f) * 0.015f * (amp + 0.2f))
            val ry = rx * 0.22f
            val scan = 0.5f + 0.5f * sin(t * 3.6f - u * 7f)
            drawOval(
                color = holoColor.copy(alpha = 0.18f + scan * (0.36f + amp * 0.24f)),
                topLeft = Offset(-rx, y - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(1.2f)
            )
        }

        // Neural eyes
        drawRect(Color(0xFFE6FFFC), Offset(-s * 0.15f, -s * 0.09f), Size(s * 0.09f, s * 0.025f))
        drawRect(Color(0xFFE6FFFC), Offset(s * 0.06f, -s * 0.09f), Size(s * 0.09f, s * 0.025f))
    }
}

private fun DrawScope.drawSentientOrb(
    cx: Float,
    cy: Float,
    s: Float,
    t: Float,
    p: AkPalette,
    state: VoiceState,
    amp: Float,
    speed: Float,
    eyeColor: Color
) {
    val r = s * (0.45f + amp * 0.035f)
    withTransform({ translate(cx, cy + sin(t * 1.4f) * s * 0.02f) }) {
        drawCircle(
            brush = Brush.radialGradient(listOf(p.accent.copy(alpha = 0.22f + amp * 0.14f), Color.Transparent), Offset.Zero, s * 0.88f),
            radius = s * 0.88f
        )

        listOf(
            Triple(0.72f, 0.22f, 20f),
            Triple(0.66f, 0.20f, -35f),
            Triple(0.80f, 0.14f, 4f)
        ).forEachIndexed { idx, (rxF, ryF, baseTilt) ->
            rotate(baseTilt + t * speed * (if (idx % 2 == 0) 14f else -12f), Offset.Zero) {
                drawOval(
                    color = (if (idx == 0) p.accent else p.accentSecondary).copy(alpha = 0.34f + amp * 0.18f),
                    topLeft = Offset(-s * rxF, -s * ryF),
                    size = Size(s * rxF * 2f, s * ryF * 2f),
                    style = Stroke(1.3f)
                )
            }
        }

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF27303E), Color(0xFF0C0F15), Color(0xFF040507), p.accent.copy(alpha = 0.45f)),
                center = Offset(-r * 0.32f, -r * 0.32f),
                radius = r * 1.3f
            ),
            radius = r
        )

        for (side in listOf(-1f, 1f)) {
            val spread = side * r * 0.34f
            val h = if (state == VoiceState.SUKOON) -r * 0.06f else r * (0.10f + amp * 0.05f)
            val eye = Path().apply {
                moveTo(spread - r * 0.09f, 0f)
                quadraticTo(spread, -h, spread + r * 0.09f, 0f)
            }
            drawPath(eye, eyeColor, style = Stroke(maxOf(2f, s * 0.04f), cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawPrism(
    cx: Float,
    cy: Float,
    s: Float,
    t: Float,
    p: AkPalette,
    amp: Float,
    speed: Float
) {
    val rotY = t * 0.72f * speed
    val rotX = 0.42f + sin(t * 0.45f) * 0.18f
    val verts = listOf(
        floatArrayOf(0f, -1f, 0f), floatArrayOf(1f, 0f, 0f), floatArrayOf(0f, 0f, 1f),
        floatArrayOf(-1f, 0f, 0f), floatArrayOf(0f, 0f, -1f), floatArrayOf(0f, 1f, 0f)
    )
    val faces = listOf(
        intArrayOf(0, 1, 2), intArrayOf(0, 2, 3), intArrayOf(0, 3, 4), intArrayOf(0, 4, 1),
        intArrayOf(5, 2, 1), intArrayOf(5, 3, 2), intArrayOf(5, 4, 3), intArrayOf(5, 1, 4)
    )
    val scale = s * (0.52f + amp * 0.03f)
    val pv = verts.map { v ->
        val x1 = v[0] * cos(rotY) - v[2] * sin(rotY)
        val z1 = v[0] * sin(rotY) + v[2] * cos(rotY)
        val y2 = v[1] * cos(rotX) - z1 * sin(rotX)
        val z2 = v[1] * sin(rotX) + z1 * cos(rotX)
        val persp = 3.2f / (3.2f - z2)
        Triple(x1 * scale * persp, y2 * scale * persp, z2)
    }

    withTransform({ translate(cx, cy + sin(t * 1.4f) * s * 0.025f) }) {
        drawCircle(
            brush = Brush.radialGradient(listOf(p.accent.copy(alpha = 0.30f + amp * 0.2f), Color.Transparent), Offset.Zero, s * 0.65f),
            radius = s * 0.65f
        )
        faces.sortedBy { (pv[it[0]].third + pv[it[1]].third + pv[it[2]].third) / 3f }.forEachIndexed { idx, f ->
            val a = pv[f[0]]; val b = pv[f[1]]; val c = pv[f[2]]
            val z = (a.third + b.third + c.third) / 3f
            val path = Path().apply {
                moveTo(a.first, a.second); lineTo(b.first, b.second); lineTo(c.first, c.second); close()
            }
            drawPath(
                path,
                color = if (idx % 2 == 0) Color(0xFF0E131B).copy(alpha = 0.68f) else p.accentSecondary.copy(alpha = 0.16f)
            )
            drawPath(
                path,
                color = if (z > 0f) p.accent.copy(alpha = 0.62f + amp * 0.2f) else p.accentSecondary.copy(alpha = 0.28f),
                style = Stroke(maxOf(1.1f, s * 0.014f))
            )
        }
        drawCircle(Color(0xFFF0F6FF), radius = maxOf(2.5f, s * 0.045f))
    }
}

private fun DrawScope.drawStealthPod(
    cx: Float,
    cy: Float,
    s: Float,
    t: Float,
    p: AkPalette,
    state: VoiceState,
    amp: Float,
    opticColor: Color
) {
    withTransform({ translate(cx, cy + sin(t * 1.6f) * s * 0.035f) }) {
        drawOval(
            brush = Brush.radialGradient(listOf(p.accentSecondary.copy(alpha = 0.28f + amp * 0.18f), Color.Transparent), Offset(0f, s * 0.42f), s * 0.42f),
            topLeft = Offset(-s * 0.42f, s * 0.28f),
            size = Size(s * 0.84f, s * 0.28f)
        )
        val hull = Path().apply {
            moveTo(-s * 0.36f, -s * 0.28f); lineTo(s * 0.36f, -s * 0.28f)
            lineTo(s * 0.56f, -s * 0.06f); lineTo(s * 0.48f, s * 0.20f)
            lineTo(s * 0.20f, s * 0.30f); lineTo(-s * 0.20f, s * 0.30f)
            lineTo(-s * 0.48f, s * 0.20f); lineTo(-s * 0.56f, -s * 0.06f)
            close()
        }
        drawPath(hull, Brush.verticalGradient(listOf(Color(0xFF222834), Color(0xFF0B0E14), Color(0xFF141922))))
        drawPath(hull, p.accent.copy(alpha = 0.45f), style = Stroke(maxOf(1.2f, s * 0.016f)))

        drawRoundRect(
            color = Color(0xFF040507),
            topLeft = Offset(-s * 0.38f, -s * 0.07f),
            size = Size(s * 0.76f, s * 0.13f),
            cornerRadius = CornerRadius(s * 0.065f)
        )
        for (i in 0 until 9) {
            val dist = abs(i - 4) / 4f
            val scan = if (state == VoiceState.THINKING) (sin(t * 7f - i * 0.7f) * 0.5f + 0.5f)
            else (1f - dist * 0.65f) * (0.45f + amp * 0.55f)
            val sx = -s * 0.28f + i * s * 0.07f
            val sh = s * (0.022f + scan * 0.036f)
            drawRect(
                color = opticColor.copy(alpha = (0.25f + scan * 0.75f).coerceIn(0f, 1f)),
                topLeft = Offset(sx - s * 0.018f, -sh / 2f),
                size = Size(s * 0.036f, sh)
            )
        }
    }
}

private fun DrawScope.drawSingularity(
    cx: Float,
    cy: Float,
    s: Float,
    t: Float,
    p: AkPalette,
    amp: Float,
    speed: Float
) {
    val bhR = s * (0.28f + amp * 0.02f)
    val diskW = s * 0.78f
    val diskH = s * 0.18f
    withTransform({ translate(cx, cy) }) {
        drawCircle(
            brush = Brush.radialGradient(listOf(p.accent.copy(alpha = 0.52f + amp * 0.2f), Color.Transparent), Offset.Zero, s * 0.68f),
            radius = s * 0.68f
        )
        rotate(-10f, Offset.Zero) {
            drawOval(
                color = p.accent.copy(alpha = 0.40f),
                topLeft = Offset(-diskW, -diskH),
                size = Size(diskW * 2f, diskH * 2f),
                style = Stroke(maxOf(3f, s * 0.05f))
            )
        }
        drawCircle(Color(0xFF010102), radius = bhR)
        drawCircle(p.accent.copy(alpha = 0.76f), radius = bhR, style = Stroke(maxOf(1.2f, s * 0.016f)))
        rotate(-10f, Offset.Zero) {
            drawArc(
                color = p.accent,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(-diskW, -diskH),
                size = Size(diskW * 2f, diskH * 2f),
                style = Stroke(maxOf(2.4f, s * 0.042f))
            )
            for (i in 0..11) {
                val a = t * (0.7f + (i % 3) * 0.2f) * speed + i * 0.52f
                if (sin(a) < 0f) continue
                drawCircle(
                    Color(0xFFFFF4E0).copy(alpha = 0.72f),
                    radius = maxOf(1.2f, s * 0.016f),
                    center = Offset(cos(a) * diskW * 0.85f, sin(a) * diskH * 0.9f)
                )
            }
        }
    }
}

private fun DrawScope.drawChronosHelix(
    cx: Float,
    cy: Float,
    s: Float,
    t: Float,
    p: AkPalette,
    amp: Float,
    speed: Float
) {
    withTransform({ translate(cx, cy) }) {
        drawCircle(
            brush = Brush.radialGradient(listOf(p.accent.copy(alpha = 0.34f + amp * 0.22f), Color.Transparent), Offset.Zero, s * 0.58f),
            radius = s * 0.58f
        )
        listOf(
            Triple(0.64f, 0.26f, p.accent),
            Triple(0.52f, 0.52f, p.accentSecondary),
            Triple(0.40f, 0.20f, Color(0xFFD7E2EE))
        ).forEachIndexed { idx, (rxF, ryF, col) ->
            rotate(t * speed * (if (idx % 2 == 0) 32f else -42f) + idx * 60f, Offset.Zero) {
                drawOval(
                    color = col.copy(alpha = 0.60f),
                    topLeft = Offset(-s * rxF, -s * ryF),
                    size = Size(s * rxF * 2f, s * ryF * 2f),
                    style = Stroke(maxOf(1.2f, s * 0.02f))
                )
            }
        }
        for (i in -3..3) {
            val y = i * s * 0.075f
            val x = sin(t * 2.4f * speed + i * 0.8f) * s * 0.14f
            drawCircle(p.accent.copy(alpha = 0.78f), maxOf(1.5f, s * 0.019f), Offset(x, y))
            drawCircle(p.accentSecondary.copy(alpha = 0.65f), maxOf(1.5f, s * 0.019f), Offset(-x, y))
        }
        drawCircle(Color(0xFFF0F5FF), s * (0.08f + amp * 0.02f))
    }
}
