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
 * Full 60fps fluid renderer for the flagship Kinetic Astrolabe and all selectable morph avatars.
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
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var last = 0L
            while (true) {
                withFrameNanos { now ->
                    if (last != 0L) {
                        val scale = if (lowPowerMode) 0.45f else 1f
                        time += ((now - last) / 1_000_000_000f).coerceAtMost(0.05f) * scale
                    }
                    last = now
                }
            }
        }
    }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val s = minOf(size.width, size.height) * 0.46f
        val amp = computeAmplitude(voiceState, time, audioLevel)
        val speed = when (voiceState) {
            VoiceState.THINKING -> 2.35f
            VoiceState.SPEAKING -> 1.6f
            VoiceState.LISTENING -> 1.35f
            VoiceState.CALM -> 0.65f
            VoiceState.IDLE -> 1.0f
        }
        drawMorphAvatar(avatarType, cx, cy, s, time, palette, voiceState, amp, speed)
    }
}

internal fun computeAmplitude(
    state: VoiceState,
    t: Float,
    audioLevel: Float
): Float {
    val breath = 0.5f + 0.5f * sin(t * if (state == VoiceState.CALM) 1.05f else 1.75f)
    return when (state) {
        VoiceState.SPEAKING -> (0.42f + abs(sin(t * 9.2f)) * 0.42f + audioLevel * 0.45f).coerceIn(0f, 1.25f)
        VoiceState.LISTENING -> (0.30f + audioLevel * 0.95f + breath * 0.14f).coerceIn(0f, 1.25f)
        VoiceState.THINKING -> 0.34f + abs(sin(t * 4.4f)) * 0.30f
        VoiceState.CALM -> breath * 0.24f
        VoiceState.IDLE -> breath * 0.28f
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
        VoiceState.THINKING -> p.accentSecondary
        VoiceState.LISTENING -> p.accent
        VoiceState.SPEAKING -> p.accent
        else -> p.accent
    }

    when (avatarType) {
        AvatarType.ASTROLABE -> drawKineticAstrolabe(cx, cy, s, t, p, state, amp, speed)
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

/**
 * Flagship Hero — Machined Swiss Cyber-Horology Kinetic Astrolabe Core.
 */
internal fun DrawScope.drawKineticAstrolabe(
    cx: Float,
    cy: Float,
    s: Float,
    t: Float,
    p: AkPalette,
    state: VoiceState,
    amp: Float,
    speed: Float
) {
    val gold = p.accent
    val cyan = p.accentSecondary
    val thinkingShimmer = state == VoiceState.THINKING
    val nucleusPulse = 1f + when (state) {
        VoiceState.LISTENING -> amp * 0.22f
        VoiceState.SPEAKING -> amp * 0.16f
        else -> sin(t * 1.65f) * 0.055f
    }

    withTransform({ translate(cx, cy) }) {
        // 1. Deep volumetric halo behind astrolabe
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (thinkingShimmer) cyan else gold).copy(alpha = 0.19f + amp * 0.12f),
                    gold.copy(alpha = 0.07f),
                    Color.Transparent
                ),
                center = Offset.Zero,
                radius = s * 1.08f
            ),
            radius = s * 1.08f
        )

        // 2. Outer precision engraved brushed-titanium bezel ring
        val bezelR = s * 0.94f
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color(0xFF2B3442),
                    Color(0xFF7C8A9E),
                    Color(0xFF181F29),
                    Color(0xFF536073),
                    Color(0xFF2B3442),
                    Color(0xFF8B9AAF),
                    Color(0xFF181F29),
                    Color(0xFF2B3442)
                )
            ),
            radius = bezelR,
            style = Stroke(width = maxOf(5f, s * 0.048f))
        )
        // Thin machined inner lip on bezel
        drawCircle(
            color = Color(0xFF1A222E),
            radius = bezelR - maxOf(5f, s * 0.042f),
            style = Stroke(width = 1.6f)
        )
        drawCircle(
            color = gold.copy(alpha = 0.24f),
            radius = bezelR + maxOf(3f, s * 0.024f),
            style = Stroke(width = 1.0f)
        )

        // 360° engraved degree ticks & cardinal notches
        val tickCount = 72
        for (i in 0 until tickCount) {
            val a = (i * 5.0 - 90.0) * PI / 180.0
            val cardinal = i % 18 == 0
            val major = i % 6 == 0
            val rIn = bezelR - (if (cardinal) s * 0.11f else if (major) s * 0.08f else s * 0.055f)
            val rOut = bezelR - s * 0.028f
            val col = when {
                cardinal -> gold.copy(alpha = 0.92f)
                major -> Color(0xFF9FB0C7).copy(alpha = 0.72f)
                else -> Color(0xFF4D5C72).copy(alpha = 0.45f)
            }
            drawLine(
                color = col,
                start = Offset(cos(a).toFloat() * rIn, sin(a).toFloat() * rIn),
                end = Offset(cos(a).toFloat() * rOut, sin(a).toFloat() * rOut),
                strokeWidth = if (cardinal) 2.2f else if (major) 1.4f else 0.9f
            )
        }

        // Subtle outer tracking arc shimmering during Thinking/Listening
        val trackR = s * 0.82f
        rotate(degrees = t * speed * (if (thinkingShimmer) 54f else 11f), pivot = Offset.Zero) {
            drawArc(
                color = (if (thinkingShimmer) cyan else gold).copy(alpha = if (thinkingShimmer) 0.78f else 0.34f),
                startAngle = -38f,
                sweepAngle = if (thinkingShimmer) 88f else 54f,
                useCenter = false,
                topLeft = Offset(-trackR, -trackR),
                size = Size(trackR * 2f, trackR * 2f),
                style = Stroke(width = 1.8f, cap = StrokeCap.Butt)
            )
            drawArc(
                color = Color(0xFF8A99B0).copy(alpha = 0.30f),
                startAngle = 142f,
                sweepAngle = 52f,
                useCenter = false,
                topLeft = Offset(-trackR, -trackR),
                size = Size(trackR * 2f, trackR * 2f),
                style = Stroke(width = 1.2f, cap = StrokeCap.Butt)
            )
        }

        // 3. Layered counter-rotating 3D-projected gyroscopic rings
        // Ring A — Brushed Dark Titanium gimbal
        val rxA = s * 0.76f
        val ryA = s * (0.29f + sin(t * 0.55f * speed) * 0.08f)
        rotate(degrees = 24f + t * 18f * speed, pivot = Offset.Zero) {
            drawOval(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF1F2733), Color(0xFF8E9FB6), Color(0xFF283242), Color(0xFF6B7B93)),
                    start = Offset(-rxA, -ryA),
                    end = Offset(rxA, ryA)
                ),
                topLeft = Offset(-rxA, -ryA),
                size = Size(rxA * 2f, ryA * 2f),
                style = Stroke(width = maxOf(4.2f, s * 0.042f))
            )
            // Specular highlight arc on brushed titanium ring
            drawArc(
                color = Color(0xFFF3F7FC).copy(alpha = 0.42f),
                startAngle = -55f,
                sweepAngle = 56f,
                useCenter = false,
                topLeft = Offset(-rxA, -ryA),
                size = Size(rxA * 2f, ryA * 2f),
                style = Stroke(width = 1.6f, cap = StrokeCap.Round)
            )
            // Precision gear tooth markers
            for (k in 0 until 8) {
                val a = (k * 45.0) * PI / 180.0
                val px = cos(a).toFloat() * rxA
                val py = sin(a).toFloat() * ryA
                drawCircle(Color(0xFF0A0F16), radius = maxOf(2f, s * 0.016f), center = Offset(px, py))
                drawCircle(gold.copy(alpha = 0.55f), radius = maxOf(1f, s * 0.008f), center = Offset(px, py))
            }
        }

        // Ring B — Matte Carbon + Ice Cyan Micro-Accent gimbal
        val rxB = s * 0.64f
        val ryB = s * (0.38f + cos(t * 0.68f * speed) * 0.11f)
        rotate(degrees = -38f - t * 26f * speed, pivot = Offset.Zero) {
            drawOval(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF141A24), Color(0xFF475469), Color(0xFF10151E), Color(0xFF63D2FF).copy(alpha = 0.55f)),
                    start = Offset(-rxB, ryB),
                    end = Offset(rxB, -ryB)
                ),
                topLeft = Offset(-rxB, -ryB),
                size = Size(rxB * 2f, ryB * 2f),
                style = Stroke(width = maxOf(3.2f, s * 0.032f))
            )
            // Cold ice-cyan arc sweep
            drawArc(
                color = cyan.copy(alpha = if (thinkingShimmer) 0.9f else 0.52f),
                startAngle = 110f,
                sweepAngle = if (thinkingShimmer) 92f else 54f,
                useCenter = false,
                topLeft = Offset(-rxB, -ryB),
                size = Size(rxB * 2f, ryB * 2f),
                style = Stroke(width = 1.9f, cap = StrokeCap.Round)
            )
        }

        // Ring C — Warm Tungsten-Gold inner horology ring
        val rxC = s * 0.50f
        val ryC = s * (0.24f + abs(sin(t * 0.85f * speed)) * 0.18f)
        rotate(degrees = 62f + t * 38f * speed, pivot = Offset.Zero) {
            drawOval(
                brush = Brush.linearGradient(
                    colors = listOf(gold.copy(alpha = 0.25f), gold, Color(0xFF8C6B38), gold.copy(alpha = 0.92f)),
                    start = Offset(-rxC, -ryC),
                    end = Offset(rxC, ryC)
                ),
                topLeft = Offset(-rxC, -ryC),
                size = Size(rxC * 2f, ryC * 2f),
                style = Stroke(width = maxOf(2.4f, s * 0.025f))
            )
            drawArc(
                color = Color(0xFFFFF4DC).copy(alpha = 0.72f),
                startAngle = 200f,
                sweepAngle = 44f,
                useCenter = false,
                topLeft = Offset(-rxC, -ryC),
                size = Size(rxC * 2f, ryC * 2f),
                style = Stroke(width = 1.4f, cap = StrokeCap.Round)
            )
        }

        // Acoustic expansion ring on Listening / Speaking
        if (state == VoiceState.LISTENING || state == VoiceState.SPEAKING) {
            val pulseR = s * (0.34f + amp * 0.34f)
            drawCircle(
                color = (if (state == VoiceState.LISTENING) cyan else gold).copy(alpha = (0.34f * amp).coerceIn(0f, 0.45f)),
                radius = pulseR,
                style = Stroke(width = 1.5f)
            )
        }

        // 4. Multi-layered luminous tungsten-white & warm gold central energy nucleus
        val coreGlowR = s * 0.38f * nucleusPulse
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    gold.copy(alpha = 0.56f),
                    (if (thinkingShimmer) cyan else gold).copy(alpha = 0.22f),
                    Color.Transparent
                ),
                center = Offset.Zero,
                radius = coreGlowR
            ),
            radius = coreGlowR
        )

        val coreOuterR = s * 0.165f * nucleusPulse
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFFFE5B4),
                    gold,
                    Color(0xFF422F15)
                ),
                center = Offset(-coreOuterR * 0.18f, -coreOuterR * 0.18f),
                radius = coreOuterR * 1.15f
            ),
            radius = coreOuterR
        )
        drawCircle(
            color = Color(0xFFFFF8E7).copy(alpha = 0.85f),
            radius = coreOuterR * 0.42f
        )
    }
}

