package com.aftabkhan.akcompanion.ui.screens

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
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.core.model.CompanionMode
import com.aftabkhan.akcompanion.core.model.VoiceState
import com.aftabkhan.akcompanion.ui.components.AiCoreStage
import com.aftabkhan.akcompanion.ui.components.AkLogo
import com.aftabkhan.akcompanion.ui.components.LiveWaveformStrip
import com.aftabkhan.akcompanion.ui.state.AkUiState
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.Exo2Font
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: AkUiState,
    onModeSelect: (CompanionMode) -> Unit,
    onToggleAutoTalk: () -> Unit,
    onMicClick: () -> Unit,
    onSendMessage: (String) -> Unit
) {
    val palette = akPalette()
    var showChatSheet by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }

    val modeTint = when (state.settings.mode) {
        CompanionMode.CALM -> palette.warning.copy(alpha = 0.055f)
        CompanionMode.NIGHT -> Color(0x45000000)
        CompanionMode.COMMAND -> palette.accent.copy(alpha = 0.03f)
        CompanionMode.COMPANION -> Color.Transparent
    }

    val isMicActive = state.voiceState == VoiceState.LISTENING
    val latestReply = state.chatMessages.lastOrNull()?.text.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(modeTint)
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Minimal Top Bar (Non-bat AK Logo + real battery & connection indicator)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AkLogo(modifier = Modifier.size(34.dp))
                Text(
                    text = "AK",
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    letterSpacing = 3.0.sp,
                    color = palette.textPrimary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BatteryStd,
                        contentDescription = "Battery",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${state.telemetry.batteryPercent}%",
                        fontFamily = OxaniumFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = palette.textSecondary
                    )
                }

                Icon(
                    imageVector = if (state.telemetry.isOnline) Icons.Outlined.Wifi else Icons.Outlined.WifiOff,
                    contentDescription = if (state.telemetry.isOnline) "Connected" else "Offline",
                    tint = if (state.telemetry.isOnline) palette.accent else palette.warning,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        // Precision top divider hairline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.75.dp)
                .background(palette.border)
        )

        Spacer(Modifier.height(16.dp))

        // 2. Sharp Chamfered Mode Switcher (Companion | Calm | Night | Command)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(AkShapes.Bar)
                .background(palette.surface.copy(alpha = 0.85f))
                .border(0.85.dp, palette.border, AkShapes.Bar)
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompanionMode.entries.forEach { mode ->
                val selected = state.settings.mode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(AkShapes.Control)
                        .then(
                            if (selected) {
                                Modifier
                                    .background(palette.accent.copy(alpha = 0.16f))
                                    .border(0.85.dp, palette.accent.copy(alpha = 0.55f), AkShapes.Control)
                            } else Modifier
                        )
                        .clickable { onModeSelect(mode) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        fontFamily = OxaniumFont,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 12.sp,
                        letterSpacing = 0.2.sp,
                        color = if (selected) palette.textPrimary else palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // 3. Center Hero Stage with max 2 minimal real-data corner lines
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // Top-left active avatar label
            Text(
                text = state.settings.avatar.displayName.uppercase(),
                fontFamily = OxaniumFont,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                letterSpacing = 1.4.sp,
                color = palette.textSecondary,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 4.dp)
            )

            // Top-right live state readout
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            when (state.voiceState) {
                                VoiceState.LISTENING -> palette.accent
                                VoiceState.THINKING -> palette.accentSecondary
                                VoiceState.SPEAKING -> palette.accent
                                VoiceState.CALM -> palette.warning
                                VoiceState.IDLE -> palette.accent.copy(alpha = 0.7f)
                            }
                        )
                )
                Text(
                    text = state.voiceState.displayLabel.uppercase(),
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    letterSpacing = 1.4.sp,
                    color = palette.textSecondary
                )
            }

            // Commanding living AiCoreStage
            AiCoreStage(
                avatarType = state.settings.avatar,
                voiceState = state.voiceState,
                audioLevel = state.audioLevel,
                lowPowerMode = state.settings.lowPowerMode,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(0.86f)
                    .aspectRatio(1f)
            )
        }

        // 4. Live Waveform Strip + Clean Borderless Reply Zone
        LiveWaveformStrip(
            voiceState = state.voiceState,
            audioLevel = state.audioLevel,
            lowPowerMode = state.settings.lowPowerMode,
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .height(34.dp)
        )

        Spacer(Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .clickable { showChatSheet = true },
            contentAlignment = Alignment.TopCenter
        ) {
            Text(
                text = latestReply,
                fontFamily = Exo2Font,
                fontSize = 16.sp,
                lineHeight = 23.sp,
                color = palette.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        Spacer(Modifier.height(10.dp))

        // 5. Primary Control Dock: Chamfered Auto-Talk | Glowing Central Mic | Chamfered Chat
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Auto-Talk Toggle
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(AkShapes.Control)
                    .background(
                        if (state.settings.autoTalk) palette.accent.copy(alpha = 0.14f)
                        else palette.surface.copy(alpha = 0.90f)
                    )
                    .border(
                        0.85.dp,
                        if (state.settings.autoTalk) palette.accent.copy(alpha = 0.65f) else palette.border,
                        AkShapes.Control
                    )
                    .clickable { onToggleAutoTalk() },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.GraphicEq,
                    contentDescription = "Auto-Talk",
                    tint = if (state.settings.autoTalk) palette.accent else palette.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "Auto-Talk",
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = if (state.settings.autoTalk) palette.textPrimary else palette.textSecondary,
                    maxLines = 1
                )
            }

            // Large Tactile Central Mic (single glowing primary control)
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .shadow(
                        elevation = if (isMicActive) 22.dp else 14.dp,
                        shape = AkShapes.Octagon,
                        ambientColor = palette.accent,
                        spotColor = palette.accent
                    )
                    .clip(AkShapes.Octagon)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.accent.copy(alpha = if (isMicActive) 0.42f else 0.24f),
                                palette.surface
                            )
                        )
                    )
                    .border(
                        width = 1.4.dp,
                        color = if (isMicActive) palette.textPrimary else palette.accent,
                        shape = AkShapes.Octagon
                    )
                    .clickable { onMicClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = "Speak",
                    tint = if (isMicActive) palette.textPrimary else palette.accent,
                    modifier = Modifier.size(28.dp)
                )
            }

            // Chat Drawer Trigger
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(AkShapes.Control)
                    .background(
                        if (showChatSheet) palette.accent.copy(alpha = 0.14f)
                        else palette.surface.copy(alpha = 0.90f)
                    )
                    .border(
                        0.85.dp,
                        if (showChatSheet) palette.accent.copy(alpha = 0.65f) else palette.border,
                        AkShapes.Control
                    )
                    .clickable { showChatSheet = true },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Chat",
                    tint = if (showChatSheet) palette.accent else palette.textSecondary,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "Chat",
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = if (showChatSheet) palette.textPrimary else palette.textSecondary,
                    maxLines = 1
                )
            }
        }
    }

    // Clean Chamfered Chat ModalBottomSheet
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
            containerColor = palette.surface,
            contentColor = palette.textPrimary,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 8.dp)
                        .width(42.dp)
                        .height(3.dp)
                        .background(palette.accent.copy(alpha = 0.4f))
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(480.dp)
                    .imePadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp)
            ) {
                Text(
                    text = "Conversation",
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = palette.textPrimary,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.75.dp)
                        .background(palette.border)
                )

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
                                    .background(
                                        if (msg.fromUser) palette.accent.copy(alpha = 0.14f)
                                        else palette.voidBg.copy(alpha = 0.72f)
                                    )
                                    .border(
                                        0.75.dp,
                                        if (msg.fromUser) palette.accent.copy(alpha = 0.45f) else palette.border,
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
                                        text = if (msg.fromUser) "You · ${msg.timestamp}" else "AK · ${msg.timestamp}",
                                        fontFamily = OxaniumFont,
                                        fontSize = 12.sp,
                                        color = palette.textSecondary.copy(alpha = 0.7f)
                                    )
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
                                text = "Message AK...",
                                fontFamily = Exo2Font,
                                fontSize = 15.sp,
                                color = palette.textSecondary.copy(alpha = 0.6f)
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
