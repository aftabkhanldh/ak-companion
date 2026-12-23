package com.aftabkhan.akcompanion.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.R
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 3.5-second cinema-grade horology title sequence.
 * Strictly zero loading bar, zero percentage, zero initialization jargon.
 */
@Composable
fun BootScreen(onEnter: () -> Unit) {
    val palette = akPalette()
    val scope = rememberCoroutineScope()

    val timelineMs = remember { Animatable(0f) }
    val exitProgress = remember { Animatable(0f) }
    var isExiting by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        timelineMs.animateTo(
            targetValue = 3500f,
            animationSpec = tween(durationMillis = 3500, easing = LinearEasing)
        )
    }

    val t = timelineMs.value
    fun phase(start: Float, end: Float): Float =
        ((t - start) / (end - start)).coerceIn(0f, 1f)

    // 0.0s–0.8s volumetric silver-gold bloom
    val bloomP = FastOutSlowInEasing.transform(phase(0f, 800f))
    // 0.5s–1.8s precision horology calibration rings draw in & counter-rotate into lock
    val ringsP = FastOutSlowInEasing.transform(phase(500f, 1800f))
    // 0.8s–2.2s exact AR logo emerges + diagonal specular sweep
    val logoP = FastOutSlowInEasing.transform(phase(800f, 2200f))
    val sweepP = phase(1150f, 2350f)
    // 1.8s–2.8s RUAK wordmark + AI COMPANION subtitle
    val titleP = FastOutSlowInEasing.transform(phase(1800f, 2800f))
    // 2.5s–3.5s ENTER RUAK -> button
    val btnP = FastOutSlowInEasing.transform(phase(2500f, 3500f))

    val exitScale = 1f + exitProgress.value * 0.22f
    val exitAlpha = 1f - exitProgress.value

    fun triggerExit() {
        if (isExiting) return
        isExiting = true
        scope.launch {
            exitProgress.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
            delay(20)
            onEnter()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF030507))
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        // Atmospheric volumetric silver-gold bloom behind center
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .alpha(exitAlpha)
        ) {
            val cx = size.width / 2f
            val cy = size.height * 0.44f
            val radius = maxOf(size.width, size.height) * (0.28f + 0.34f * bloomP)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.14f * bloomP),
                        Color(0xFF6B7B94).copy(alpha = 0.08f * bloomP),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = radius
                ),
                radius = radius,
                center = Offset(cx, cy)
            )
        }

        // Centerpiece assembly (rings + exact AR logo + wordmark)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(bottom = 48.dp)
                .scale(exitScale)
                .alpha(exitAlpha)
        ) {
            Box(
                modifier = Modifier.size(268.dp),
                contentAlignment = Alignment.Center
            ) {
                // Concentric precision horology calibration rings
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val rOuter = size.minDimension * 0.48f
                    val rMid = size.minDimension * 0.42f
                    val rInner = size.minDimension * 0.36f

                    if (ringsP > 0f) {
                        val sweep = 360f * ringsP
                        rotate(degrees = -55f + 55f * ringsP, pivot = Offset(cx, cy)) {
                            drawArc(
                                color = Color(0xFF7C8A9E).copy(alpha = 0.42f * ringsP),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(cx - rOuter, cy - rOuter),
                                size = Size(rOuter * 2f, rOuter * 2f),
                                style = Stroke(1.0f)
                            )
                        }
                        rotate(degrees = 75f - 75f * ringsP, pivot = Offset(cx, cy)) {
                            drawArc(
                                color = palette.accent.copy(alpha = 0.50f * ringsP),
                                startAngle = 0f,
                                sweepAngle = sweep * 0.72f,
                                useCenter = false,
                                topLeft = Offset(cx - rMid, cy - rMid),
                                size = Size(rMid * 2f, rMid * 2f),
                                style = Stroke(1.3f, cap = StrokeCap.Butt)
                            )
                        }
                        drawArc(
                            color = palette.border.copy(alpha = 0.65f * ringsP),
                            startAngle = 90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(cx - rInner, cy - rInner),
                            size = Size(rInner * 2f, rInner * 2f),
                            style = Stroke(0.9f)
                        )

                        // Precision degree ticks
                        val tickCount = 60
                        val visibleTicks = (tickCount * ringsP).toInt()
                        for (i in 0 until visibleTicks) {
                            val a = (i * 6.0 - 90.0) * PI / 180.0
                            val major = i % 5 == 0
                            val t0 = rOuter - (if (major) 9f else 4f)
                            val t1 = rOuter + 1f
                            drawLine(
                                color = (if (major) palette.accent else Color(0xFF7C8A9E)).copy(
                                    alpha = if (major) 0.65f * ringsP else 0.30f * ringsP
                                ),
                                start = Offset(cx + cos(a).toFloat() * t0, cy + sin(a).toFloat() * t0),
                                end = Offset(cx + cos(a).toFloat() * t1, cy + sin(a).toFloat() * t1),
                                strokeWidth = if (major) 1.3f else 0.8f
                            )
                        }
                    }
                }

                // Exact provided AR logo asset with diagonal metallic specular sweep
                Box(
                    modifier = Modifier
                        .size(168.dp)
                        .scale(0.88f + 0.12f * logoP)
                        .alpha(logoP)
                        .drawWithContent {
                            drawContent()
                            if (sweepP in 0.01f..0.99f) {
                                val x = -size.width * 0.6f + sweepP * (size.width * 2.2f)
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.24f),
                                            palette.accent.copy(alpha = 0.18f),
                                            Color.Transparent
                                        ),
                                        start = Offset(x - 40f, 0f),
                                        end = Offset(x + 80f, size.height)
                                    ),
                                    blendMode = BlendMode.Screen
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ruak_ar_logo),
                        contentDescription = "RUAK emblem",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Chrome-platinum RUAK wordmark
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.alpha(titleP)
            ) {
                Text(
                    text = "RUAK",
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 36.sp,
                    letterSpacing = 12.sp,
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "AI COMPANION",
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    letterSpacing = 5.sp,
                    color = palette.textSecondary
                )
            }
        }

        // Sleek brushed-titanium chamfered ENTER RUAK button
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 52.dp)
                .alpha(btnP * exitAlpha)
                .scale(0.95f + 0.05f * btnP)
                .clip(AkShapes.Button)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF1A2230),
                            Color(0xFF283244),
                            Color(0xFF18202C)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = 0.55f),
                            Color(0xFFF3F7FC).copy(alpha = 0.45f),
                            palette.accent.copy(alpha = 0.65f)
                        )
                    ),
                    shape = AkShapes.Button
                )
                .clickable(enabled = btnP > 0.15f) { triggerExit() }
                .padding(horizontal = 36.dp, vertical = 15.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "ENTER RUAK",
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    letterSpacing = 2.6.sp,
                    color = palette.textPrimary
                )
                Text(
                    text = "→",
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = palette.accent
                )
            }
        }
    }
}