/* 2. RESONATOR */
private fun DrawScope.drawResonatorCore(
    cx: Float, cy: Float, s: Float, t: Float, p: AkPalette,
    state: VoiceState, amp: Float, speed: Float, activeColor: Color
) {
    val coreScale = 1f + if (state == VoiceState.LISTENING) amp * 0.12f else sin(t * 1.6f) * 0.03f
    withTransform({ translate(cx, cy); scale(coreScale, coreScale, Offset.Zero) }) {
        drawCircle(Brush.radialGradient(listOf(activeColor.copy(alpha = 0.25f + amp * 0.12f), Color.Transparent), Offset.Zero, s * 0.94f), s * 0.94f)
        val arcR1 = s * 0.70f
        rotate(t * speed * 18f, Offset.Zero) {
            for (i in 0 until 3) {
                drawArc(activeColor.copy(alpha = 0.65f), i * 120f, 62f, false, Offset(-arcR1, -arcR1), Size(arcR1 * 2f, arcR1 * 2f), style = Stroke(3f))
            }
        }
        val count = 36
        for (i in 0 until count) {
            val a = (i.toFloat() / count) * (2f * PI.toFloat())
            val w = abs(sin(a * 4f + t * 5f))
            val r0 = s * 0.40f
            val r1 = r0 + s * (0.04f + w * (0.05f + amp * 0.14f))
            drawLine(activeColor.copy(alpha = 0.4f + w * 0.5f), Offset(cos(a) * r0, sin(a) * r0), Offset(cos(a) * r1, sin(a) * r1), 2f, StrokeCap.Round)
        }
        drawCircle(p.surface, s * 0.30f)
        drawCircle(activeColor.copy(alpha = 0.8f), s * 0.30f, style = Stroke(2f))
        drawCircle(Color(0xFFFFF8E8), s * (0.10f + amp * 0.04f))
    }
}

