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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.aftabkhan.akcompanion.core.model.AvatarType
import com.aftabkhan.akcompanion.core.model.VoiceState
import com.aftabkhan.akcompanion.ui.theme.AkPalette
import com.aftabkhan.akcompanion.ui.theme.akPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared high-craft renderer for all 8 futuristic Morph Avatars.
 * Lifecycle-aware: pauses frame loop automatically when app enters background.
 */
@Composable
fun MorphAvatarCanvas(
    avatarType: AvatarType,
    voiceState: VoiceState,
    audioLevel: Float,
    lowPowerMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = akPalette()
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
        val cx = size.width / 2f
        val cy = size.height / 2f
        val s = minOf(size.width, size.height) * 0.44f
        val t = if (lowPowerMode) 0f else time
        val amp = computeAmplitude(voiceState, t, audioLevel, lowPowerMode)
        val speed = when (voiceState) {
            VoiceState.THINKING -> 2.1f
            VoiceState.SPEAKING -> 1.65f
            VoiceState.LISTENING -> 1.35f
            VoiceState.CALM -> 0.55f
            VoiceState.IDLE -> 1.0f
        }
        drawMorphAvatar(avatarType, cx, cy, s, t, palette, voiceState, amp, speed)
    }
}

internal fun computeAmplitude(
    state: VoiceState,
    t: Float,
    audioLevel: Float,
    lowPowerMode: Boolean
): Float {
    if (lowPowerMode) return if (state == VoiceState.LISTENING || state == VoiceState.SPEAKING) audioLevel.coerceIn(0f, 0.8f) else 0.14f
    val breath = 0.5f + 0.5f * sin(t * if (state == VoiceState.CALM) 1.05f else 1.85f)
    return when (state) {
        VoiceState.SPEAKING -> (0.36f + abs(sin(t * 8.8f)) * 0.40f + audioLevel * 0.45f).coerceIn(0f, 1.15f)
        VoiceState.LISTENING -> (0.28f + audioLevel * 0.92f).coerceIn(0f, 1.15f)
        VoiceState.THINKING -> 0.28f + abs(sin(t * 4.0f)) * 0.34f
        VoiceState.CALM -> breath * 0.22f
        VoiceState.IDLE -> breath * 0.20f
    }
}

internal fun DrawScope.drawMorphAvatar(
    avatarType: AvatarType,
    cx: Float,
    cy: Float,
    s: Float,
    t: Float,
    p: AkPalette,
    state: VoiceState,
    amp: Float,
    speed: Float
) {
    val activeColor = when (state) {
        VoiceState.LISTENING -> p.accent
        VoiceState.THINKING -> p.accentSecondary
        VoiceState.SPEAKING -> p.accent
        VoiceState.CALM -> p.warning.copy(alpha = 0.85f)
        VoiceState.IDLE -> p.accent
    }

    when (avatarType) {
        AvatarType.RESONATOR -> drawResonatorCore(cx, cy, s, t, p, state, amp, speed, activeColor)
        AvatarType.BAT -> drawBatAvatar(cx, cy, s, t, p, state, amp, activeColor)
        AvatarType.HOLOGRAM -> drawHologramAvatar(cx, cy, s, t, p, amp, speed, activeColor)
        AvatarType.ORB -> drawOrbAvatar(cx, cy, s, t, p, state, amp, speed, activeColor)
        AvatarType.PRISM -> drawPrismAvatar(cx, cy, s, t, p, amp, speed, activeColor)
        AvatarType.POD -> drawPodAvatar(cx, cy, s, t, p, state, amp, activeColor)
        AvatarType.SINGULARITY -> drawSingularityAvatar(cx, cy, s, t, p, amp, speed, activeColor)
        AvatarType.HELIX -> drawHelixAvatar(cx, cy, s, t, p, amp, speed, activeColor)
    }
}

