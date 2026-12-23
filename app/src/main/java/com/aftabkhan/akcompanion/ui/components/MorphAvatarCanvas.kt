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
 * Full 60fps fluid renderer for all 7 multi-layered non-human Morph Avatars.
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
                        val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                        time += if (lowPowerMode) dt * 0.45f else dt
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
            VoiceState.SPEAKING -> 1.65f
            VoiceState.LISTENING -> 1.35f
            VoiceState.CALM -> 0.65f
            VoiceState.IDLE -> 1.0f
        }
        drawMorphAvatar(avatarType, cx, cy, s, time, palette, voiceState, amp, speed)
    }
}

internal fun computeAmplitude(state: VoiceState, t: Float, audioLevel: Float): Float {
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
    when (avatarType) {
        AvatarType.ASTROLABE -> drawKineticAstrolabe(cx, cy, s, t, p, state, amp, speed)
        AvatarType.FERROFLUID -> drawObsidianFerrofluid(cx, cy, s, t, p, state, amp, speed)
        AvatarType.EVENT_HORIZON -> drawEventHorizon(cx, cy, s, t, p, state, amp, speed)
        AvatarType.AETHER_MONOLITH -> drawAetherMonolith(cx, cy, s, t, p, state, amp, speed)
        AvatarType.STEALTH_CORE -> drawStealthCore(cx, cy, s, t, p, state, amp, speed)
        AvatarType.CIPHER_ENTITY -> drawCipherEntity(cx, cy, s, t, p, state, amp, speed)
        AvatarType.BAT -> drawBatAvatar(cx, cy, s, t, p, state, amp)
    }
}