/* 3. BAT — Selectable avatar only */
private fun DrawScope.drawBatAvatar(
    cx: Float, cy: Float, s: Float, t: Float, p: AkPalette,
    state: VoiceState, amp: Float, activeColor: Color
) {
    val hoverY = sin(t * 1.4f) * s * 0.03f
    val flapDeg = sin(t * if (state == VoiceState.SPEAKING) 4.6f else 1.5f) * (2f + amp * 4f)
    withTransform({ translate(cx, cy + hoverY) }) {
        drawCircle(Brush.radialGradient(listOf(activeColor.copy(alpha = 0.18f + amp * 0.1f), Color.Transparent), Offset.Zero, s * 0.9f), s * 0.9f)
        for (side in listOf(-1f, 1f)) {
            withTransform({ scale(side, 1f, Offset.Zero); rotate(flapDeg, Offset.Zero) }) {
                val wing = Path().apply {
                    moveTo(s * 0.13f, -s * 0.12f); lineTo(s * 0.44f, -s * 0.25f); lineTo(s * 0.88f, -s * 0.42f)
                    lineTo(s * 0.72f, -s * 0.08f); lineTo(s * 0.84f, s * 0.11f); lineTo(s * 0.57f, s * 0.06f)
                    lineTo(s * 0.48f, s * 0.25f); lineTo(s * 0.27f, s * 0.15f); lineTo(s * 0.15f, s * 0.30f); close()
                }
                drawPath(wing, Brush.linearGradient(listOf(Color(0xFF1F2837), p.surface, Color(0xFF070A0F))))
                drawPath(wing, activeColor.copy(alpha = 0.65f), style = Stroke(maxOf(1.5f, s * 0.016f), join = StrokeJoin.Miter))
            }
        }
        val chassis = Path().apply {
            moveTo(0f, -s * 0.27f); lineTo(-s * 0.11f, -s * 0.44f); lineTo(-s * 0.20f, -s * 0.16f)
            lineTo(-s * 0.22f, s * 0.11f); lineTo(-s * 0.10f, s * 0.31f); lineTo(0f, s * 0.44f)
            lineTo(s * 0.10f, s * 0.31f); lineTo(s * 0.22f, s * 0.11f); lineTo(s * 0.20f, -s * 0.16f)
            lineTo(s * 0.11f, -s * 0.44f); close()
        }
        drawPath(chassis, Brush.verticalGradient(listOf(Color(0xFF283242), p.surface, Color(0xFF080B10))))
        drawPath(chassis, p.textPrimary.copy(alpha = 0.4f), style = Stroke(1.4f))
        for (side in listOf(-1f, 1f)) {
            val eye = Path().apply {
                moveTo(side * s * 0.045f, -s * 0.03f)
                quadraticTo(side * s * 0.095f, -s * 0.07f, side * s * 0.148f, -s * 0.056f)
            }
            drawPath(eye, activeColor, style = Stroke(maxOf(2.2f, s * 0.032f), cap = StrokeCap.Round))
        }
    }
}

