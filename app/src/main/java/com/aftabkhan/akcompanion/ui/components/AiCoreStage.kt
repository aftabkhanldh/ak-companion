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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.aftabkhan.akcompanion.core.model.AvatarType
import com.aftabkhan.akcompanion.core.model.VoiceState
import com.aftabkhan.akcompanion.ui.theme.akPalette
import kotlin.math.PI
import kotlin.math.sin

/**
 * Full 60fps Living Core Stage for RUAK Home HUD.
 */
@Composable
fun AiCoreStage(
    avatarType: AvatarType,
    voiceState: VoiceState,
    audioLevel: Float,
    modifier: Modifier = Modifier
) {
    val palette = akPalette()
    val lifecycleOwner = LocalLifecycleOwner.current
    var time by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(lifecycleOwner) {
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
            val s = minOf(size.width, size.height) * 0.47f
            val amp = computeAmplitude(voiceState, time, audioLevel)
            val speed = when (voiceState) {
                VoiceState.THINKING -> 2.35f
                VoiceState.SPEAKING -> 1.65f
                VoiceState.LISTENING -> 1.35f
                VoiceState.CALM -> 0.65f
                VoiceState.IDLE -> 1.0f
            }

            drawMorphAvatar(
                avatarType = avatarType,
                cx = cx,
                cy = cy,
                s = s,
                t = time,
                p = palette,
                state = voiceState,
                amp = amp,
                speed = speed
            )
        }
    }
}

/**
 * Continuous real-time dual-layer fluid sine-wave visualizer for the bottom Voice Console.
 */
@Composable
fun FluidWaveformConsoleCanvas(
    voiceState: VoiceState,
    audioLevel: Float,
    modifier: Modifier = Modifier
) {
    val palette = akPalette()
    val lifecycleOwner = LocalLifecycleOwner.current
    var time by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(lifecycleOwner) {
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
        val midY = h / 2f
        val energy = when (voiceState) {
            VoiceState.SPEAKING -> 0.72f + audioLevel * 0.55f
            VoiceState.LISTENING -> 0.45f + audioLevel * 0.90f
            VoiceState.THINKING -> 0.40f
            VoiceState.CALM -> 0.16f
            VoiceState.IDLE -> 0.18f
        }
        val freqScale = when (voiceState) {
            VoiceState.SPEAKING -> 1.6f
            VoiceState.LISTENING -> 1.35f
            VoiceState.THINKING -> 1.8f
            else -> 1.0f
        }

        val steps = 80
        val waveA = Path()
        val waveB = Path()

        for (i in 0..steps) {
            val u = i.toFloat() / steps
            val x = u * w
            val envelope = sin(u * PI).toFloat()
            val yA = midY + sin(u * 10.5f * freqScale - time * 3.8f * freqScale) * (h * 0.34f) * energy * envelope
            val yB = midY + sin(u * 7.2f * freqScale + time * 2.6f * freqScale + 1.4f) * (h * 0.24f) * energy * envelope
            if (i == 0) {
                waveA.moveTo(x, yA); waveB.moveTo(x, yB)
            } else {
                waveA.lineTo(x, yA); waveB.lineTo(x, yB)
            }
        }

        // Secondary cold titanium fluid sine wave
        drawPath(
            path = waveB,
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, palette.accentSecondary.copy(alpha = 0.55f), Color.Transparent)
            ),
            style = Stroke(width = 1.6f, cap = StrokeCap.Round)
        )
        // Primary tungsten-gold fluid sine wave
        drawPath(
            path = waveA,
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, palette.accent.copy(alpha = 0.85f), Color.Transparent)
            ),
            style = Stroke(width = 2.0f, cap = StrokeCap.Round)
        )
    }
}