/* 1. RESONATOR (DEFAULT) — Layered Quantum Acoustic Core */
private fun DrawScope.drawResonatorCore(
    cx: Float,
    cy: Float,
    s: Float,
    t: Float,
    p: AkPalette,
    state: VoiceState,
    amp: Float,
    speed: Float,
    activeColor: Color
) {
    val coreScale = 1f + when (state) {
        VoiceState.LISTENING -> amp * 0.14f
        VoiceState.SPEAKING -> amp * 0.09f
        else -> sin(t * 1.6f) * 0.025f
    }

    withTransform({
        translate(cx, cy)
        scale(coreScale, coreScale, Offset.Zero)
    }) {
        // Subtle radial focal aura (confined strictly to central AI core)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    activeColor.copy(alpha = 0.24f + amp * 0.16f),
                    p.accentSecondary.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset.Zero,
                radius = s * 0.96f
            ),
            radius = s * 0.96f
        )

        // Outer chamfered octagon chassis ring
        val outerOct = Path().apply {
            val r = s * 0.78f
            for (i in 0 until 8) {
                val a = (i * 45.0 + 22.5) * PI / 180.0
                val px = (cos(a) * r).toFloat()
                val py = (sin(a) * r).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        rotate(degrees = t * (if (state == VoiceState.THINKING) 18f else 3f), pivot = Offset.Zero) {
            drawPath(outerOct, color = p.surface.copy(alpha = 0.45f))
            drawPath(outerOct, color = activeColor.copy(alpha = 0.28f), style = Stroke(width = 1.4f))
        }

        // Counter-rotating concentric arc segments
        val arcR1 = s * 0.64f
        rotate(degrees = t * speed * (if (state == VoiceState.THINKING) 48f else 14f), pivot = Offset.Zero) {
            for (i in 0 until 3) {
                drawArc(
                    color = activeColor.copy(alpha = 0.55f + amp * 0.2f),
                    startAngle = i * 120f,
                    sweepAngle = if (state == VoiceState.THINKING) 74f else 56f,
                    useCenter = false,
                    topLeft = Offset(-arcR1, -arcR1),
                    size = Size(arcR1 * 2f, arcR1 * 2f),
                    style = Stroke(width = maxOf(2f, s * 0.022f), cap = StrokeCap.Butt)
                )
            }
        }

        val arcR2 = s * 0.51f
        rotate(degrees = -t * speed * (if (state == VoiceState.THINKING) 62f else 20f), pivot = Offset.Zero) {
            for (i in 0 until 4) {
                drawArc(
                    color = p.accentSecondary.copy(alpha = 0.52f),
                    startAngle = i * 90f + 16f,
                    sweepAngle = 44f,
                    useCenter = false,
                    topLeft = Offset(-arcR2, -arcR2),
                    size = Size(arcR2 * 2f, arcR2 * 2f),
                    style = Stroke(width = maxOf(1.5f, s * 0.015f))
                )
            }
        }

        // Synchronized radial harmonic bars (speaking & listening responsive)
        val count = 36
        val baseBarR = s * 0.36f
        for (i in 0 until count) {
            val ang = (i.toFloat() / count) * (2f * PI.toFloat())
            val wave = abs(sin(ang * 4f + t * 5.2f)) * 0.6f + abs(sin(ang * 7f - t * 3.1f)) * 0.4f
            val len = s * (0.035f + wave * (0.04f + amp * 0.14f))
            drawLine(
                color = (if (i % 3 == 0) p.accentSecondary else activeColor).copy(alpha = 0.35f + wave * 0.5f),
                start = Offset(cos(ang) * baseBarR, sin(ang) * baseBarR),
                end = Offset(cos(ang) * (baseBarR + len), sin(ang) * (baseBarR + len)),
                strokeWidth = maxOf(1.5f, s * 0.014f),
                cap = StrokeCap.Round
            )
        }

        // Matte obsidian inner core disc
        val coreR = s * 0.31f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF1A283A), p.surface, Color(0xFF020408)),
                center = Offset(-coreR * 0.28f, -coreR * 0.28f),
                radius = coreR * 1.35f
            ),
            radius = coreR
        )
        drawCircle(
            color = activeColor.copy(alpha = 0.72f),
            radius = coreR,
            style = Stroke(width = maxOf(1.6f, s * 0.016f))
        )

        // Central luminous iris diamond
        val irisR = s * (0.11f + amp * 0.045f)
        val diamond = Path().apply {
            moveTo(0f, -irisR * 1.25f)
            lineTo(irisR * 0.95f, 0f)
            lineTo(0f, irisR * 1.25f)
            lineTo(-irisR * 0.95f, 0f)
            close()
        }
        drawPath(
            diamond,
            brush = Brush.radialGradient(
                colors = listOf(p.textPrimary, activeColor, p.accentSecondary.copy(alpha = 0.3f)),
                center = Offset.Zero,
                radius = irisR * 1.4f
            )
        )
    }
}