/* 4. HOLOGRAM */
private fun DrawScope.drawHologramAvatar(
    cx: Float, cy: Float, s: Float, t: Float, p: AkPalette,
    amp: Float, speed: Float, activeColor: Color
) {
    withTransform({ translate(cx, cy + sin(t * 1.6f) * s * 0.025f) }) {
        drawCircle(Brush.radialGradient(listOf(p.accentSecondary.copy(alpha = 0.22f), Color.Transparent), Offset.Zero, s * 0.88f), s * 0.88f)
        for (r in 0..1) {
            rotate((if (r == 0) 14f else -17f) + sin(t * 0.5f + r) * 4f, Offset.Zero) {
                val rx = s * (0.70f + r * 0.10f); val ry = s * (0.15f + r * 0.04f)
                drawOval((if (r == 0) p.accentSecondary else activeColor).copy(alpha = 0.42f), Offset(-rx, s * 0.06f - ry), Size(rx * 2f, ry * 2f), style = Stroke(1.3f))
            }
        }
        val slices = 20
        for (i in 0 until slices) {
            val u = i.toFloat() / (slices - 1)
            val y = -s * 0.52f + u * s * 1.02f
            val w = when {
                u < 0.12f -> sin((u / 0.12f) * (PI / 2f).toFloat()) * 0.27f
                u < 0.40f -> 0.27f + sin(((u - 0.12f) / 0.28f) * PI.toFloat()) * 0.11f
                u < 0.66f -> 0.35f - ((u - 0.40f) / 0.26f) * 0.18f
                u < 0.78f -> 0.17f + ((u - 0.66f) / 0.12f) * 0.04f
                else -> 0.21f + ((u - 0.78f) / 0.22f) * 0.30f
            }
            val rx = w * s * (1f + sin(t * 4.5f + i * 0.4f) * 0.015f)
            val ry = rx * 0.21f
            drawOval(p.accentSecondary.copy(alpha = 0.22f + (0.5f + 0.5f * sin(t * 3.4f - u * 6.5f)) * 0.46f), Offset(-rx, y - ry), Size(rx * 2f, ry * 2f), style = Stroke(1.3f))
        }
        drawRect(p.textPrimary, Offset(-s * 0.15f, -s * 0.10f), Size(s * 0.095f, s * 0.028f))
        drawRect(p.textPrimary, Offset(s * 0.055f, -s * 0.10f), Size(s * 0.095f, s * 0.028f))
    }
}