/* 1. KINETIC ASTROLABE (DEFAULT) */
private fun DrawScope.drawKineticAstrolabe(
    cx: Float, cy: Float, s: Float, t: Float, p: AkPalette, state: VoiceState, amp: Float, speed: Float
) {
    val gold = p.accent
    val cyan = p.accentSecondary
    val thinking = state == VoiceState.THINKING
    val nucPulse = 1f + when (state) {
        VoiceState.LISTENING -> amp * 0.22f
        VoiceState.SPEAKING -> amp * 0.16f
        else -> sin(t * 1.65f) * 0.055f
    }

    withTransform({ translate(cx, cy) }) {
        drawCircle(
            Brush.radialGradient(listOf((if (thinking) cyan else gold).copy(alpha = 0.20f + amp * 0.12f), gold.copy(alpha = 0.06f), Color.Transparent), Offset.Zero, s * 1.08f),
            s * 1.08f
        )

        val bezelR = s * 0.94f
        drawCircle(
            Brush.sweepGradient(listOf(Color(0xFF2B3442), Color(0xFF8A9AB0), Color(0xFF181F29), Color(0xFF536073), Color(0xFF2B3442), Color(0xFF8B9AAF), Color(0xFF181F29), Color(0xFF2B3442))),
            bezelR,
            style = Stroke(maxOf(5f, s * 0.048f))
        )
        drawCircle(Color(0xFF1A222E), bezelR - maxOf(5f, s * 0.042f), style = Stroke(1.5f))
        drawCircle(gold.copy(alpha = 0.24f), bezelR + maxOf(3f, s * 0.024f), style = Stroke(1.0f))

        for (i in 0 until 72) {
            val a = (i * 5.0 - 90.0) * PI / 180.0
            val cardinal = i % 18 == 0; val major = i % 6 == 0
            val rIn = bezelR - (if (cardinal) s * 0.11f else if (major) s * 0.08f else s * 0.055f)
            val rOut = bezelR - s * 0.028f
            val col = when {
                cardinal -> gold.copy(alpha = 0.94f)
                major -> Color(0xFF9FB0C7).copy(alpha = 0.72f)
                else -> Color(0xFF4D5C72).copy(alpha = 0.45f)
            }
            drawLine(col, Offset(cos(a).toFloat() * rIn, sin(a).toFloat() * rIn), Offset(cos(a).toFloat() * rOut, sin(a).toFloat() * rOut), if (cardinal) 2.2f else if (major) 1.4f else 0.9f)
        }

        val trackR = s * 0.82f
        rotate(t * speed * (if (thinking) 54f else 11f), Offset.Zero) {
            drawArc((if (thinking) cyan else gold).copy(alpha = if (thinking) 0.82f else 0.36f), -38f, if (thinking) 88f else 54f, false, Offset(-trackR, -trackR), Size(trackR * 2f, trackR * 2f), style = Stroke(1.8f))
            drawArc(Color(0xFF8A99B0).copy(alpha = 0.30f), 142f, 52f, false, Offset(-trackR, -trackR), Size(trackR * 2f, trackR * 2f), style = Stroke(1.2f))
        }

        val rxA = s * 0.76f; val ryA = s * (0.29f + sin(t * 0.55f * speed) * 0.08f)
        rotate(24f + t * 18f * speed, Offset.Zero) {
            drawOval(Brush.linearGradient(listOf(Color(0xFF1F2733), Color(0xFF8E9FB6), Color(0xFF283242), Color(0xFF6B7B93)), Offset(-rxA, -ryA), Offset(rxA, ryA)), Offset(-rxA, -ryA), Size(rxA * 2f, ryA * 2f), style = Stroke(maxOf(4.2f, s * 0.042f)))
            drawArc(Color(0xFFF3F7FC).copy(alpha = 0.42f), -55f, 56f, false, Offset(-rxA, -ryA), Size(rxA * 2f, ryA * 2f), style = Stroke(1.6f, cap = StrokeCap.Round))
            for (k in 0 until 8) {
                val a = (k * 45.0) * PI / 180.0
                val pt = Offset(cos(a).toFloat() * rxA, sin(a).toFloat() * ryA)
                drawCircle(Color(0xFF0A0F16), maxOf(2f, s * 0.016f), pt)
                drawCircle(gold.copy(alpha = 0.58f), maxOf(1f, s * 0.008f), pt)
            }
        }

        val rxB = s * 0.64f; val ryB = s * (0.38f + cos(t * 0.68f * speed) * 0.11f)
        rotate(-38f - t * 26f * speed, Offset.Zero) {
            drawOval(Brush.linearGradient(listOf(Color(0xFF141A24), Color(0xFF475469), Color(0xFF10151E), cyan.copy(alpha = 0.55f)), Offset(-rxB, ryB), Offset(rxB, -ryB)), Offset(-rxB, -ryB), Size(rxB * 2f, ryB * 2f), style = Stroke(maxOf(3.2f, s * 0.032f)))
            drawArc(cyan.copy(alpha = if (thinking) 0.9f else 0.52f), 110f, if (thinking) 92f else 54f, false, Offset(-rxB, -ryB), Size(rxB * 2f, ryB * 2f), style = Stroke(1.9f, cap = StrokeCap.Round))
        }

        val rxC = s * 0.50f; val ryC = s * (0.24f + abs(sin(t * 0.85f * speed)) * 0.18f)
        rotate(62f + t * 38f * speed, Offset.Zero) {
            drawOval(Brush.linearGradient(listOf(gold.copy(alpha = 0.25f), gold, Color(0xFF8C6B38), gold.copy(alpha = 0.92f)), Offset(-rxC, -ryC), Offset(rxC, ryC)), Offset(-rxC, -ryC), Size(rxC * 2f, ryC * 2f), style = Stroke(maxOf(2.4f, s * 0.025f)))
        }

        if (state == VoiceState.LISTENING || state == VoiceState.SPEAKING) {
            drawCircle((if (state == VoiceState.LISTENING) cyan else gold).copy(alpha = (0.36f * amp).coerceIn(0f, 0.45f)), s * (0.34f + amp * 0.34f), style = Stroke(1.5f))
        }

        val coreGlowR = s * 0.38f * nucPulse
        drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = 0.56f), (if (thinking) cyan else gold).copy(alpha = 0.22f), Color.Transparent), Offset.Zero, coreGlowR), coreGlowR)
        val coreR = s * 0.165f * nucPulse
        drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFFFE5B4), gold, Color(0xFF422F15)), Offset(-coreR * 0.18f, -coreR * 0.18f), coreR * 1.15f), coreR)
        drawCircle(Color(0xFFFFF8E7).copy(alpha = 0.86f), coreR * 0.42f)
    }
}