/* 2. BAT — Selectable armored stealth-wing avatar (named strictly "Bat") */
private fun DrawScope.drawBatAvatar(
    cx: Float,
    cy: Float,
    s: Float,
    t: Float,
    p: AkPalette,
    state: VoiceState,
    amp: Float,
    activeColor: Color
) {
    val hoverY = sin(t * 1.4f) * s * 0.03f
    val flapDeg = sin(t * if (state == VoiceState.SPEAKING) 4.6f else 1.5f) * (2f + amp * 4f)

    withTransform({ translate(cx, cy + hoverY) }) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(activeColor.copy(alpha = 0.18f + amp * 0.12f), Color.Transparent),
                Offset.Zero,
                s * 0.92f
            ),
            radius = s * 0.92f
        )

        for (side in listOf(-1f, 1f)) {
            withTransform({
                scale(side, 1f, Offset.Zero)
                rotate(flapDeg, Offset.Zero)
            }) {
                val wing = Path().apply {
                    moveTo(s * 0.13f, -s * 0.12f)
                    lineTo(s * 0.44f, -s * 0.25f)
                    lineTo(s * 0.88f, -s * 0.42f)
                    lineTo(s * 0.72f, -s * 0.08f)
                    lineTo(s * 0.84f, s * 0.11f)
                    lineTo(s * 0.57f, s * 0.06f)
                    lineTo(s * 0.48f, s * 0.25f)
                    lineTo(s * 0.27f, s * 0.15f)
                    lineTo(s * 0.15f, s * 0.30f)
                    close()
                }
                drawPath(
                    wing,
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF1D2735), p.surface, Color(0xFF060A10)),
                        Offset.Zero,
                        Offset(s * 0.86f, s * 0.25f)
                    )
                )
                drawPath(
                    wing,
                    color = activeColor.copy(alpha = 0.65f),
                    style = Stroke(maxOf(1.4f, s * 0.016f), join = StrokeJoin.Miter)
                )
                // Internal bevel panel line
                drawLine(p.accentSecondary.copy(alpha = 0.35f), Offset(s * 0.18f, -s * 0.04f), Offset(s * 0.64f, -s * 0.20f), 1.2f)
                drawLine(p.accentSecondary.copy(alpha = 0.25f), Offset(s * 0.20f, s * 0.06f), Offset(s * 0.50f, s * 0.02f), 1.0f)
            }
        }

        val chassis = Path().apply {
            moveTo(0f, -s * 0.27f); lineTo(-s * 0.11f, -s * 0.44f); lineTo(-s * 0.20f, -s * 0.16f)
            lineTo(-s * 0.22f, s * 0.11f); lineTo(-s * 0.10f, s * 0.31f); lineTo(0f, s * 0.44f)
            lineTo(s * 0.10f, s * 0.31f); lineTo(s * 0.22f, s * 0.11f); lineTo(s * 0.20f, -s * 0.16f)
            lineTo(s * 0.11f, -s * 0.44f); close()
        }
        drawPath(chassis, Brush.verticalGradient(listOf(Color(0xFF233042), p.surface, Color(0xFF070B11))))
        drawPath(chassis, p.textPrimary.copy(alpha = 0.42f), style = Stroke(maxOf(1.3f, s * 0.014f)))

        // Precision optic slits
        for (side in listOf(-1f, 1f)) {
            val eye = Path().apply {
                moveTo(side * s * 0.045f, -s * 0.03f)
                val curveY = if (state == VoiceState.CALM) -s * 0.01f else -s * (0.068f + amp * 0.016f)
                quadraticTo(side * s * 0.095f, curveY, side * s * 0.148f, -s * 0.056f)
            }
            drawPath(eye, activeColor, style = Stroke(maxOf(2.2f, s * 0.034f), cap = StrokeCap.Round))
        }
        drawRect(
            color = activeColor.copy(alpha = 0.65f + amp * 0.3f),
            topLeft = Offset(-s * 0.018f, s * 0.12f),
            size = Size(s * 0.036f, s * (0.14f + amp * 0.04f))
        )
    }
}