/* 5. ORB */
private fun DrawScope.drawOrbAvatar(
    cx: Float, cy: Float, s: Float, t: Float, p: AkPalette,
    state: VoiceState, amp: Float, speed: Float, activeColor: Color
) {
    val r = s * (0.48f + amp * 0.04f)
    withTransform({ translate(cx, cy) }) {
        drawCircle(Brush.radialGradient(listOf(activeColor.copy(alpha = 0.25f), Color.Transparent), Offset.Zero, s * 0.9f), s * 0.9f)
        rotate(20f + t * 14f * speed, Offset.Zero) {
            drawOval(activeColor.copy(alpha = 0.48f), Offset(-s * 0.76f, -s * 0.22f), Size(s * 1.52f, s * 0.44f), style = Stroke(1.6f))
        }
        drawCircle(Brush.radialGradient(listOf(Color(0xFF283448), p.surface, Color(0xFF04060A)), Offset(-r * 0.3f, -r * 0.3f), r * 1.35f), r)
        for (side in listOf(-1f, 1f)) {
            val spread = side * r * 0.34f
            val h = if (state == VoiceState.CALM) -r * 0.06f else r * 0.12f
            val eye = Path().apply { moveTo(spread - r * 0.09f, 0f); quadraticTo(spread, -h, spread + r * 0.09f, 0f) }
            drawPath(eye, activeColor, style = Stroke(maxOf(2.4f, s * 0.04f), cap = StrokeCap.Round))
        }
    }
}