/* 2. OBSIDIAN FERROFLUID — Organic Liquid-Metal Magnetic Sphere + Molten-Gold Veins */
private fun DrawScope.drawObsidianFerrofluid(
    cx: Float, cy: Float, s: Float, t: Float, p: AkPalette, state: VoiceState, amp: Float, speed: Float
) {
    val gold = p.accent
    val waveAmp = (if (state == VoiceState.SPEAKING || state == VoiceState.LISTENING) 0.16f + amp * 0.14f else 0.085f)
    val baseR = s * 0.56f

    withTransform({ translate(cx, cy) }) {
        // Magnetic ambient corona
        drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = 0.26f + amp * 0.16f), Color(0xFF3E2C12).copy(alpha = 0.14f), Color.Transparent), Offset.Zero, s * 0.98f), s * 0.98f)

        // Outer magnetic harmonic shell
        val pts = 72
        val blobPath = Path()
        for (i in 0..pts) {
            val a = (i.toFloat() / pts) * (2f * PI.toFloat())
            val spike = sin(a * 5f + t * 2.1f * speed) * 0.55f +
                sin(a * 9f - t * 2.9f * speed) * 0.30f +
                cos(a * 3f + t * 1.3f * speed) * 0.15f
            val r = baseR * (1f + spike * waveAmp)
            val px = cos(a) * r; val py = sin(a) * r
            if (i == 0) blobPath.moveTo(px, py) else blobPath.lineTo(px, py)
        }
        blobPath.close()

        drawPath(
            blobPath,
            brush = Brush.radialGradient(
                listOf(Color(0xFF3B4352), Color(0xFF101319), Color(0xFF040508)),
                Offset(-baseR * 0.26f, -baseR * 0.30f),
                baseR * 1.45f
            )
        )
        drawPath(blobPath, Brush.sweepGradient(listOf(gold.copy(alpha = 0.85f), Color(0xFF7B8B9E), gold.copy(alpha = 0.25f), Color(0xFFFFE0A0), gold.copy(alpha = 0.85f))), style = Stroke(maxOf(2f, s * 0.022f)))

        // Secondary molten-gold internal veins
        for (v in 0..2) {
            val vein = Path()
            val phase = t * (1.5f + v * 0.4f) * speed + v * 2.1f
            for (k in 0..28) {
                val u = k.toFloat() / 28f
                val a = phase + u * (PI.toFloat() * 1.45f)
                val rad = baseR * (0.28f + v * 0.16f + sin(u * 9f + t * 3f) * 0.09f)
                val px = cos(a) * rad; val py = sin(a) * rad * 0.72f
                if (k == 0) vein.moveTo(px, py) else vein.lineTo(px, py)
            }
            drawPath(vein, gold.copy(alpha = 0.45f + (if (v == 0) 0.35f else 0.15f)), style = Stroke(maxOf(1.4f, s * (0.018f - v * 0.003f)), cap = StrokeCap.Round))
        }

        // Crisp liquid-metal specular crescent
        drawArc(Color(0xFFF3F7FC).copy(alpha = 0.55f), -145f, 65f, false, Offset(-baseR * 0.74f, -baseR * 0.74f), Size(baseR * 1.48f, baseR * 1.48f), style = Stroke(maxOf(2.2f, s * 0.025f), cap = StrokeCap.Round))

        // Molten heart
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF0C8), gold, Color.Transparent), Offset.Zero, baseR * 0.28f), baseR * (0.24f + amp * 0.06f))
    }
}

