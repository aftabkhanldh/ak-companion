package com.aftabkhan.akcompanion.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.core.data.local.ChatSessionEntity
import com.aftabkhan.akcompanion.core.data.repository.ChatSessionRepository
import com.aftabkhan.akcompanion.core.model.CompanionMode
import com.aftabkhan.akcompanion.ui.state.AkUiState
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.Exo2Font
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akGlassPanel
import com.aftabkhan.akcompanion.ui.theme.akPalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ConversationHistoryScreen(
    state: AkUiState,
    onOpenDrawer: () -> Unit,
    onContinueSession: (ChatSessionEntity) -> Unit,
    onDeleteSession: (String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val palette = akPalette()
    val clipboard = LocalClipboardManager.current
    var query by remember { mutableStateOf("") }
    var viewing by remember { mutableStateOf<ChatSessionEntity?>(null) }
    var confirmDelete by remember { mutableStateOf<ChatSessionEntity?>(null) }

    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFmt = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }

    val currentViewing = viewing
    if (currentViewing != null) {
        val messages = remember(currentViewing.messagesJson) {
            ChatSessionRepository.decodeMessages(currentViewing.messagesJson)
        }
        val modeLabel = runCatching { CompanionMode.valueOf(currentViewing.mode).label }.getOrDefault(currentViewing.mode)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(top = 6.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = { viewing = null }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(modeLabel, fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 1.4.sp, color = palette.accent)
                }
                IconButton(onClick = { confirmDelete = currentViewing }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete session", tint = palette.danger)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                messages.forEach { msg ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (msg.fromUser) Alignment.End else Alignment.Start
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .akGlassPanel(
                                    shape = AkShapes.Control,
                                    borderColor = if (msg.fromUser) palette.accent.copy(alpha = 0.55f) else palette.border
                                )
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(msg.text, fontFamily = Exo2Font, fontSize = 15.sp, lineHeight = 21.sp, color = palette.textPrimary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (msg.fromUser) "You · ${msg.timestamp}" else "RUAK · ${msg.timestamp}",
                                    fontFamily = OxaniumFont,
                                    fontSize = 11.5.sp,
                                    color = palette.textSecondary
                                )
                                Icon(
                                    Icons.Outlined.ContentCopy,
                                    contentDescription = "Copy message",
                                    tint = palette.textSecondary,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable {
                                            clipboard.setText(AnnotatedString(msg.text))
                                            onShowToast("Message copied")
                                        }
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(AkShapes.Button)
                    .background(palette.accent)
                    .clickable {
                        onContinueSession(currentViewing)
                        viewing = null
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("CONTINUE IN CHAT", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, letterSpacing = 1.4.sp, color = palette.voidBg)
            }
        }
    } else {
        val filtered = remember(state.chatSessions, query) {
            val q = query.trim().lowercase(Locale.ROOT)
            if (q.isEmpty()) state.chatSessions
            else state.chatSessions.filter {
                it.title.lowercase(Locale.ROOT).contains(q) ||
                    it.messagesJson.lowercase(Locale.ROOT).contains(q) ||
                    it.mode.lowercase(Locale.ROOT).contains(q)
            }
        }

        val grouped = remember(filtered) {
            filtered.groupBy { bucketLabel(it.updatedAt) }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(top = 6.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenDrawer, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Outlined.Menu, contentDescription = "Open menu", tint = palette.textPrimary)
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    "CONVERSATION HISTORY",
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    letterSpacing = 1.8.sp,
                    color = palette.textPrimary
                )
            }

            if (state.chatSessions.isNotEmpty()) {
                AkField(query, { query = it }, "Search conversations...", Modifier.fillMaxWidth())
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp)
                            .akGlassPanel(shape = AkShapes.Panel)
                            .padding(26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            if (state.chatSessions.isEmpty()) {
                                "No conversations recorded yet. Start speaking or open Chat on Home."
                            } else {
                                "No matching conversations found."
                            },
                            fontFamily = Exo2Font,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    listOf("Today", "Yesterday", "Earlier").forEach { bucket ->
                        val items = grouped[bucket] ?: return@forEach
                        SectionLabel(bucket)
                        items.forEach { session ->
                            val modePretty = session.mode.lowercase(Locale.ROOT).replaceFirstChar { it.uppercase() }
                            val stamp = if (bucket == "Today") timeFmt.format(Date(session.updatedAt))
                            else "${dateFmt.format(Date(session.updatedAt))} · ${timeFmt.format(Date(session.updatedAt))}"

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .akGlassPanel(shape = AkShapes.Tile)
                                    .clickable { viewing = session }
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(AkShapes.Control)
                                            .background(palette.accent.copy(alpha = 0.14f))
                                            .border(1.dp, palette.accent.copy(alpha = 0.45f), AkShapes.Control)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(modePretty, fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = palette.accent)
                                    }
                                    Text(stamp, fontFamily = OxaniumFont, fontSize = 11.5.sp, color = palette.textSecondary)
                                }
                                Text(
                                    session.title,
                                    fontFamily = Exo2Font,
                                    fontSize = 15.sp,
                                    color = palette.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${session.messageCount} ${if (session.messageCount == 1) "message" else "messages"}",
                                    fontFamily = OxaniumFont,
                                    fontSize = 11.5.sp,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    confirmDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            containerColor = palette.ambientBg,
            title = { Text("Delete Session", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, color = palette.textPrimary) },
            text = { Text("Remove this conversation permanently?", fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSession(target.id)
                    if (viewing?.id == target.id) viewing = null
                    confirmDelete = null
                }) { Text("Delete", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, color = palette.danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text("Cancel", fontFamily = OxaniumFont, color = palette.textSecondary) }
            }
        )
    }
}

private fun bucketLabel(ts: Long): String {
    val calNow = Calendar.getInstance()
    val calMsg = Calendar.getInstance().apply { timeInMillis = ts }
    val sameYear = calNow.get(Calendar.YEAR) == calMsg.get(Calendar.YEAR)
    val dayDiff = calNow.get(Calendar.DAY_OF_YEAR) - calMsg.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && dayDiff == 0 -> "Today"
        sameYear && dayDiff == 1 -> "Yesterday"
        else -> "Earlier"
    }
}
