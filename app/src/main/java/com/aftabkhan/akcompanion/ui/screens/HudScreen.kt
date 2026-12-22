package com.aftabkhan.akcompanion.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.core.model.CompanionMode
import com.aftabkhan.akcompanion.core.model.VoiceState
import com.aftabkhan.akcompanion.ui.components.AkBatLogo
import com.aftabkhan.akcompanion.ui.components.MorphAvatarCanvas
import com.aftabkhan.akcompanion.ui.state.AkUiState
import com.aftabkhan.akcompanion.ui.theme.akGlassPanel
import com.aftabkhan.akcompanion.ui.theme.akPalette
import java.util.Locale

@Composable
fun HudScreen(
    state: AkUiState,
    onModeSelect: (CompanionMode) -> Unit,
    onToggleAutoTalk: () -> Unit,
    onMicClick: () -> Unit,
    onSendMessage: (String) -> Unit,
    onOpenDossier: () -> Unit
) {
    val palette = akPalette()
    var drawerOpen by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val modeTint = when (state.settings.mode) {
        CompanionMode.SUKOON -> Color(0x18A77648)
        CompanionMode.NIGHT_OWL -> Color(0x52020306)
        CompanionMode.COMMAND -> Color(0x0D38E1C8)
        CompanionMode.YAAR -> Color.Transparent
    }

    LaunchedEffect(state.chatMessages.size, drawerOpen) {
        if (drawerOpen && state.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(state.chatMessages.lastIndex)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(modeTint)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 84.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Minimal Telemetry Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.clickable { onOpenDossier() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AkBatLogo(
                        modifier = Modifier
                            .width(44.dp)
                            .height(22.dp),
                        showScanAxes = false
                    )
                    Column {
                        Text(
                            text = "PHASE 01",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            letterSpacing = 1.6.sp,
                            color = palette.textMuted
                        )
                        Text(
                            text = state.settings.theme.displayName.uppercase(Locale.ROOT),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            letterSpacing = 1.1.sp,
                            color = palette.accent
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${state.telemetry.batteryPercent}%",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = palette.textMuted
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.voidBg.copy(alpha = 0.65f))
                            .border(1.dp, palette.hairline, RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val dotColor = when (state.voiceState) {
                            VoiceState.LISTENING -> Color(0xFF6EE7C8)
                            VoiceState.THINKING -> palette.accentSecondary
                            VoiceState.SPEAKING -> palette.accent
                            VoiceState.SUKOON -> Color(0xFFD9A066)
                            VoiceState.IDLE -> palette.accent
                        }
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Text(
                            text = if (state.voiceState == VoiceState.IDLE) "STANDBY" else state.voiceState.name,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            letterSpacing = 1.4.sp,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            // Mode Selector Pills
            Row(
                modifier = Modifier
                    .akGlassPanel(cornerRadius = 999.dp)
                    .padding(4.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CompanionMode.entries.forEach { mode ->
                    val selected = state.settings.mode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .then(
                                if (selected) {
                                    Modifier
                                        .background(palette.accent.copy(alpha = 0.16f))
                                        .border(1.dp, palette.accent.copy(alpha = 0.36f), RoundedCornerShape(999.dp))
                                } else Modifier
                            )
                            .clickable { onModeSelect(mode) }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = mode.label.uppercase(Locale.ROOT),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            letterSpacing = 1.1.sp,
                            color = if (selected) palette.textPrimary else palette.textMuted
                        )
                    }
                }
            }

            // Center Stage Avatar + Live Audio Ring
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                MorphAvatarCanvas(
                    avatarType = state.settings.avatar,
                    voiceState = state.voiceState,
                    audioLevel = state.audioLevel,
                    withVisualizerRing = true,
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .aspectRatio(1f)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "${state.settings.avatar.displayName.uppercase(Locale.ROOT)}  •  ${state.settings.mode.label.uppercase(Locale.ROOT)}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    letterSpacing = 1.8.sp,
                    color = palette.textMuted
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = state.chatMessages.lastOrNull()?.text.orEmpty(),
                    fontSize = 14.sp,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            // Control Bar: Auto-Talk | Mic Core | Silent Chat Drawer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .akGlassPanel(cornerRadius = 22.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (state.settings.autoTalk) palette.accent.copy(alpha = 0.16f)
                            else Color(0xFF10141C).copy(alpha = 0.65f)
                        )
                        .border(
                            1.dp,
                            if (state.settings.autoTalk) palette.accent.copy(alpha = 0.4f) else palette.hairline,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onToggleAutoTalk() }
                        .padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.GraphicEq,
                        contentDescription = "Auto-Talk",
                        tint = if (state.settings.autoTalk) palette.accent else palette.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "AUTO-TALK",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        letterSpacing = 1.sp,
                        color = if (state.settings.autoTalk) palette.accent else palette.textSecondary
                    )
                }

                val isListening = state.voiceState == VoiceState.LISTENING
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(
                            if (isListening) Color(0xFF6EE7C8).copy(alpha = 0.18f)
                            else palette.accent.copy(alpha = 0.16f)
                        )
                        .border(
                            1.5.dp,
                            if (isListening) Color(0xFF6EE7C8) else palette.accent.copy(alpha = 0.62f),
                            CircleShape
                        )
                        .clickable { onMicClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.Mic,
                        contentDescription = "Voice Input",
                        tint = if (isListening) Color(0xFF6EE7C8) else palette.textPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (drawerOpen) palette.accent.copy(alpha = 0.16f)
                            else Color(0xFF10141C).copy(alpha = 0.65f)
                        )
                        .border(
                            1.dp,
                            if (drawerOpen) palette.accent.copy(alpha = 0.4f) else palette.hairline,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { drawerOpen = !drawerOpen }
                        .padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Chat Drawer",
                        tint = if (drawerOpen) palette.accent else palette.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "CHAT",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        letterSpacing = 1.sp,
                        color = if (drawerOpen) palette.accent else palette.textSecondary
                    )
                }
            }
        }

        // Glassmorphic Sliding Chat Drawer
        AnimatedVisibility(
            visible = drawerOpen,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp)
                .padding(bottom = 78.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 280.dp, max = 440.dp)
                    .akGlassPanel(cornerRadius = 22.dp, elevated = true)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "DIRECT CHANNEL",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            letterSpacing = 1.6.sp,
                            color = palette.textPrimary
                        )
                        Text(
                            text = if (state.hasGeminiKey) state.settings.geminiModel.uppercase(Locale.ROOT) else "LOCAL CORE",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            color = if (state.hasGeminiKey) palette.accent else palette.textMuted
                        )
                    }
                    IconButton(onClick = { drawerOpen = false }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.chatMessages, key = { it.id }) { msg ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (msg.fromUser) Alignment.End else Alignment.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 280.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (msg.fromUser) palette.accent.copy(alpha = 0.16f)
                                        else Color(0xFF12161E).copy(alpha = 0.85f)
                                    )
                                    .border(
                                        1.dp,
                                        if (msg.fromUser) palette.accent.copy(alpha = 0.32f) else palette.hairline,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Column {
                                    Text(msg.text, fontSize = 13.sp, color = palette.textPrimary)
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = "${if (msg.fromUser) "YOU" else "AK"} • ${msg.timestamp}" + if (msg.source.isNotBlank()) " • ${msg.source}" else "",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 8.sp,
                                        color = palette.textMuted
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Seedha likho ya command do...", fontSize = 12.sp, color = palette.textMuted) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(999.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent.copy(alpha = 0.6f),
                            unfocusedBorderColor = palette.hairline,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        )
                    )
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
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
                            Icons.AutoMirrored.Outlined.Send,
                            contentDescription = "Send",
                            tint = palette.voidBg,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
