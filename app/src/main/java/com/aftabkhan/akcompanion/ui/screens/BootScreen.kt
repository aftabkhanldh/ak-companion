package com.aftabkhan.akcompanion.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.ui.components.AkBatLogo
import com.aftabkhan.akcompanion.ui.theme.akPalette
import kotlinx.coroutines.delay

@Composable
fun BootScreen(onComplete: () -> Unit) {
    val palette = akPalette()
    var status by remember { mutableStateOf("INITIALIZING CORE") }
    var progress by remember { mutableFloatStateOf(0.08f) }

    val inf = rememberInfiniteTransition(label = "boot_sweep")
    val sweepAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "boot_angle"
    )

    LaunchedEffect(Unit) {
        delay(280); status = "OPTICS ONLINE"; progress = 0.28f
        delay(320); status = "MEMORY VAULT MOUNTED"; progress = 0.62f
        delay(320); status = "VOICE CORE STANDBY"; progress = 0.88f
        delay(320); status = "AK ONLINE"; progress = 1.0f
        delay(260); onComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF030406))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onComplete
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(224.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension * 0.48f
                    drawCircle(palette.hairline, radius = r, style = Stroke(1.2f))
                    rotate(sweepAngle) {
                        drawArc(
                            color = palette.accent.copy(alpha = 0.78f),
                            startAngle = -90f,
                            sweepAngle = 82f,
                            useCenter = false,
                            topLeft = Offset(size.width / 2f - r, size.height / 2f - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(2f, cap = StrokeCap.Round)
                        )
                    }
                    drawCircle(palette.accentSecondary.copy(alpha = 0.14f), radius = r * 0.78f, style = Stroke(1f))
                }
                AkBatLogo(
                    modifier = Modifier
                        .width(152.dp)
                        .height(72.dp)
                )
            }

            Spacer(Modifier.height(28.dp))

            Text(
                text = status,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                letterSpacing = 2.6.sp,
                color = palette.textSecondary
            )

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .width(220.dp)
                    .height(2.dp)
                    .background(Color.White.copy(alpha = 0.10f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(2.dp)
                        .background(palette.accent)
                )
            }
        }

        Text(
            text = "TAP TO ENTER",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            letterSpacing = 2.2.sp,
            color = palette.textMuted,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .clickable { onComplete() }
                .height(64.dp)
        )
    }
}
