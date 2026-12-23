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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.ui.components.AkLogo
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akPalette
import kotlinx.coroutines.delay

@Composable
fun BootScreen(onComplete: () -> Unit) {
    val palette = akPalette()
    var status by remember { mutableStateOf("Starting") }
    var progress by remember { mutableFloatStateOf(0.10f) }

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
        delay(260); status = "Loading interface"; progress = 0.36f
        delay(280); status = "Preparing memory"; progress = 0.72f
        delay(280); status = "Ready"; progress = 1.0f
        delay(240); onComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.voidBg)
            .navigationBarsPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onComplete
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(196.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension * 0.48f
                    drawCircle(palette.border, radius = r, style = Stroke(1.0f))
                    rotate(sweepAngle) {
                        drawArc(
                            color = palette.accent.copy(alpha = 0.75f),
                            startAngle = -90f,
                            sweepAngle = 76f,
                            useCenter = false,
                            topLeft = Offset(size.width / 2f - r, size.height / 2f - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(2f, cap = StrokeCap.Butt)
                        )
                    }
                }
                AkLogo(modifier = Modifier.size(104.dp))
            }

            Spacer(Modifier.height(26.dp))

            Text(
                text = status.uppercase(),
                fontFamily = OxaniumFont,
                fontSize = 12.sp,
                letterSpacing = 2.0.sp,
                color = palette.textSecondary
            )

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .width(200.dp)
                    .height(2.dp)
                    .background(palette.surface)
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
            text = "TAP TO CONTINUE",
            fontFamily = OxaniumFont,
            fontSize = 12.sp,
            letterSpacing = 1.6.sp,
            color = palette.textSecondary.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
        )
    }
}