/* 3. EVENT HORIZON — Gravitational Singularity Bending Silver & Deep Indigo Arcs */
private fun DrawScope.drawEventHorizon(
    cx: Float, cy: Float, s: Float, t: Float, p: AkPalette, state: VoiceState, amp: Float, speed: Float
) {
    val silver = Color(0xFFDCE6F7)
    val indigo = Color(0xFF6B63FF)
    val bhR = s * (0.31f + (if (state == VoiceState.LISTENING) amp * 0.03f else 0f))
    val diskW = s * 0.90f; val diskH = s * 0.19f

    withTransform({ translate(cx, cy) }) {
        // Deep indigo lensing field
        drawCircle(Brush.radialGradient(listOf(indigo.copy(alpha = 0.34f + amp * 0.12f), silver.copy(alpha = 0.12f), Color.Transparent), Offset.Zero, s * 0.98f), s * 0.98f)

        // Upper gravitationally lensed arc
        drawArc(Brush.linearGradient(listOf(Color.Transparent, silver, indigo, Color.Transparent)), 195f, 150f, false, Offset(-bhR * 1.38f, -bhR * 1.52f), Size(bhR * 2.76f, bhR * 2.76f), style = Stroke(maxOf(3.2f, s * 0.038f), cap = StrokeCap.Round))
        drawArc(silver.copy(alpha = 0.42f), 20f, 140f, false, Offset(-bhR * 1.24f, -bhR * 1.15f), Size(bhR * 2.48f, bhR * 2.48f), style = Stroke(maxOf(2f, s * 0.022f), cap = StrokeCap.Round))

        // Back accretion plane
        rotate(-13f, Offset.Zero) {
            drawOval(Brush.linearGradient(listOf(indigo.copy(alpha = 0.25f), silver.copy(alpha = 0.72f), indigo.copy(alpha = 0.65f))), Offset(-diskW, -diskH), Size(diskW * 2f, diskH * 2f), style = Stroke(maxOf(4f, s * 0.052f)))
        }

        // Event horizon void sphere
        drawCircle(Color(0xFF000000), bhR)
        drawCircle(silver.copy(alpha = 0.90f), bhR, style = Stroke(maxOf(1.6f, s * 0.018f)))

        // Front relativistic accretion band + orbital shimmer arc
        rotate(-13f, Offset.Zero) {
            drawArc(Brush.linearGradient(listOf(indigo, silver, Color.White, indigo)), 0f, 180f, false, Offset(-diskW, -diskH), Size(diskW * 2f, diskH * 2f), style = Stroke(maxOf(3.4f, s * 0.044f)))
            val head = (t * 68f * speed) % 150f
            drawArc(Color.White.copy(alpha = 0.92f), head, 30f, false, Offset(-diskW * 0.95f, -diskH * 0.95f), Size(diskW * 1.90f, diskH * 1.90f), style = Stroke(maxOf(2f, s * 0.022f), cap = StrokeCap.Round))
        }
    }
}

