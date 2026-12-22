package com.aftabkhan.akcompanion.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.ui.state.AkUiState
import com.aftabkhan.akcompanion.ui.theme.akGlassPanel
import com.aftabkhan.akcompanion.ui.theme.akPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommandCoreScreen(
    state: AkUiState,
    onPresetTimer: (Int) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSetAlarm: (Int, Int) -> Unit,
    onDial: (String) -> Unit,
    onToggleTorch: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onAddTask: (String) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onOpenSettingsPanel: (String) -> Unit,
    onWebSearch: (String) -> Unit,
    onWhatsAppDraft: (String, String) -> Unit,
    onSmsDraft: (String, String) -> Unit
) {
    val palette = akPalette()
    var dialInput by remember { mutableStateOf("") }
    var alarmHour by remember { mutableStateOf("07") }
    var alarmMin by remember { mutableStateOf("00") }
    var taskDraft by remember { mutableStateOf("") }
    var searchDraft by remember { mutableStateOf("") }
    var msgPhone by remember { mutableStateOf("") }
    var msgBody by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 14.dp, bottom = 94.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text("TASK EXECUTION", fontFamily = FontFamily.Monospace, fontSize = 10.sp, letterSpacing = 2.sp, color = palette.textMuted)
            Text("Command Core", fontSize = 22.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
            Text("8 native Android Intent & hardware execution modules.", fontSize = 12.sp, color = palette.textMuted)
        }

        // Telemetry Strip
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TeleBox("BATTERY", "${state.telemetry.batteryPercent}%", if (state.telemetry.isCharging) "CHARGING" else "ACTIVE", Modifier.weight(1f))
            TeleBox("MEDIA VOL", "${state.telemetry.mediaVolumePercent}%", "AUDIOMANAGER", Modifier.weight(1f))
            TeleBox("TORCH", if (state.torchEnabled) "ON" else "OFF", "CAMERA FLASH", Modifier.weight(1f))
        }

        // 01 / Alarm & Focus Timer
        CommandCard("01", "Alarm & Focus Timer") {
            Text(state.timerState.formatted, fontFamily = FontFamily.Monospace, fontSize = 30.sp, color = palette.accent)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(300 to "5m", 900 to "15m", 1500 to "25m", 3000 to "50m").forEach { (sec, label) ->
                    PillButton(label, false) { onPresetTimer(sec) }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AkActionBtn(if (state.timerState.isRunning) "PAUSE" else "START", Modifier.weight(1f)) { onToggleTimer() }
                AkActionBtn("RESET", Modifier.width(90.dp), secondary = true) { onResetTimer() }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AkField(alarmHour, { alarmHour = it.filter(Char::isDigit).take(2) }, "HH", Modifier.width(66.dp))
                Text(":", color = palette.textMuted)
                AkField(alarmMin, { alarmMin = it.filter(Char::isDigit).take(2) }, "MM", Modifier.width(66.dp))
                AkActionBtn("SET ALARM", Modifier.weight(1f), secondary = true) {
                    onSetAlarm(alarmHour.toIntOrNull() ?: 7, alarmMin.toIntOrNull() ?: 0)
                }
            }
        }

        // 02 / Direct Call & 03 / Torch
        CommandCard("02", "Direct Call / Dialer") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AkField(dialInput, { dialInput = it }, "Name ya phone number", Modifier.weight(1f))
                AkActionBtn("DIAL", Modifier.width(84.dp)) { onDial(dialInput) }
            }
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("03", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = palette.accent)
                    Text("Flashlight / Torch", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                }
                AkActionBtn(if (state.torchEnabled) "TORCH: ON" else "TORCH: OFF", Modifier.width(126.dp), secondary = !state.torchEnabled) {
                    onToggleTorch()
                }
            }
        }

        // 04 / Launch Installed Apps
        CommandCard("04", "App Launcher (PackageManager)") {
            val quickNames = listOf("WhatsApp", "YouTube", "Camera", "Spotify", "Maps", "Chrome", "Instagram", "Settings", "Clock")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickNames.forEach { name ->
                    PillButton(name, false) { onLaunchApp(name) }
                }
            }
            if (state.installedApps.isNotEmpty()) {
                Text("${state.installedApps.size} launchable apps indexed", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = palette.textMuted)
            }
        }

        // 05 / Quick Notes & Task Checklist
        CommandCard("05", "Quick Notes & Checklist") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AkField(taskDraft, { taskDraft = it }, "Note ya task likho...", Modifier.weight(1f))
                AkActionBtn("ADD", Modifier.width(74.dp)) {
                    if (taskDraft.isNotBlank()) {
                        onAddTask(taskDraft)
                        taskDraft = ""
                    }
                }
            }
            state.quickTasks.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.voidBg.copy(alpha = 0.55f))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = item.isDone,
                        onCheckedChange = { onToggleTask(item.id) },
                        colors = CheckboxDefaults.colors(checkedColor = palette.accent, uncheckedColor = palette.textMuted)
                    )
                    Text(
                        text = item.text,
                        fontSize = 12.sp,
                        color = if (item.isDone) palette.textMuted else palette.textPrimary,
                        textDecoration = if (item.isDone) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = "Delete",
                        tint = palette.textMuted,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { onDeleteTask(item.id) }
                    )
                }
            }
        }

        // 06 / System Quick Controls
        CommandCard("06", "System Quick Controls") {
            Text("MEDIA VOLUME: ${state.telemetry.mediaVolumePercent}%", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = palette.textSecondary)
            Slider(
                value = state.telemetry.mediaVolumePercent.toFloat(),
                onValueChange = { onVolumeChange(it.toInt()) },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent, inactiveTrackColor = palette.hairline)
            )
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("wifi" to "Wi-Fi", "bluetooth" to "Bluetooth", "display" to "Display", "power" to "Power").forEach { (id, label) ->
                    PillButton(label, false) { onOpenSettingsPanel(id) }
                }
            }
        }

        // 07 / Web Search & 08 / WhatsApp / SMS Draft
        CommandCard("07", "Web Search & Messaging Drafts") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AkField(searchDraft, { searchDraft = it }, "Search query ya URL...", Modifier.weight(1f))
                AkActionBtn("OPEN", Modifier.width(78.dp)) { onWebSearch(searchDraft) }
            }
            Spacer(Modifier.height(6.dp))
            Text("08 / WHATSAPP & SMS DRAFT", fontFamily = FontFamily.Monospace, fontSize = 9.sp, letterSpacing = 1.4.sp, color = palette.accent)
            AkField(msgPhone, { msgPhone = it }, "Phone (optional with country code)", Modifier.fillMaxWidth())
            AkField(msgBody, { msgBody = it }, "Pre-filled message...", Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AkActionBtn("WHATSAPP", Modifier.weight(1f)) { onWhatsAppDraft(msgPhone, msgBody) }
                AkActionBtn("SMS DRAFT", Modifier.weight(1f), secondary = true) { onSmsDraft(msgPhone, msgBody) }
            }
        }

        if (state.commandLog.isNotEmpty()) {
            SectionLabel("EXECUTION LOG")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .akGlassPanel(cornerRadius = 14.dp)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                state.commandLog.take(6).forEach { line ->
                    Text(line, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = palette.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun TeleBox(label: String, value: String, sub: String, modifier: Modifier = Modifier) {
    val palette = akPalette()
    Column(
        modifier = modifier
            .akGlassPanel(cornerRadius = 14.dp)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, fontFamily = FontFamily.Monospace, fontSize = 8.sp, letterSpacing = 1.2.sp, color = palette.textMuted)
        Text(value, fontFamily = FontFamily.Monospace, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
        Text(sub, fontFamily = FontFamily.Monospace, fontSize = 8.sp, color = palette.accent)
    }
}

@Composable
private fun CommandCard(index: String, title: String, content: @Composable () -> Unit) {
    val palette = akPalette()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .akGlassPanel(cornerRadius = 18.dp)
            .padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.accent.copy(alpha = 0.12f))
                    .border(1.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(index, fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = palette.accent)
            }
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
        }
        content()
    }
}

@Composable
internal fun AkActionBtn(label: String, modifier: Modifier = Modifier, secondary: Boolean = false, onClick: () -> Unit) {
    val palette = akPalette()
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (secondary) palette.voidBg.copy(alpha = 0.65f) else palette.accent.copy(alpha = 0.16f))
            .border(1.dp, if (secondary) palette.hairline else palette.accent.copy(alpha = 0.44f), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontFamily = FontFamily.Monospace, fontSize = 10.sp, letterSpacing = 1.sp, color = if (secondary) palette.textSecondary else palette.textPrimary)
    }
}

@Composable
internal fun AkField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    val palette = akPalette()
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(placeholder, fontSize = 12.sp, color = palette.textMuted) },
        singleLine = true,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.accent.copy(alpha = 0.6f),
            unfocusedBorderColor = palette.hairline,
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary
        )
    )
}
