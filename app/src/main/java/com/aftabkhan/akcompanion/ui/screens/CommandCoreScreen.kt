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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.ui.state.AkUiState
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.Exo2Font
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akGlassPanel
import com.aftabkhan.akcompanion.ui.theme.akPalette

/**
 * Interim cleaned Tasks screen (kept compiling cleanly inside the new docked Scaffold pending Step 2 redesign).
 */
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
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Tasks", fontFamily = OxaniumFont, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
            Text("Quick actions, timer, notes, and device controls.", fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textSecondary)
        }

        CommandCard("Alarm & Timer") {
            Text(state.timerState.formatted, fontFamily = OxaniumFont, fontSize = 32.sp, fontWeight = FontWeight.SemiBold, color = palette.accent)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(300 to "5m", 900 to "15m", 1500 to "25m", 3000 to "50m").forEach { (sec, label) ->
                    PillButton(label, false) { onPresetTimer(sec) }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AkActionBtn(if (state.timerState.isRunning) "Pause" else "Start", Modifier.weight(1f)) { onToggleTimer() }
                AkActionBtn("Reset", Modifier.width(96.dp), secondary = true) { onResetTimer() }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AkField(alarmHour, { alarmHour = it.filter(Char::isDigit).take(2) }, "HH", Modifier.width(68.dp))
                Text(":", color = palette.textSecondary)
                AkField(alarmMin, { alarmMin = it.filter(Char::isDigit).take(2) }, "MM", Modifier.width(68.dp))
                AkActionBtn("Set Alarm", Modifier.weight(1f), secondary = true) {
                    onSetAlarm(alarmHour.toIntOrNull() ?: 7, alarmMin.toIntOrNull() ?: 0)
                }
            }
        }

        CommandCard("Dialer") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AkField(dialInput, { dialInput = it }, "Name or phone number", Modifier.weight(1f))
                AkActionBtn("Dial", Modifier.width(86.dp)) { onDial(dialInput) }
            }
        }

        CommandCard("Flashlight") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (state.torchEnabled) "Flashlight is on" else "Flashlight is off", fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textSecondary)
                AkActionBtn(if (state.torchEnabled) "Turn Off" else "Turn On", Modifier.width(120.dp), secondary = !state.torchEnabled) {
                    onToggleTorch()
                }
            }
        }

        CommandCard("App Launcher") {
            val quickNames = listOf("WhatsApp", "YouTube", "Camera", "Spotify", "Maps", "Chrome", "Instagram", "Settings", "Clock")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickNames.forEach { name ->
                    PillButton(name, false) { onLaunchApp(name) }
                }
            }
        }

        CommandCard("Notes & Checklist") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AkField(taskDraft, { taskDraft = it }, "Add a note or task", Modifier.weight(1f))
                AkActionBtn("Add", Modifier.width(78.dp)) {
                    if (taskDraft.isNotBlank()) {
                        onAddTask(taskDraft)
                        taskDraft = ""
                    }
                }
            }
            if (state.quickTasks.isEmpty()) {
                Text(
                    "No tasks yet. Add your first note above or tell AK.",
                    fontFamily = Exo2Font,
                    fontSize = 15.sp,
                    color = palette.textSecondary
                )
            } else {
                state.quickTasks.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.voidBg.copy(alpha = 0.55f))
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = item.isDone,
                            onCheckedChange = { onToggleTask(item.id) },
                            colors = CheckboxDefaults.colors(checkedColor = palette.accent, uncheckedColor = palette.textSecondary)
                        )
                        Text(
                            text = item.text,
                            fontFamily = Exo2Font,
                            fontSize = 15.sp,
                            color = if (item.isDone) palette.textSecondary else palette.textPrimary,
                            textDecoration = if (item.isDone) TextDecoration.LineThrough else null,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = "Delete",
                            tint = palette.textSecondary,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable { onDeleteTask(item.id) }
                        )
                    }
                }
            }
        }

        CommandCard("System Controls") {
            Text("Media Volume: ${state.telemetry.mediaVolumePercent}%", fontFamily = OxaniumFont, fontSize = 12.sp, color = palette.textSecondary)
            Slider(
                value = state.telemetry.mediaVolumePercent.toFloat(),
                onValueChange = { onVolumeChange(it.toInt()) },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent, inactiveTrackColor = palette.border)
            )
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("wifi" to "Wi-Fi", "bluetooth" to "Bluetooth", "display" to "Display", "power" to "Power").forEach { (id, label) ->
                    PillButton(label, false) { onOpenSettingsPanel(id) }
                }
            }
        }

        CommandCard("Web Search") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AkField(searchDraft, { searchDraft = it }, "Search query or URL", Modifier.weight(1f))
                AkActionBtn("Open", Modifier.width(82.dp)) { onWebSearch(searchDraft) }
            }
        }

        CommandCard("Messaging") {
            AkField(msgPhone, { msgPhone = it }, "Phone number (optional)", Modifier.fillMaxWidth())
            AkField(msgBody, { msgBody = it }, "Message draft", Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AkActionBtn("WhatsApp", Modifier.weight(1f)) { onWhatsAppDraft(msgPhone, msgBody) }
                AkActionBtn("SMS", Modifier.weight(1f), secondary = true) { onSmsDraft(msgPhone, msgBody) }
            }
        }
    }
}

@Composable
private fun CommandCard(title: String, content: @Composable () -> Unit) {
    val palette = akPalette()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .akGlassPanel(shape = AkShapes.Panel)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, fontFamily = OxaniumFont, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
        content()
    }
}

@Composable
internal fun AkActionBtn(label: String, modifier: Modifier = Modifier, secondary: Boolean = false, onClick: () -> Unit) {
    val palette = akPalette()
    Box(
        modifier = modifier
            .clip(AkShapes.Control)
            .background(if (secondary) palette.surface else palette.accent.copy(alpha = 0.16f))
            .border(0.85.dp, if (secondary) palette.border else palette.accent, AkShapes.Control)
            .clickable { onClick() }
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = OxaniumFont,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            color = if (secondary) palette.textSecondary else palette.textPrimary
        )
    }
}

@Composable
internal fun AkField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    val palette = akPalette()
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(placeholder, fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textSecondary.copy(alpha = 0.65f)) },
        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textPrimary),
        singleLine = true,
        modifier = modifier,
        shape = AkShapes.Control,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.accent,
            unfocusedBorderColor = palette.border,
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary,
            cursorColor = palette.accent
        )
    )
}