/* 4. AETHER MONOLITH — Rotating Faceted Smoked-Obsidian Crystal Sculpture */
private fun DrawScope.drawAetherMonolith(
    cx: Float, cy: Float, s: Float, t: Float, p: AkPalette, state: VoiceState, amp: Float, speed: Float
) {
    val rotY = t * 0.58f * speed
    val rotX = 0.28f + sin(t * 0.42f) * 0.14f
    val ice = Color(0xFFD8E8FF)
    val twilight = Color(0xFF8C7FFF)

    // Elongated sculpted hexagonal monolith / diamond spire
    val verts = listOf(
        floatArrayOf(0f, -1.18f, 0f),
        floatArrayOf(0.58f, -0.25f, 0.36f),
        floatArrayOf(0f, -0.25f, 0.66f),
        floatArrayOf(-0.58f, -0.25f, 0.36f),
        floatArrayOf(-0.58f, -0.25f, -0.36f),
        floatArrayOf(0f, -0.25f, -0.66f),
        floatArrayOf(0.58f, -0.25f, -0.36f),
        floatArrayOf(0.46f, 0.48f, 0.28f),
        floatArrayOf(0f, 0.48f, 0.52f),
        floatArrayOf(-0.46f, 0.48f, 0.28f),
        floatArrayOf(-0.46f, 0.48f, -0.28f),
        floatArrayOf(0f, 0.48f, -0.52f),
        floatArrayOf(0.46f, 0.48f, -0.28f),
        floatArrayOf(0f, 1.15f, 0f)
    )
    val scale = s * (0.64f + amp * 0.04f)
    val pv = verts.map { v ->
        val x1 = v[0] * cos(rotY) - v[2] * sin(rotY)
        val z1 = v[0] * sin(rotY) + v[2] * cos(rotY)
        val y2 = v[1] * cos(rotX) - z1 * sin(rotX)
        val z2 = v[1] * sin(rotX) + z1 * cos(rotX)
        val pr = 3.6f / (3.6f - z2)
        Triple(x1 * scale * pr, y2 * scale * pr, z2)
    }

    withTransform({ translate(cx, cy + sin(t * 1.4f) * s * 0.03f) }) {
        drawCircle(Brush.radialGradient(listOf(twilight.copy(alpha = 0.26f + amp * 0.14f), ice.copy(alpha = 0.10f), Color.Transparent), Offset.Zero, s * 0.90f), s * 0.90f)

        // Subtle outer halo ring
        drawOval(ice.copy(alpha = 0.20f), Offset(-s * 0.72f, s * 0.48f), Size(s * 1.44f, s * 0.20f), style = Stroke(1.1f))

        // Draw 6 crystal sides
        val faces = mutableListOf<List<Int>>()
        for (i in 0 until 6) {
            val n = (i + 1) % 6
            faces.add(listOf(0, 1 + i, 1 + n))
            faces.add(listOf(1 + i, 7 + i, 7 + n, 1 + n))
            faces.add(listOf(13, 7 + n, 7 + i))
        }

        faces.sortedBy { f -> f.map { pv[it].third }.average() }.forEachIndexed { idx, f ->
            val path = Path().apply {
                moveTo(pv[f[0]].first, pv[f[0]].second)
                for (j in 1 until f.size) lineTo(pv[f[j]].first, pv[f[j]].second)
                close()
            }
            val zAvg = f.map { pv[it].third }.average().toFloat()
            val fillCol = when {
                zAvg > 0.25f -> Color(0xFF1F273B).copy(alpha = 0.88f)
                idx % 2 == 0 -> Color(0xFF101522).copy(alpha = 0.82f)
                else -> twilight.copy(alpha = 0.18f)
            }
            drawPath(path, fillCol)
            drawPath(path, (if (zAvg > 0.15f) ice else twilight).copy(alpha = 0.56f + amp * 0.22f), style = Stroke(maxOf(1.1f, s * 0.015f)))
        }

        // Internal caustic refraction core
        drawLine(ice.copy(alpha = 0.72f), Offset(0f, -s * 0.45f), Offset(0f, s * 0.42f), maxOf(1.8f, s * 0.022f), StrokeCap.Round)
        drawCircle(Brush.radialGradient(listOf(Color.White, twilight.copy(alpha = 0.5f), Color.Transparent), Offset.Zero, s * 0.24f), s * (0.20f + amp * 0.05f))
    }
}

/* 5. STEALTH CORE — Angular Forged-Carbon Artifact + Amber-Crimson Optical Slits */
private fun DrawScope.drawStealthCore(
    cx: Float, cy: Float, s: Float, t: Float, p: AkPalette, state: VoiceState, amp: Float, speed: Float
) {
    val amber = Color(0xFFFF9A4D)
    val crimson = Color(0xFFD9534F)
    val hoverY = sin(t * 1.6f) * s * 0.032f

    withTransform({ translate(cx, cy + hoverY) }) {
        // Under-hover glow
        drawOval(Brush.radialGradient(listOf(amber.copy(alpha = 0.30f + amp * 0.16f), Color.Transparent), Offset(0f, s * 0.46f), s * 0.46f), Offset(-s * 0.46f, s * 0.30f), Size(s * 0.92f, s * 0.30f))

        // Side aerodynamic tungsten stabilizer fins
        for (side in listOf(-1f, 1f)) {
            val fin = Path().apply {
                moveTo(side * s * 0.34f, -s * 0.18f)
                lineTo(side * s * 0.78f, -s * 0.06f)
                lineTo(side * s * 0.68f, s * 0.18f)
                lineTo(side * s * 0.30f, s * 0.14f)
                close()
            }
            drawPath(fin, Brush.linearGradient(listOf(Color(0xFF28303D), Color(0xFF0E1117))))
            drawPath(fin, Color(0xFF6B7B92).copy(alpha = 0.55f), style = Stroke(1.4f, join = StrokeJoin.Miter))
        }

        // Main angular forged-carbon core chassis
        val hull = Path().apply {
            moveTo(0f, -s * 0.42f)
            lineTo(s * 0.44f, -s * 0.24f)
            lineTo(s * 0.56f, 0f)
            lineTo(s * 0.38f, s * 0.32f)
            lineTo(0f, s * 0.42f)
            lineTo(-s * 0.38f, s * 0.32f)
            lineTo(-s * 0.56f, 0f)
            lineTo(-s * 0.44f, -s * 0.24f)
            close()
        }
        drawPath(hull, Brush.verticalGradient(listOf(Color(0xFF232B38), Color(0xFF0B0E14), Color(0xFF141922))))
        drawPath(hull, Brush.linearGradient(listOf(Color(0xFF8C9BB2), Color(0xFF2E3B50), amber.copy(alpha = 0.72f))), style = Stroke(maxOf(1.8f, s * 0.02f)))

        // Recessed tactical visor plate
        val visor = Path().apply {
            moveTo(-s * 0.36f, -s * 0.09f); lineTo(s * 0.36f, -s * 0.09f)
            lineTo(s * 0.42f, s * 0.01f); lineTo(s * 0.34f, s * 0.09f)
            lineTo(-s * 0.34f, s * 0.09f); lineTo(-s * 0.42f, s * 0.01f); close()
        }
        drawPath(visor, Color(0xFF040507))
        drawPath(visor, amber.copy(alpha = 0.32f), style = Stroke(1.0f))

        // Amber-crimson optical segments
        val count = 7
        for (i in 0 until count) {
            val dist = abs(i - 3) / 3f
            val scan = if (state == VoiceState.THINKING) (sin(t * 7f * speed - i * 0.85f) * 0.5f + 0.5f)
            else (1f - dist * 0.52f) * (0.48f + amp * 0.52f)
            val x = -s * 0.26f + i * (s * 0.52f / (count - 1))
            val h = s * (0.032f + scan * 0.048f)
            drawRect(if (i == 3) amber else crimson.copy(alpha = 0.35f + scan * 0.65f), Offset(x - s * 0.022f, -h / 2f), Size(s * 0.044f, h))
        }
    }
}