/* 3. HOLOGRAM — Volumetric sculpted neural projection */
private fun DrawScope.drawHologramAvatar(
    cx: Float,
    cy: Float,
    s: Float,
    t: Float,
    p: AkPalette,
    amp: Float,
    speed: Float,
    activeColor: Color
) {
    val hoverY = sin(t * 1.6f) * s * 0.025f
    withTransform({ translate(cx, cy + hoverY) }) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(activeColor.copy(alpha = 0.22f + amp * 0.14f), Color.Transparent),
                Offset.Zero,
                s * 0.90f
            ),
            radius = s * 0.90f
        )

        // Two precision tilted telemetry rings
        for (r in 0..1) {
            val tilt = (if (r == 0) 14f else -17f) + sin(t * 0.5f + r) * 4f
            val rx = s * (0.70f + r * 0.10f)
            val ry = s * (0.15f + r * 0.04f)
            rotate(tilt, Offset.Zero) {
                drawOval(
                    color = (if (r == 0) activeColor else p.accentSecondary).copy(alpha = 0.42f),
                    topLeft = Offset(-rx, s * 0.06f - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(1.3f)
                )
                val a = t * (if (r == 0) 1.3f else -1.0f) * speed
                drawCircle(
                    p.textPrimary,
                    radius = maxOf(2.4f, s * 0.024f),
                    center = Offset(cos(a) * rx, s * 0.06f + sin(a) * ry)
                )
            }
        }

        // Sculpted volumetric head/shoulder scan planes
        val slices = 22
        val top = -s * 0.54f
        val height = s * 1.04f
        for (i in 0 until slices) {
            val u = i.toFloat() / (slices - 1)
            val y = top + u * height
            val w = when {
                u < 0.12f -> sin((u / 0.12f) * (PI / 2f).toFloat()) * 0.27f
                u < 0.40f -> 0.27f + sin(((u - 0.12f) / 0.28f) * PI.toFloat()) * 0.11f
                u < 0.66f -> 0.35f - ((u - 0.40f) / 0.26f) * 0.18f
                u < 0.78f -> 0.17f + ((u - 0.66f) / 0.12f) * 0.04f
                else -> 0.21f + ((u - 0.78f) / 0.22f) * 0.30f
            }
            val rx = w * s * (1f + sin(t * 4.5f + i * 0.45f) * 0.014f * (amp + 0.15f))
            val ry = rx * 0.21f
            val wave = 0.5f + 0.5f * sin(t * 3.4f - u * 6.5f)
            drawOval(
                color = activeColor.copy(alpha = 0.20f + wave * (0.40f + amp * 0.24f)),
                topLeft = Offset(-rx, y - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(1.3f)
            )
        }

        // Minimal vertical meridian curves
        for (f in listOf(-0.48f, 0f, 0.48f)) {
            val meridian = Path().apply {
                moveTo(0f, top)
                quadraticTo(f * s * 0.62f, -s * 0.04f, f * s * 0.42f, s * 0.48f)
            }
            drawPath(meridian, color = p.accentSecondary.copy(alpha = 0.30f), style = Stroke(1.0f))
        }

        // Crisp ocular apertures
        drawRect(p.textPrimary, Offset(-s * 0.15f, -s * 0.10f), Size(s * 0.095f, s * 0.028f))
        drawRect(p.textPrimary, Offset(s * 0.055f, -s * 0.10f), Size(s * 0.095f, s * 0.028f))
    }
}

