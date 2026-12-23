package com.aftabkhan.akcompanion.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.R
import com.aftabkhan.akcompanion.core.model.AkScreen
import com.aftabkhan.akcompanion.core.model.CompanionMode
import com.aftabkhan.akcompanion.core.model.RuakStatusBadge
import com.aftabkhan.akcompanion.core.model.VoiceState
import com.aftabkhan.akcompanion.ui.components.AiCoreStage
import com.aftabkhan.akcompanion.ui.components.FluidWaveformConsoleCanvas
import com.aftabkhan.akcompanion.ui.state.AkUiState
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.Exo2Font
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akGlassPanel
import com.aftabkhan.akcompanion.ui.theme.akPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: AkUiState,
    onOpenDrawer: () -> Unit,
    onOpenApiSetup: () -> Unit,
    onModeSelect: (CompanionMode) -> Unit,
    onToggleAutoTalk: () -> Unit,
    onNavigate: (AkScreen) -> Unit,
    onMicClick: () -> Unit,
    onCoreTap: () -> Unit,
    onSendMessage: (String) -> Unit
) {
    val palette = akPalette()
    var showChatSheet by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }

    // Real runtime status binding — never fake READY/ONLINE without active provider key
    val statusBadge = when (state.voiceState) {
        VoiceState.LISTENING -> RuakStatusBadge.LISTENING
        VoiceState.THINKING -> RuakStatusBadge.THINKING
        VoiceState.SPEAKING -> RuakStatusBadge.SPEAKING
        VoiceState.IDLE, VoiceState.CALM -> if (state.hasActiveAiKey) RuakStatusBadge.STANDBY else RuakStatusBadge.KEY_REQUIRED
    }
    val statusColor = when (statusBadge) {
        RuakStatusBadge.KEY_REQUIRED -> palette.warning
        RuakStatusBadge.LISTENING -> palette.accentSecondary
        RuakStatusBadge.THINKING -> palette.accentSecondary
        RuakStatusBadge.SPEAKING -> palette.accent
        RuakStatusBadge.STANDBY -> palette.accent
    }

    val modeTint = when (state.settings.mode) {
        CompanionMode.CALM -> palette.warning.copy(alpha = 0.03f)
        CompanionMode.NIGHT -> Color(0x3D000000)
        CompanionMode.COMMAND -> palette.accentSecondary.copy(alpha = 0.025f)
        CompanionMode.COMPANION -> Color.Transparent
    }

    val latestReply = state.chatMessages.lastOrNull { !it.fromUser }?.text
    val isMicActive = state.voiceState == VoiceState.LISTENING
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current

    LaunchedEffect(state.openChatRequestId) {
        if (state.openChatRequestId > 0) showChatSheet = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(modeTint)
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. TOP HEADER BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Menu,
                        contentDescription = "Open navigation menu",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(23.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Image(
                    painter = painterResource(id = R.drawable.ruak_ar_logo),
                    contentDescription = "RUAK logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    text = "RUAK",
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    letterSpacing = 3.2.sp,
                    color = palette.textPrimary
                )
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                // High-contrast real runtime status capsule
                Row(
                    modifier = Modifier
                        .clip(AkShapes.Control)
                        .background(
                            if (statusBadge == RuakStatusBadge.KEY_REQUIRED) palette.warning.copy(alpha = 0.12f)
                            else palette.surface
                        )
                        .border(
                            width = 1.dp,
                            color = if (statusBadge == RuakStatusBadge.KEY_REQUIRED) palette.warning.copy(alpha = 0.55f)
                            else palette.border,
                            shape = AkShapes.Control
                        )
                        .clickable { onOpenApiSetup() }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = statusBadge.label,
                        fontFamily = OxaniumFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        color = if (statusBadge == RuakStatusBadge.KEY_REQUIRED) palette.warning else palette.textPrimary
                    )
                }
                if (state.settings.wakeWordEnabled && state.isWakeWordReady) {
                    Row(
                        modifier = Modifier
                            .clip(AkShapes.Control)
                            .background(palette.accent.copy(alpha = 0.12f))
                            .border(1.dp, palette.accent.copy(alpha = 0.45f), AkShapes.Control)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(palette.accent))
                        Text(
                            text = "WAKE READY",
                            fontFamily = OxaniumFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 9.sp,
                            letterSpacing = 0.7.sp,
                            maxLines = 1,
                            color = palette.accent
                        )
                    }
                }
            }
        }

        // 2. CENTERPIECE HERO — LIVING KINETIC ASTROLABE CORE (Tap to barge-in when speaking)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            AiCoreStage(
                avatarType = state.settings.avatar,
                voiceState = state.voiceState,
                audioLevel = state.audioLevel,
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .aspectRatio(1f)
                    .clickable(enabled = state.voiceState == VoiceState.SPEAKING) { onCoreTap() }
            )
        }

        // 3. CURVED RADIAL MODE DIAL
        CurvedModeDial(
            selectedMode = state.settings.mode,
            onSelect = onModeSelect,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        )

        // 4. DYNAMIC REPLY / TRANSCRIPT SLOT (hidden until a real reply exists or toggled off!)
        AnimatedVisibility(
            visible = state.settings.showLiveTranscript && !latestReply.isNullOrBlank(),
            enter = fadeIn(tween(240)) + expandVertically(),
            exit = fadeOut(tween(180)) + shrinkVertically()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showChatSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = latestReply.orEmpty(),
                        fontFamily = Exo2Font,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
                val fb = state.lastActionFeedback
                if (fb != null) {
                    Row(
                        modifier = Modifier
                            .clip(AkShapes.Control)
                            .background(palette.surface)
                            .border(1.dp, palette.accent.copy(alpha = 0.55f), AkShapes.Control)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                        )
                        Text(
                            text = "${fb.badge} • ${fb.detail}",
                            fontFamily = OxaniumFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp,
                            color = palette.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // 5. 2x2 HIGH-CONTRAST QUICK-ACTION GRID
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickTile(
                    icon = Icons.Outlined.GraphicEq,
                    title = "VOICE CALL",
                    subtitle = "Hands-Free",
                    active = state.settings.autoTalk,
                    onClick = onToggleAutoTalk,
                    modifier = Modifier.weight(1f)
                )
                QuickTile(
                    icon = Icons.Outlined.CheckBox,
                    title = "QUICK TASK",
                    subtitle = "Tools & Lists",
                    active = false,
                    onClick = { onNavigate(AkScreen.TASKS) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickTile(
                    icon = Icons.Outlined.Shield,
                    title = "MEMORY",
                    subtitle = "Vault",
                    active = false,
                    onClick = { onNavigate(AkScreen.VAULT) },
                    modifier = Modifier.weight(1f)
                )
                QuickTile(
                    icon = Icons.Outlined.AutoAwesomeMosaic,
                    title = "MORPH LAB",
                    subtitle = "Avatars",
                    active = false,
                    onClick = { onNavigate(AkScreen.STUDIO) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // 6. BOTTOM VOICE CONSOLE & CONTINUOUS FLUID WAVEFORM BAR
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .padding(bottom = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            // Horizontal machined-obsidian waveform console rail
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .akGlassPanel(shape = AkShapes.Bar, borderColor = palette.border)
            ) {
                FluidWaveformConsoleCanvas(
                    voiceState = state.voiceState,
                    audioLevel = state.audioLevel,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(end = 74.dp)
                )

                // Clean integrated CHAT button on right end of console
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                        .height(38.dp)
                        .clip(AkShapes.Control)
                        .background(palette.chipFill)
                        .border(1.dp, palette.border, AkShapes.Control)
                        .clickable { showChatSheet = true }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "CHAT",
                        fontFamily = OxaniumFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp,
                        color = palette.textPrimary
                    )
                }
            }

            // Sculpted circular Mic trigger centered over waveform
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .shadow(
                        elevation = if (isMicActive) 20.dp else 10.dp,
                        shape = CircleShape,
                        ambientColor = palette.accent,
                        spotColor = palette.accent
                    )
                    .clip(CircleShape)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                if (isMicActive) palette.accent.copy(alpha = 0.40f) else Color(0xFF283242),
                                Color(0xFF0E131B)
                            )
                        )
                    )
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(
                            colors = if (isMicActive) {
                                listOf(palette.accent, Color(0xFFFFF1D4), palette.accent)
                            } else {
                                listOf(Color(0xFF8C9BB2), palette.accent.copy(alpha = 0.72f), Color(0xFF2C3645))
                            }
                        ),
                        shape = CircleShape
                    )
                    .clickable { onMicClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = "Voice Input",
                    tint = if (isMicActive) Color(0xFFFFF6E4) else palette.textPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }

    // Clean Chat ModalBottomSheet (zero starter messages!)
    if (showChatSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val listState = rememberLazyListState()

        LaunchedEffect(state.chatMessages.size) {
            if (state.chatMessages.isNotEmpty()) {
                listState.animateScrollToItem(state.chatMessages.lastIndex)
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showChatSheet = false },
            sheetState = sheetState,
            shape = AkShapes.Sheet,
            containerColor = palette.ambientBg,
            contentColor = palette.textPrimary,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 8.dp)
                        .width(42.dp)
                        .height(3.dp)
                        .background(palette.border)
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(470.dp)
                    .imePadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Conversation",
                        fontFamily = OxaniumFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        color = palette.textPrimary
                    )
                    Text(
                        text = state.settings.mode.label,
                        fontFamily = OxaniumFont,
                        fontSize = 12.sp,
                        color = palette.accent
                    )
                }

                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.border))

                if (state.chatMessages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No messages yet. Speak or type below to start.",
                            fontFamily = Exo2Font,
                            fontSize = 15.sp,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.chatMessages, key = { it.id }) { msg ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (msg.fromUser) Alignment.End else Alignment.Start
                            ) {
                                Box(
                                    modifier = Modifier
                                        .widthIn(max = 290.dp)
                                        .clip(AkShapes.Control)
                                        .background(if (msg.fromUser) palette.chipFill else palette.surface)
                                        .border(
                                            1.dp,
                                            if (msg.fromUser) palette.accent.copy(alpha = 0.55f) else palette.border,
                                            AkShapes.Control
                                        )
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = msg.text,
                                            fontFamily = Exo2Font,
                                            fontSize = 15.sp,
                                            lineHeight = 21.sp,
                                            color = palette.textPrimary
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = if (msg.fromUser) "You · ${msg.timestamp}" else "RUAK · ${msg.timestamp}",
                                            fontFamily = OxaniumFont,
                                            fontSize = 12.sp,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = {
                            Text(
                                text = "Message RUAK...",
                                fontFamily = Exo2Font,
                                fontSize = 15.sp,
                                color = palette.textSecondary
                            )
                        },
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontFamily = Exo2Font,
                            fontSize = 15.sp,
                            color = palette.textPrimary
                        ),
                        singleLine = true,
                        shape = AkShapes.Control,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                            cursorColor = palette.accent
                        )
                    )
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(AkShapes.Control)
                            .background(palette.accent)
                            .clickable {
                                if (draft.isNotBlank()) {
                                    onSendMessage(draft)
                                    draft = ""
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Send,
                            contentDescription = "Send",
                            tint = palette.voidBg,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CurvedModeDial(
    selectedMode: CompanionMode,
    onSelect: (CompanionMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = akPalette()
    val modes = CompanionMode.entries
    val targetIdx = modes.indexOf(selectedMode).toFloat()
    val animIdx by animateFloatAsState(
        targetValue = targetIdx,
        animationSpec = tween(durationMillis = 320),
        label = "mode_dial_arc"
    )

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        // Curved horology arc with sliding tungsten-gold highlight bar
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val r = w * 1.15f
            val arcCy = h - r + 6f
            val spanDeg = 46f
            val startDeg = 90f - spanDeg / 2f

            // Base structural arc hairline
            drawArc(
                color = palette.border,
                startAngle = startDeg,
                sweepAngle = spanDeg,
                useCenter = false,
                topLeft = Offset(cx - r, arcCy - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = 1.6f, cap = StrokeCap.Round)
            )

            // Fine precision tick marks along the curve
            val ticks = 25
            for (i in 0 until ticks) {
                val frac = i.toFloat() / (ticks - 1)
                val deg = startDeg + frac * spanDeg
                val rad = deg * PI / 180.0
                val major = i % 8 == 0
                val t0 = r - (if (major) 9f else 4f)
                val t1 = r + 1f
                drawLine(
                    color = if (major) palette.textSecondary.copy(alpha = 0.7f) else palette.border,
                    start = Offset(cx + cos(rad).toFloat() * t0, arcCy + sin(rad).toFloat() * t0),
                    end = Offset(cx + cos(rad).toFloat() * t1, arcCy + sin(rad).toFloat() * t1),
                    strokeWidth = if (major) 1.4f else 0.9f
                )
            }

            // Animated curved tungsten-gold active indicator segment
            val segSweep = spanDeg / 4f
            // Invert left-to-right because angles around bottom (90°) increase toward the left
            val activeFrac = (3f - animIdx) / 3f
            val segCenter = startDeg + segSweep * 0.5f + activeFrac * (spanDeg - segSweep)
            drawArc(
                color = palette.accent,
                startAngle = segCenter - segSweep * 0.36f,
                sweepAngle = segSweep * 0.72f,
                useCenter = false,
                topLeft = Offset(cx - r, arcCy - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = 3.2f, cap = StrokeCap.Round)
            )
        }

        // 4 Interactive Mode Stops following the subtle arc contour
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            modes.forEachIndexed { idx, mode ->
                val active = mode == selectedMode
                val edgeLift = if (idx == 0 || idx == 3) 0.dp else 6.dp
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = edgeLift)
                        .clickable { onSelect(mode) }
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        fontFamily = OxaniumFont,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 12.sp,
                        letterSpacing = 0.6.sp,
                        color = if (active) palette.accent else palette.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = akPalette()
    Box(
        modifier = modifier
            .height(68.dp)
            .akGlassPanel(
                shape = AkShapes.Tile,
                borderColor = if (active) palette.accent else palette.border,
                elevated = active
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(AkShapes.Control)
                    .background(if (active) palette.accent.copy(alpha = 0.16f) else palette.chipFill)
                    .border(
                        1.dp,
                        if (active) palette.accent.copy(alpha = 0.65f) else palette.border,
                        AkShapes.Control
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) palette.accent else palette.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    letterSpacing = 0.8.sp,
                    color = if (active) palette.accent else palette.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    fontFamily = Exo2Font,
                    fontSize = 12.sp,
                    color = palette.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}