/* 6. CIPHER ENTITY — Volumetric Holographic Scan-Planes + Cold Emerald-Cyan Telemetry */
private fun DrawScope.drawCipherEntity(
    cx: Float, cy: Float, s: Float, t: Float, p: AkPalette, state: VoiceState, amp: Float, speed: Float
) {
    val teal = Color(0xFF39E8CC)
    val ice = Color(0xFF8CFFF0)
    withTransform({ translate(cx, cy + sin(t * 1.6f) * s * 0.025f) }) {
        drawCircle(Brush.radialGradient(listOf(teal.copy(alpha = 0.24f + amp * 0.14f), Color.Transparent), Offset.Zero, s * 0.92f), s * 0.92f)

        // Two tilted orbital telemetry rings
        for (r in 0..1) {
            rotate((if (r == 0) 15f else -18f) + sin(t * 0.5f + r) * 5f, Offset.Zero) {
                val rx = s * (0.72f + r * 0.10f); val ry = s * (0.16f + r * 0.04f)
                drawOval((if (r == 0) teal else Color(0xFF63D2FF)).copy(alpha = 0.45f), Offset(-rx, s * 0.06f - ry), Size(rx * 2f, ry * 2f), style = Stroke(1.3f))
                val a = t * (if (r == 0) 1.4f else -1.1f) * speed
                drawCircle(ice, maxOf(2.4f, s * 0.025f), Offset(cos(a) * rx, s * 0.06f + sin(a) * ry))
            }
        }

        // Layered volumetric scan-planes
        val slices = 22
        for (i in 0 until slices) {
            val u = i.toFloat() / (slices - 1)
            val y = -s * 0.54f + u * s * 1.04f
            val w = when {
                u < 0.12f -> sin((u / 0.12f) * (PI / 2f).toFloat()) * 0.27f
                u < 0.40f -> 0.27f + sin(((u - 0.12f) / 0.28f) * PI.toFloat()) * 0.12f
                u < 0.66f -> 0.36f - ((u - 0.40f) / 0.26f) * 0.19f
                u < 0.78f -> 0.17f + ((u - 0.66f) / 0.12f) * 0.04f
                else -> 0.21f + ((u - 0.78f) / 0.22f) * 0.30f
            }
            val rx = w * s * (1f + sin(t * 4.5f + i * 0.45f) * 0.015f * (amp + 0.15f))
            val ry = rx * 0.21f
            val wave = 0.5f + 0.5f * sin(t * 3.8f * speed - u * 6.5f)
            drawOval(teal.copy(alpha = 0.20f + wave * (0.42f + amp * 0.24f)), Offset(-rx, y - ry), Size(rx * 2f, ry * 2f), style = Stroke(1.3f))
        }

        // Ocular telemetry bars
        drawRect(ice, Offset(-s * 0.15f, -s * 0.10f), Size(s * 0.095f, s * 0.028f))
        drawRect(ice, Offset(s * 0.055f, -s * 0.10f), Size(s * 0.095f, s * 0.028f))

        // Base projection ring
        drawOval(Brush.radialGradient(listOf(teal.copy(alpha = 0.38f), Color.Transparent), Offset(0f, s * 0.60f), s * 0.46f), Offset(-s * 0.44f, s * 0.52f), Size(s * 0.88f, s * 0.16f))
    }
}