/* 6. PRISM */
private fun DrawScope.drawPrismAvatar(
    cx: Float, cy: Float, s: Float, t: Float, p: AkPalette,
    amp: Float, speed: Float, activeColor: Color
) {
    val rotY = t * 0.72f * speed; val rotX = 0.42f + sin(t * 0.45f) * 0.15f
    val verts = listOf(floatArrayOf(0f, -1f, 0f), floatArrayOf(1f, 0f, 0f), floatArrayOf(0f, 0f, 1f), floatArrayOf(-1f, 0f, 0f), floatArrayOf(0f, 0f, -1f), floatArrayOf(0f, 1f, 0f))
    val faces = listOf(intArrayOf(0, 1, 2), intArrayOf(0, 2, 3), intArrayOf(0, 3, 4), intArrayOf(0, 4, 1), intArrayOf(5, 2, 1), intArrayOf(5, 3, 2), intArrayOf(5, 4, 3), intArrayOf(5, 1, 4))
    val scale = s * (0.58f + amp * 0.04f)
    val pv = verts.map { v ->
        val x1 = v[0] * cos(rotY) - v[2] * sin(rotY); val z1 = v[0] * sin(rotY) + v[2] * cos(rotY)
        val y2 = v[1] * cos(rotX) - z1 * sin(rotX); val z2 = v[1] * sin(rotX) + z1 * cos(rotX)
        val persp = 3.2f / (3.2f - z2)
        Triple(x1 * scale * persp, y2 * scale * persp, z2)
    }
    withTransform({ translate(cx, cy) }) {
        faces.sortedBy { (pv[it[0]].third + pv[it[1]].third + pv[it[2]].third) / 3f }.forEachIndexed { idx, f ->
            val a = pv[f[0]]; val b = pv[f[1]]; val c = pv[f[2]]
            val path = Path().apply { moveTo(a.first, a.second); lineTo(b.first, b.second); lineTo(c.first, c.second); close() }
            drawPath(path, if (idx % 2 == 0) p.surface.copy(alpha = 0.85f) else p.accentSecondary.copy(alpha = 0.22f))
            drawPath(path, activeColor.copy(alpha = 0.72f), style = Stroke(1.5f))
        }
        drawCircle(p.textPrimary, maxOf(3f, s * 0.05f))
    }
}

/* 7. POD */
private fun DrawScope.drawPodAvatar(
    cx: Float, cy: Float, s: Float, t: Float, p: AkPalette,
    state: VoiceState, amp: Float, activeColor: Color
) {
    withTransform({ translate(cx, cy + sin(t * 1.5f) * s * 0.03f) }) {
        val hull = Path().apply {
            moveTo(-s * 0.38f, -s * 0.28f); lineTo(s * 0.38f, -s * 0.28f); lineTo(s * 0.58f, -s * 0.06f)
            lineTo(s * 0.50f, s * 0.20f); lineTo(s * 0.20f, s * 0.30f); lineTo(-s * 0.20f, s * 0.30f)
            lineTo(-s * 0.50f, s * 0.20f); lineTo(-s * 0.58f, -s * 0.06f); close()
        }
        drawPath(hull, Brush.verticalGradient(listOf(Color(0xFF283242), p.surface, Color(0xFF070A0F))))
        drawPath(hull, activeColor.copy(alpha = 0.6f), style = Stroke(1.6f))
        drawRoundRect(Color(0xFF030507), Offset(-s * 0.40f, -s * 0.075f), Size(s * 0.80f, s * 0.14f), CornerRadius(s * 0.05f))
        for (i in 0 until 9) {
            val scan = if (state == VoiceState.THINKING) (sin(t * 7f - i * 0.7f) * 0.5f + 0.5f) else (0.5f + amp * 0.5f)
            val sx = -s * 0.28f + i * s * 0.07f; val sh = s * (0.025f + scan * 0.04f)
            drawRect(activeColor.copy(alpha = 0.35f + scan * 0.65f), Offset(sx - s * 0.018f, -sh / 2f), Size(s * 0.036f, sh))
        }
    }
}