/* 4. ORB — Obsidian Glass Optical Sphere */
private fun DrawScope.drawOrbAvatar(
    cx: Float,
    cy: Float,
    s: Float,
    t: Float,
    p: AkPalette,
    state: VoiceState,
    amp: Float,
    speed: Float,
    activeColor: Color
) {
    val r = s * (0.46f + amp * 0.045f)
    withTransform({ translate(cx, cy + sin(t * 1.4f) * s * 0.02f) }) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(activeColor.copy(alpha = 0.24f + amp * 0.14f), Color.Transparent),
                Offset.Zero,
                s * 0.90f
            ),
            radius = s * 0.90f
        )

        listOf(
            Triple(0.74f, 0.22f, 20f),
            Triple(0.66f, 0.19f, -34f),
            Triple(0.82f, 0.13f, 5f)
        ).forEachIndexed { idx, (rxF, ryF, tilt) ->
            rotate(tilt + t * speed * (if (idx % 2 == 0) 14f else -12f), Offset.Zero) {
                drawOval(
                    color = (if (idx == 0) activeColor else p.accentSecondary).copy(alpha = 0.42f),
                    topLeft = Offset(-s * rxF, -s * ryF),
                    size = Size(s * rxF * 2f, s * ryF * 2f),
                    style = Stroke(1.3f)
                )
            }
        }

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF283A52), p.surface, Color(0xFF030509), activeColor.copy(alpha = 0.45f)),
                center = Offset(-r * 0.30f, -r * 0.32f),
                radius = r * 1.32f
            ),
            radius = r
        )

        for (side in listOf(-1f, 1f)) {
            val spread = side * r * 0.34f
            val h = if (state == VoiceState.CALM) -r * 0.06f else r * (0.10f + amp * 0.05f)
            val eye = Path().apply {
                moveTo(spread - r * 0.09f, 0f)
                quadraticTo(spread, -h, spread + r * 0.09f, 0f)
            }
            drawPath(eye, activeColor, style = Stroke(maxOf(2.2f, s * 0.04f), cap = StrokeCap.Round))
        }
    }
}

/* 5. PRISM — Faceted Crystal Octahedron */
private fun DrawScope.drawPrismAvatar(
    cx: Float,
    cy: Float,
    s: Float,
    t: Float,
    p: AkPalette,
    amp: Float,
    speed: Float,
    activeColor: Color
) {
    val rotY = t * 0.72f * speed
    val rotX = 0.40f + sin(t * 0.45f) * 0.16f
    val verts = listOf(
        floatArrayOf(0f, -1f, 0f), floatArrayOf(1f, 0f, 0f), floatArrayOf(0f, 0f, 1f),
        floatArrayOf(-1f, 0f, 0f), floatArrayOf(0f, 0f, -1f), floatArrayOf(0f, 1f, 0f)
    )
    val faces = listOf(
        intArrayOf(0, 1, 2), intArrayOf(0, 2, 3), intArrayOf(0, 3, 4), intArrayOf(0, 4, 1),
        intArrayOf(5, 2, 1), intArrayOf(5, 3, 2), intArrayOf(5, 4, 3), intArrayOf(5, 1, 4)
    )
    val scale = s * (0.56f + amp * 0.04f)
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
            brush = Brush.radialGradient(listOf(activeColor.copy(alpha = 0.28f + amp * 0.18f), Color.Transparent), Offset.Zero, s * 0.72f),
            radius = s * 0.72f
        )
        faces.sortedBy { (pv[it[0]].third + pv[it[1]].third + pv[it[2]].third) / 3f }.forEachIndexed { idx, f ->
            val a = pv[f[0]]; val b = pv[f[1]]; val c = pv[f[2]]
            val z = (a.third + b.third + c.third) / 3f
            val path = Path().apply {
                moveTo(a.first, a.second); lineTo(b.first, b.second); lineTo(c.first, c.second); close()
            }
            drawPath(
                path,
                color = if (idx % 2 == 0) p.surface.copy(alpha = 0.78f) else p.accentSecondary.copy(alpha = 0.20f)
            )
            drawPath(
                path,
                color = if (z > 0f) activeColor.copy(alpha = 0.72f) else p.accentSecondary.copy(alpha = 0.34f),
                style = Stroke(maxOf(1.2f, s * 0.015f))
            )
        }
        drawCircle(p.textPrimary, radius = maxOf(3f, s * 0.05f))
    }
}