/* 7. BAT — Matte-Titanium Winged Mechanical Entity (selectable avatar only) */
private fun DrawScope.drawBatAvatar(
    cx: Float, cy: Float, s: Float, t: Float, p: AkPalette, state: VoiceState, amp: Float
) {
    val hoverY = sin(t * 1.4f) * s * 0.03f
    val flapDeg = sin(t * if (state == VoiceState.SPEAKING) 4.6f else 1.5f) * (2f + amp * 4f)
    val rim = p.accent

    withTransform({ translate(cx, cy + hoverY) }) {
        drawCircle(Brush.radialGradient(listOf(rim.copy(alpha = 0.18f + amp * 0.12f), Color.Transparent), Offset.Zero, s * 0.92f), s * 0.92f)
        for (side in listOf(-1f, 1f)) {
            withTransform({ scale(side, 1f, Offset.Zero); rotate(flapDeg, Offset.Zero) }) {
                val wing = Path().apply {
                    moveTo(s * 0.13f, -s * 0.12f); lineTo(s * 0.44f, -s * 0.25f); lineTo(s * 0.90f, -s * 0.42f)
                    lineTo(s * 0.72f, -s * 0.08f); lineTo(s * 0.85f, s * 0.12f); lineTo(s * 0.57f, s * 0.06f)
                    lineTo(s * 0.48f, s * 0.25f); lineTo(s * 0.27f, s * 0.15f); lineTo(s * 0.15f, s * 0.30f); close()
                }
                drawPath(wing, Brush.linearGradient(listOf(Color(0xFF283242), Color(0xFF0E1218), Color(0xFF19202B))))
                drawPath(wing, rim.copy(alpha = 0.72f), style = Stroke(maxOf(1.6f, s * 0.017f), join = StrokeJoin.Miter))
                drawLine(Color(0xFF8C9BB2).copy(alpha = 0.4f), Offset(s * 0.18f, -s * 0.04f), Offset(s * 0.64f, -s * 0.20f), 1.2f)
            }
        }
        val chassis = Path().apply {
            moveTo(0f, -s * 0.27f); lineTo(-s * 0.11f, -s * 0.44f); lineTo(-s * 0.20f, -s * 0.16f)
            lineTo(-s * 0.22f, s * 0.11f); lineTo(-s * 0.10f, s * 0.31f); lineTo(0f, s * 0.44f)
            lineTo(s * 0.10f, s * 0.31f); lineTo(s * 0.22f, s * 0.11f); lineTo(s * 0.20f, -s * 0.16f)
            lineTo(s * 0.11f, -s * 0.44f); close()
        }
        drawPath(chassis, Brush.verticalGradient(listOf(Color(0xFF313C4E), Color(0xFF0D1117), Color(0xFF1A222E))))
        drawPath(chassis, Color(0xFFF3F7FC).copy(alpha = 0.45f), style = Stroke(1.4f))
        for (side in listOf(-1f, 1f)) {
            val eye = Path().apply {
                moveTo(side * s * 0.045f, -s * 0.03f)
                quadraticTo(side * s * 0.095f, -s * (0.068f + amp * 0.018f), side * s * 0.148f, -s * 0.056f)
            }
            drawPath(eye, rim, style = Stroke(maxOf(2.4f, s * 0.034f), cap = StrokeCap.Round))
        }
        drawRect(rim.copy(alpha = 0.72f), Offset(-s * 0.018f, s * 0.12f), Size(s * 0.036f, s * (0.14f + amp * 0.04f)))
    }
}
