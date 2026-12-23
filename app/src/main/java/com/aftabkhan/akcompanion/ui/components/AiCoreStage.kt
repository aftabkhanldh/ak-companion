package com.aftabkhan.akcompanion.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.aftabkhan.akcompanion.core.model.AvatarType
import com.aftabkhan.akcompanion.core.model.VoiceState
import com.aftabkhan.akcompanion.ui.theme.akPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Centerpiece living audio-reactive AI Core stage.
 * Automatically pauses animation below Lifecycle.State.STARTED and respects Low Power Mode.
 */
@Composable
fun AiCoreStage(
    avatarType: AvatarType,
    voiceState: VoiceState,
    audioLevel: Float,
    lowPowerMode: Boolean,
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

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerR = minOf(size.width, size.height) * 0.47f
            val t = if (lowPowerMode) 0f else time
            val amp = computeAmplitude(voiceState, t, audioLevel, lowPowerMode)
            val speed = when (voiceState) {
                VoiceState.THINKING -> 2.15f
                VoiceState.SPEAKING -> 1.65f
                VoiceState.LISTENING -> 1.35f
                VoiceState.CALM -> 0.55f
                VoiceState.IDLE -> 1.0f
            }
            val activeAccent = if (voiceState == VoiceState.THINKING) palette.accentSecondary else palette.accent

            // Deep focal radial glow anchored strictly to the central AI Core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeAccent.copy(alpha = 0.14f + amp * 0.14f),
                        palette.accentSecondary.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = outerR * 1.12f
                ),
                radius = outerR * 1.12f,
                center = Offset(cx, cy)
            )

            // Outer precision reticle ring
            drawCircle(
                color = palette.border,
                radius = outerR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.0f)
            )

            // Four cardinal notch brackets
            for (i in 0 until 4) {
                val a = (i * 90.0) * PI / 180.0
                val p0 = Offset(cx + cos(a).toFloat() * (outerR - 6f), cy + sin(a).toFloat() * (outerR - 6f))
                val p1 = Offset(cx + cos(a).toFloat() * (outerR + 8f), cy + sin(a).toFloat() * (outerR + 8f))
                drawLine(activeAccent.copy(alpha = 0.65f), p0, p1, strokeWidth = 1.6f)
            }

            // Rotating telemetry sweep segments
            val orbitR = outerR * 0.90f
            val deg = t * (if (voiceState == VoiceState.THINKING) 56f else 12f)
            rotate(degrees = deg, pivot = Offset(cx, cy)) {
                drawArc(
                    color = activeAccent.copy(alpha = if (voiceState == VoiceState.THINKING) 0.72f else 0.36f),
                    startAngle = -35f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(cx - orbitR, cy - orbitR),
                    size = Size(orbitR * 2f, orbitR * 2f),
                    style = Stroke(width = 1.6f, cap = StrokeCap.Butt)
                )
                drawArc(
                    color = palette.accentSecondary.copy(alpha = 0.32f),
                    startAngle = 145f,
                    sweepAngle = 60f,
                    useCenter = false,
                    topLeft = Offset(cx - orbitR, cy - orbitR),
                    size = Size(orbitR * 2f, orbitR * 2f),
                    style = Stroke(width = 1.2f, cap = StrokeCap.Butt)
                )
            }

            // Expanding pulse halo during Listening / Speaking
            if (voiceState == VoiceState.LISTENING || voiceState == VoiceState.SPEAKING) {
                val expandR = outerR * (0.76f + amp * 0.22f)
                drawCircle(
                    color = activeAccent.copy(alpha = (0.28f * amp).coerceIn(0f, 0.36f)),
                    radius = expandR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.4f)
                )
            }

            // Render active avatar core inside stage
            drawMorphAvatar(
                avatarType = avatarType,
                cx = cx,
                cy = cy,
                s = outerR * 0.78f,
                t = t,
                p = palette,
                state = voiceState,
                amp = amp,
                speed = speed
            )
        }
    }
}

/**
 * Smooth symmetric live waveform strip placed directly below AiCoreStage.
 */
@Composable
fun LiveWaveformStrip(
    voiceState: VoiceState,
    audioLevel: Float,
    lowPowerMode: Boolean,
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
        val barCount = 35
        val center = barCount / 2
        val step = size.width / barCount
        val barW = maxOf(2.5f, step * 0.42f)
        val midY = size.height / 2f
        val t = if (lowPowerMode) 0f else time
        val energy = when (voiceState) {
            VoiceState.SPEAKING -> 0.55f + audioLevel * 0.65f
            VoiceState.LISTENING -> 0.35f + audioLevel * 0.90f
            VoiceState.THINKING -> 0.42f
            VoiceState.CALM -> 0.16f
            VoiceState.IDLE -> 0.14f
        }
        val primary = if (voiceState == VoiceState.THINKING) palette.accentSecondary else palette.accent

        for (i in 0 until barCount) {
            val normDist = abs(i - center).toFloat() / center
            val taper = 1f - normDist * 0.78f
            val wave = when (voiceState) {
                VoiceState.SPEAKING -> abs(sin(t * 9.5f - i * 0.45f)) * 0.7f + abs(sin(t * 5.2f + i * 0.9f)) * 0.3f
                VoiceState.LISTENING -> abs(sin(t * 6.5f + i * 0.52f))
                VoiceState.THINKING -> abs(sin(t * 4.5f - i * 0.32f))
                else -> 0.35f + 0.35f * sin(t * 1.8f + i * 0.35f)
            }
            val barH = maxOf(3f, size.height * 0.88f * taper * energy * (0.3f + wave * 0.7f))
            val x = i * step + (step - barW) / 2f
            drawLine(
                color = (if (normDist > 0.55f) palette.accentSecondary else primary).copy(
                    alpha = (0.28f + taper * 0.65f).coerceIn(0f, 1f)
                ),
                start = Offset(x + barW / 2f, midY - barH / 2f),
                end = Offset(x + barW / 2f, midY + barH / 2f),
                strokeWidth = barW,
                cap = StrokeCap.Round
            )
        }
    }
}