/* 6. POD — Levitating Visor Drone */
private fun DrawScope.drawPodAvatar(
    cx: Float,
    cy: Float,
    s: Float,
    t: Float,
    p: AkPalette,
    state: VoiceState,
    amp: Float,
    activeColor: Color
) {
    withTransform({ translate(cx, cy + sin(t * 1.5f) * s * 0.03f) }) {
        drawOval(
            brush = Brush.radialGradient(listOf(activeColor.copy(alpha = 0.26f + amp * 0.16f), Color.Transparent), Offset(0f, s * 0.44f), s * 0.42f),
            topLeft = Offset(-s * 0.42f, s * 0.30f),
            size = Size(s * 0.84f, s * 0.26f)
        )
        val hull = Path().apply {
            moveTo(-s * 0.38f, -s * 0.28f); lineTo(s * 0.38f, -s * 0.28f)
            lineTo(s * 0.58f, -s * 0.06f); lineTo(s * 0.50f, s * 0.20f)
            lineTo(s * 0.20f, s * 0.30f); lineTo(-s * 0.20f, s * 0.30f)
            lineTo(-s * 0.50f, s * 0.20f); lineTo(-s * 0.58f, -s * 0.06f)
            close()
        }
        drawPath(hull, Brush.verticalGradient(listOf(Color(0xFF213044), p.surface, Color(0xFF070A10))))
        drawPath(hull, activeColor.copy(alpha = 0.55f), style = Stroke(maxOf(1.4f, s * 0.016f)))

        drawRoundRect(
            color = Color(0xFF020407),
            topLeft = Offset(-s * 0.40f, -s * 0.075f),
            size = Size(s * 0.80f, s * 0.14f),
            cornerRadius = CornerRadius(s * 0.05f)
        )
        for (i in 0 until 9) {
            val dist = abs(i - 4) / 4f
            val scan = if (state == VoiceState.THINKING) (sin(t * 7f - i * 0.7f) * 0.5f + 0.5f)
            else (1f - dist * 0.65f) * (0.45f + amp * 0.55f)
            val sx = -s * 0.28f + i * s * 0.07f
            val sh = s * (0.025f + scan * 0.042f)
            drawRect(
                color = activeColor.copy(alpha = (0.30f + scan * 0.70f).coerceIn(0f, 1f)),
                topLeft = Offset(sx - s * 0.018f, -sh / 2f),
                size = Size(s * 0.036f, sh)
            )
        }
    }
}