/* 8. SINGULARITY */
private fun DrawScope.drawSingularityAvatar(
    cx: Float, cy: Float, s: Float, t: Float, p: AkPalette,
    amp: Float, speed: Float, activeColor: Color
) {
    val bhR = s * 0.30f; val dw = s * 0.84f; val dh = s * 0.19f
    withTransform({ translate(cx, cy) }) {
        drawCircle(Brush.radialGradient(listOf(activeColor.copy(alpha = 0.44f), Color.Transparent), Offset.Zero, s * 0.74f), s * 0.74f)
        rotate(-11f, Offset.Zero) { drawOval(p.accentSecondary.copy(alpha = 0.48f), Offset(-dw, -dh), Size(dw * 2f, dh * 2f), style = Stroke(4f)) }
        drawCircle(Color(0xFF000000), bhR)
        drawCircle(activeColor.copy(alpha = 0.85f), bhR, style = Stroke(1.6f))
        rotate(-11f, Offset.Zero) {
            drawArc(activeColor, 0f, 180f, false, Offset(-dw, -dh), Size(dw * 2f, dh * 2f), style = Stroke(3.2f))
            drawArc(p.textPrimary.copy(alpha = 0.85f), ((t * 60f * speed) % 150f), 28f, false, Offset(-dw * 0.96f, -dh * 0.96f), Size(dw * 1.92f, dh * 1.92f), style = Stroke(1.8f, cap = StrokeCap.Round))
        }
    }
}

/* 9. HELIX */
private fun DrawScope.drawHelixAvatar(
    cx: Float, cy: Float, s: Float, t: Float, p: AkPalette,
    amp: Float, speed: Float, activeColor: Color
) {
    withTransform({ translate(cx, cy) }) {
        listOf(Triple(0.70f, 0.27f, activeColor), Triple(0.55f, 0.55f, p.accentSecondary), Triple(0.42f, 0.20f, p.textPrimary.copy(alpha = 0.72f))).forEachIndexed { idx, (rxF, ryF, col) ->
            rotate(t * speed * (if (idx % 2 == 0) 30f else -38f) + idx * 58f, Offset.Zero) {
                drawOval(col.copy(alpha = 0.65f), Offset(-s * rxF, -s * ryF), Size(s * rxF * 2f, s * ryF * 2f), style = Stroke(1.6f))
            }
        }
        val aPath = Path(); val bPath = Path()
        for (i in 0..20) {
            val u = i.toFloat() / 20f; val y = -s * 0.34f + u * s * 0.68f; val x = sin(t * 2.5f * speed + u * 5.2f) * s * 0.16f
            if (i == 0) { aPath.moveTo(x, y); bPath.moveTo(-x, y) } else { aPath.lineTo(x, y); bPath.lineTo(-x, y) }
        }
        drawPath(aPath, activeColor, style = Stroke(2f, cap = StrokeCap.Round))
        drawPath(bPath, p.accentSecondary, style = Stroke(2f, cap = StrokeCap.Round))
        drawCircle(p.textPrimary, s * (0.075f + amp * 0.02f))
    }
}