/* 7. SINGULARITY — Relativistic Accretion Core */
private fun DrawScope.drawSingularityAvatar(
    cx: Float,
    cy: Float,
    s: Float,
    t: Float,
    p: AkPalette,
    amp: Float,
    speed: Float,
    activeColor: Color
) {
    val bhR = s * (0.29f + amp * 0.02f)
    val diskW = s * 0.82f
    val diskH = s * 0.19f
    withTransform({ translate(cx, cy) }) {
        drawCircle(
            brush = Brush.radialGradient(listOf(activeColor.copy(alpha = 0.44f + amp * 0.2f), p.accentSecondary.copy(alpha = 0.12f), Color.Transparent), Offset.Zero, s * 0.72f),
            radius = s * 0.72f
        )
        rotate(-11f, Offset.Zero) {
            drawOval(
                color = p.accentSecondary.copy(alpha = 0.46f),
                topLeft = Offset(-diskW, -diskH),
                size = Size(diskW * 2f, diskH * 2f),
                style = Stroke(maxOf(3.2f, s * 0.052f))
            )
        }
        drawCircle(Color(0xFF000000), radius = bhR)
        drawCircle(activeColor.copy(alpha = 0.80f), radius = bhR, style = Stroke(maxOf(1.4f, s * 0.016f)))
        rotate(-11f, Offset.Zero) {
            drawArc(
                color = activeColor,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(-diskW, -diskH),
                size = Size(diskW * 2f, diskH * 2f),
                style = Stroke(maxOf(2.6f, s * 0.044f))
            )
            // Smooth orbital light dash instead of stray specs
            val a = t * 1.1f * speed
            drawArc(
                color = p.textPrimary.copy(alpha = 0.82f),
                startAngle = ((a * 57f) % 150f),
                sweepAngle = 28f,
                useCenter = false,
                topLeft = Offset(-diskW * 0.96f, -diskH * 0.96f),
                size = Size(diskW * 1.92f, diskH * 1.92f),
                style = Stroke(maxOf(1.6f, s * 0.02f), cap = StrokeCap.Round)
            )
        }
    }
}

/* 8. HELIX — Interlocking Gyroscopic Rings */
private fun DrawScope.drawHelixAvatar(
    cx: Float,
    cy: Float,
    s: Float,
    t: Float,
    p: AkPalette,
    amp: Float,
    speed: Float,
    activeColor: Color
) {
    withTransform({ translate(cx, cy) }) {
        drawCircle(
            brush = Brush.radialGradient(listOf(activeColor.copy(alpha = 0.30f + amp * 0.18f), Color.Transparent), Offset.Zero, s * 0.62f),
            radius = s * 0.62f
        )
        listOf(
            Triple(0.68f, 0.26f, activeColor),
            Triple(0.54f, 0.54f, p.accentSecondary),
            Triple(0.42f, 0.20f, p.textPrimary.copy(alpha = 0.72f))
        ).forEachIndexed { idx, (rxF, ryF, col) ->
            rotate(t * speed * (if (idx % 2 == 0) 30f else -38f) + idx * 58f, Offset.Zero) {
                drawOval(
                    color = col.copy(alpha = 0.62f),
                    topLeft = Offset(-s * rxF, -s * ryF),
                    size = Size(s * rxF * 2f, s * ryF * 2f),
                    style = Stroke(maxOf(1.4f, s * 0.02f))
                )
            }
        }
        // Smooth interlocking sine helix curves
        val strandA = Path()
        val strandB = Path()
        val steps = 20
        for (i in 0..steps) {
            val u = i.toFloat() / steps
            val y = -s * 0.34f + u * s * 0.68f
            val x = sin(t * 2.5f * speed + u * 5.2f) * s * 0.16f
            if (i == 0) {
                strandA.moveTo(x, y); strandB.moveTo(-x, y)
            } else {
                strandA.lineTo(x, y); strandB.lineTo(-x, y)
            }
        }
        drawPath(strandA, activeColor.copy(alpha = 0.85f), style = Stroke(maxOf(1.6f, s * 0.02f), cap = StrokeCap.Round))
        drawPath(strandB, p.accentSecondary.copy(alpha = 0.80f), style = Stroke(maxOf(1.6f, s * 0.02f), cap = StrokeCap.Round))
        drawCircle(p.textPrimary, s * (0.075f + amp * 0.022f))
    }
}
