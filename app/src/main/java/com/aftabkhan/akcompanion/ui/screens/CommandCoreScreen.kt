package com.aftabkhan.akcompanion.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.core.model.AkRoute
import com.aftabkhan.akcompanion.ui.state.AkUiState
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.Exo2Font
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akGlassPanel
import com.aftabkhan.akcompanion.ui.theme.akPalette
import java.util.Locale

private enum class TaskSheet {
    ALARM_TIMER, DIALER, APPS, CONTROLS, WEB, MESSAGING
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommandCoreScreen(
    state: AkUiState,
    onOpenDrawer: () -> Unit,
    onNavigateRoute: (AkRoute) -> Unit,
    onPresetTimer: (Int) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSetAlarm: (Int, Int) -> Unit,
    onSetSystemTimer: (Int) -> Unit,
    onSearchContacts: (String) -> Unit,
    onCallTarget: (String, Boolean) -> Unit,
    onToggleTorch: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onAddTask: (String) -> Unit,
    onUpdateTask: (String, String) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onAddRoutine: (String, String, String) -> Unit,
    onToggleRoutine: (String) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onMediaVolumeChange: (Int) -> Unit,
    onRingVolumeChange: (Int) -> Unit,
    onLockScreenNow: () -> Unit,
    onOpenSettingsPanel: (String) -> Unit,
    onWebSearch: (String) -> Unit,
    onWhatsAppDraft: (String, String) -> Unit,
    onSmsDraft: (String, String) -> Unit
) {
    // Route directly to dedicated clean views for Notes & Checklists / Routines & Reminders
    if (state.activeRoute == AkRoute.NOTES_CHECKLISTS) {
        NotesAndChecklistsView(
            state = state,
            onBack = { onNavigateRoute(AkRoute.TASK_TOOLS) },
            onAddTask = onAddTask,
            onUpdateTask = onUpdateTask,
            onToggleTask = onToggleTask,
            onDeleteTask = onDeleteTask
        )
        return
    }
    if (state.activeRoute == AkRoute.ROUTINES) {
        RoutinesView(
            state = state,
            onBack = { onNavigateRoute(AkRoute.TASK_TOOLS) },
            onAddRoutine = onAddRoutine,
            onToggleRoutine = onToggleRoutine,
            onDeleteRoutine = onDeleteRoutine
        )
        return
    }

    val palette = akPalette()
    var activeSheet by remember { mutableStateOf<TaskSheet?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onOpenDrawer, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Outlined.Menu, contentDescription = "Open menu", tint = palette.textPrimary)
            }
            Spacer(Modifier.width(6.dp))
            Text("TASKS", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, letterSpacing = 2.8.sp, color = palette.textPrimary)
        }

        // Live Telemetry Header Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .akGlassPanel(shape = AkShapes.Bar)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TelemetryStat(
                icon = Icons.Outlined.BatteryStd,
                label = if (state.telemetry.isCharging) "CHARGING" else "BATTERY",
                value = "${state.telemetry.batteryPercent}%"
            )
            TelemetryStat(
                icon = Icons.Outlined.VolumeUp,
                label = "VOLUME",
                value = "${state.telemetry.mediaVolumePercent}%"
            )
            TelemetryStat(
                icon = Icons.Outlined.FlashlightOn,
                label = "TORCH",
                value = if (state.torchEnabled) "ON" else "OFF",
                highlighted = state.torchEnabled
            )
        }

        // 2-Column Chamfered Tool Grid (9 tools)
        ToolGridRow {
            ToolTile(Icons.Outlined.Alarm, "Alarm & Timer", if (state.timerState.isRunning) state.timerState.formatted else "Countdown", false, Modifier.weight(1f)) {
                activeSheet = TaskSheet.ALARM_TIMER
            }
            ToolTile(Icons.Outlined.Call, "Dialer & Calls", "Contacts & dial", false, Modifier.weight(1f)) {
                onSearchContacts("")
                activeSheet = TaskSheet.DIALER
            }
        }
        ToolGridRow {
            ToolTile(Icons.Outlined.FlashlightOn, "Flashlight", if (state.torchEnabled) "Active" else "Tap to toggle", state.torchEnabled, Modifier.weight(1f)) {
                onToggleTorch()
            }
            ToolTile(Icons.Outlined.Apps, "App Launcher", "${state.installedApps.size} apps", false, Modifier.weight(1f)) {
                activeSheet = TaskSheet.APPS
            }
        }
        ToolGridRow {
            ToolTile(
                Icons.Outlined.NoteAlt,
                "Notes & Checklists",
                if (state.quickTasks.isEmpty()) "Empty" else "${state.quickTasks.size} items",
                false,
                Modifier.weight(1f)
            ) { onNavigateRoute(AkRoute.NOTES_CHECKLISTS) }
            ToolTile(Icons.Outlined.Tune, "Device Controls", "Volume & lock", false, Modifier.weight(1f)) {
                activeSheet = TaskSheet.CONTROLS
            }
        }
        ToolGridRow {
            ToolTile(Icons.Outlined.Public, "Web & Search", "Browser launch", false, Modifier.weight(1f)) {
                activeSheet = TaskSheet.WEB
            }
            ToolTile(Icons.Outlined.ChatBubbleOutline, "Messaging", "WhatsApp & SMS", false, Modifier.weight(1f)) {
                activeSheet = TaskSheet.MESSAGING
            }
        }
        ToolTile(
            Icons.Outlined.Schedule,
            "Routines & Reminders",
            if (state.routines.isEmpty()) "No routines yet" else "${state.routines.size} saved",
            false,
            Modifier.fillMaxWidth()
        ) { onNavigateRoute(AkRoute.ROUTINES) }
    }

    // Chamfered ModalBottomSheets for Tools
    activeSheet?.let { sheet ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeSheet = null },
            sheetState = sheetState,
            shape = AkShapes.Sheet,
            containerColor = palette.ambientBg,
            contentColor = palette.textPrimary,
            dragHandle = {
                Box(modifier = Modifier.padding(top = 12.dp, bottom = 8.dp).width(42.dp).height(3.dp).background(palette.border))
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (sheet) {
                    TaskSheet.ALARM_TIMER -> AlarmTimerSheet(state, onPresetTimer, onToggleTimer, onResetTimer, onSetAlarm, onSetSystemTimer)
                    TaskSheet.DIALER -> DialerSheet(state, onSearchContacts, onCallTarget)
                    TaskSheet.APPS -> AppLauncherSheet(state, onLaunchApp) { activeSheet = null }
                    TaskSheet.CONTROLS -> DeviceControlsSheet(state, onMediaVolumeChange, onRingVolumeChange, onLockScreenNow, onOpenSettingsPanel)
                    TaskSheet.WEB -> WebSearchSheet(onWebSearch) { activeSheet = null }
                    TaskSheet.MESSAGING -> MessagingSheet(onWhatsAppDraft, onSmsDraft) { activeSheet = null }
                }
            }
        }
    }
}

@Composable
private fun TelemetryStat(icon: ImageVector, label: String, value: String, highlighted: Boolean = false) {
    val palette = akPalette()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, contentDescription = null, tint = if (highlighted) palette.accent else palette.textSecondary, modifier = Modifier.size(17.dp))
        Column {
            Text(label, fontFamily = OxaniumFont, fontSize = 12.sp, color = palette.textSecondary)
            Text(value, fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = if (highlighted) palette.accent else palette.textPrimary)
        }
    }
}

@Composable
private fun ToolGridRow(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable
private fun ToolTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = akPalette()
    Column(
        modifier = modifier
            .height(92.dp)
            .akGlassPanel(
                shape = AkShapes.Tile,
                borderColor = if (active) palette.accent else palette.border,
                elevated = active
            )
            .clickable { onClick() }
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Icon(icon, contentDescription = null, tint = if (active) palette.accent else palette.textPrimary, modifier = Modifier.size(22.dp))
        Column {
            Text(title, fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = if (active) palette.accent else palette.textPrimary, maxLines = 1)
            Text(subtitle, fontFamily = Exo2Font, fontSize = 12.sp, color = palette.textSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun AlarmTimerSheet(
    state: AkUiState,
    onPresetTimer: (Int) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSetAlarm: (Int, Int) -> Unit,
    onSetSystemTimer: (Int) -> Unit
) {
    val palette = akPalette()
    var customMin by remember { mutableStateOf("") }
    var alarmHour by remember { mutableStateOf("07") }
    var alarmMin by remember { mutableStateOf("00") }

    Text("Alarm & Timer", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = palette.textPrimary)
    Text(state.timerState.formatted, fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 36.sp, color = palette.accent)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(300 to "5m", 900 to "15m", 1500 to "25m", 3000 to "50m").forEach { (sec, label) ->
            PillButton(label, false) { onPresetTimer(sec) }
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        AkField(customMin, { customMin = it.filter(Char::isDigit).take(3) }, "Custom min", Modifier.weight(1f))
        AkActionBtn("Set", Modifier.width(74.dp), secondary = true) {
            customMin.toIntOrNull()?.takeIf { it > 0 }?.let {
                onPresetTimer(it * 60)
                onSetSystemTimer(it * 60)
            }
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AkActionBtn(if (state.timerState.isRunning) "Pause" else "Start", Modifier.weight(1f)) { onToggleTimer() }
        AkActionBtn("Reset", Modifier.width(96.dp), secondary = true) { onResetTimer() }
    }
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.border))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        AkField(alarmHour, { alarmHour = it.filter(Char::isDigit).take(2) }, "HH", Modifier.width(68.dp))
        Text(":", color = palette.textSecondary)
        AkField(alarmMin, { alarmMin = it.filter(Char::isDigit).take(2) }, "MM", Modifier.width(68.dp))
        AkActionBtn("Set Alarm", Modifier.weight(1f), secondary = true) {
            onSetAlarm(alarmHour.toIntOrNull() ?: 7, alarmMin.toIntOrNull() ?: 0)
        }
    }
}

@Composable
private fun DialerSheet(
    state: AkUiState,
    onSearchContacts: (String) -> Unit,
    onCallTarget: (String, Boolean) -> Unit
) {
    val palette = akPalette()
    var query by remember { mutableStateOf("") }

    Text("Dialer & Calls", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = palette.textPrimary)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        AkField(query, { query = it; onSearchContacts(it) }, "Name or phone number", Modifier.weight(1f))
        AkActionBtn("Call", Modifier.width(80.dp)) { onCallTarget(query, true) }
    }
    if (state.contacts.isNotEmpty()) {
        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(state.contacts) { contact ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AkShapes.Control)
                        .background(palette.surface)
                        .border(1.dp, palette.border, AkShapes.Control)
                        .clickable { onCallTarget(contact.number, true) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(contact.name, fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textPrimary)
                        Text(contact.number, fontFamily = OxaniumFont, fontSize = 12.sp, color = palette.textSecondary)
                    }
                    Icon(Icons.Outlined.Call, contentDescription = "Call", tint = palette.accent, modifier = Modifier.size(18.dp))
                }
            }
        }
    } else {
        Text("Enter a number or grant Contacts access in Permissions to search saved contacts.", fontFamily = Exo2Font, fontSize = 14.sp, color = palette.textSecondary)
    }
}

@Composable
private fun AppLauncherSheet(state: AkUiState, onLaunchApp: (String) -> Unit, onDone: () -> Unit) {
    val palette = akPalette()
    var query by remember { mutableStateOf("") }
    val filtered = remember(state.installedApps, query) {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) state.installedApps else state.installedApps.filter { it.label.lowercase(Locale.ROOT).contains(q) }
    }

    Text("App Launcher", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = palette.textPrimary)
    AkField(query, { query = it }, "Search installed apps", Modifier.fillMaxWidth())
    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(filtered, key = { it.packageName }) { app ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AkShapes.Control)
                    .background(palette.surface)
                    .border(1.dp, palette.border, AkShapes.Control)
                    .clickable { onLaunchApp(app.packageName); onDone() }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(app.label, fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textPrimary)
                Text("Open", fontFamily = OxaniumFont, fontSize = 12.sp, color = palette.accent)
            }
        }
    }
}

@Composable
private fun DeviceControlsSheet(
    state: AkUiState,
    onMediaVolumeChange: (Int) -> Unit,
    onRingVolumeChange: (Int) -> Unit,
    onLockScreenNow: () -> Unit,
    onOpenSettingsPanel: (String) -> Unit
) {
    val palette = akPalette()
    Text("Device Controls", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = palette.textPrimary)

    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Media Volume", fontFamily = OxaniumFont, fontSize = 12.sp, color = palette.textSecondary)
            Text("${state.telemetry.mediaVolumePercent}%", fontFamily = OxaniumFont, fontSize = 12.sp, color = palette.accent)
        }
        Slider(
            value = state.telemetry.mediaVolumePercent.toFloat(),
            onValueChange = { onMediaVolumeChange(it.toInt()) },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent, inactiveTrackColor = palette.border)
        )
    }

    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Ring Volume", fontFamily = OxaniumFont, fontSize = 12.sp, color = palette.textSecondary)
            Text("${state.telemetry.ringVolumePercent}%", fontFamily = OxaniumFont, fontSize = 12.sp, color = palette.accent)
        }
        Slider(
            value = state.telemetry.ringVolumePercent.toFloat(),
            onValueChange = { onRingVolumeChange(it.toInt()) },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent, inactiveTrackColor = palette.border)
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AkShapes.Button)
            .background(palette.accent.copy(alpha = 0.16f))
            .border(1.dp, palette.accent, AkShapes.Button)
            .clickable { onLockScreenNow() }
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.Lock, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("LOCK SCREEN NOW", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, letterSpacing = 1.4.sp, color = palette.textPrimary)
    }

    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("wifi" to "Wi-Fi", "bluetooth" to "Bluetooth", "display" to "Display", "sound" to "Sound", "power" to "Battery").forEach { (id, label) ->
            PillButton(label, false) { onOpenSettingsPanel(id) }
        }
    }
}

@Composable
private fun WebSearchSheet(onWebSearch: (String) -> Unit, onDone: () -> Unit) {
    val palette = akPalette()
    var query by remember { mutableStateOf("") }
    Text("Web & Search", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = palette.textPrimary)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        AkField(query, { query = it }, "Search query or URL", Modifier.weight(1f))
        AkActionBtn("Open", Modifier.width(80.dp)) { onWebSearch(query); onDone() }
    }
}

@Composable
private fun MessagingSheet(onWhatsApp: (String, String) -> Unit, onSms: (String, String) -> Unit, onDone: () -> Unit) {
    val palette = akPalette()
    var phone by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    Text("Messaging", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = palette.textPrimary)
    AkField(phone, { phone = it }, "Phone number (optional)", Modifier.fillMaxWidth())
    AkField(body, { body = it }, "Message draft", Modifier.fillMaxWidth())
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AkActionBtn("WhatsApp", Modifier.weight(1f)) { onWhatsApp(phone, body); onDone() }
        AkActionBtn("SMS", Modifier.weight(1f), secondary = true) { onSms(phone, body); onDone() }
    }
}

@Composable
private fun NotesAndChecklistsView(
    state: AkUiState,
    onBack: () -> Unit,
    onAddTask: (String) -> Unit,
    onUpdateTask: (String, String) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    val palette = akPalette()
    var input by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<String?>(null) }
    val focusRequester = remember { FocusRequester() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Notes & Checklists", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = palette.textPrimary)
            AkActionBtn("Tools", Modifier.width(78.dp), secondary = true, onClick = onBack)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            AkField(input, { input = it }, if (editingId != null) "Edit note" else "Add a note or task", Modifier.weight(1f).focusRequester(focusRequester))
            AkActionBtn(if (editingId != null) "Save" else "Add", Modifier.width(78.dp)) {
                if (input.isNotBlank()) {
                    val eid = editingId
                    if (eid != null) onUpdateTask(eid, input) else onAddTask(input)
                    input = ""; editingId = null
                }
            }
        }
        if (state.quickTasks.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().akGlassPanel(shape = AkShapes.Panel).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("No notes or tasks yet", fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textSecondary)
                AkActionBtn("+ New Note", Modifier.width(150.dp)) {
                    if (input.isNotBlank()) {
                        onAddTask(input)
                        input = ""
                    } else {
                        runCatching { focusRequester.requestFocus() }
                    }
                }
            }
        } else {
            state.quickTasks.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth().akGlassPanel(shape = AkShapes.Control).padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = item.isDone, onCheckedChange = { onToggleTask(item.id) }, colors = CheckboxDefaults.colors(checkedColor = palette.accent, uncheckedColor = palette.textSecondary))
                    Text(
                        item.text,
                        fontFamily = Exo2Font,
                        fontSize = 15.sp,
                        color = if (item.isDone) palette.textSecondary else palette.textPrimary,
                        textDecoration = if (item.isDone) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { editingId = item.id; input = item.text }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit", tint = palette.textSecondary, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = { onDeleteTask(item.id) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Delete", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutinesView(
    state: AkUiState,
    onBack: () -> Unit,
    onAddRoutine: (String, String, String) -> Unit,
    onToggleRoutine: (String) -> Unit,
    onDeleteRoutine: (String) -> Unit
) {
    val palette = akPalette()
    var showForm by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    var action by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Routines & Reminders", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = palette.textPrimary)
            AkActionBtn("Tools", Modifier.width(78.dp), secondary = true, onClick = onBack)
        }

        if (showForm) {
            Column(Modifier.fillMaxWidth().akGlassPanel(shape = AkShapes.Panel).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AkField(title, { title = it }, "Routine name", Modifier.fillMaxWidth())
                AkField(time, { time = it }, "Time (e.g., 07:30)", Modifier.fillMaxWidth())
                AkField(action, { action = it }, "Reminder or action preset", Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AkActionBtn("Cancel", Modifier.weight(1f), secondary = true) { showForm = false }
                    AkActionBtn("Save", Modifier.weight(1f)) {
                        if (title.isNotBlank()) {
                            onAddRoutine(title, time, action)
                            title = ""; time = ""; action = ""; showForm = false
                        }
                    }
                }
            }
        }

        if (state.routines.isEmpty() && !showForm) {
            Column(
                modifier = Modifier.fillMaxWidth().akGlassPanel(shape = AkShapes.Panel).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("No routines yet", fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textSecondary)
                AkActionBtn("+ Create Routine", Modifier.width(180.dp)) { showForm = true }
            }
        } else {
            if (!showForm) {
                AkActionBtn("+ Create Routine", Modifier.fillMaxWidth()) { showForm = true }
            }
            state.routines.forEach { rtn ->
                Row(
                    modifier = Modifier.fillMaxWidth().akGlassPanel(shape = AkShapes.Tile).padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(rtn.title, fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = palette.textPrimary)
                        Text("${rtn.timeLabel} · ${rtn.actionHint}", fontFamily = Exo2Font, fontSize = 13.sp, color = palette.textSecondary)
                    }
                    Switch(checked = rtn.isEnabled, onCheckedChange = { onToggleRoutine(rtn.id) }, colors = SwitchDefaults.colors(checkedThumbColor = palette.voidBg, checkedTrackColor = palette.accent))
                    IconButton(onClick = { onDeleteRoutine(rtn.id) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Delete", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun AkActionBtn(label: String, modifier: Modifier = Modifier, secondary: Boolean = false, onClick: () -> Unit) {
    val palette = akPalette()
    Box(
        modifier = modifier
            .clip(AkShapes.Control)
            .background(if (secondary) palette.surface else palette.accent.copy(alpha = 0.16f))
            .border(1.dp, if (secondary) palette.border else palette.accent, AkShapes.Control)
            .clickable { onClick() }
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = OxaniumFont,
            fontWeight = FontWeight.SemiBold,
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
        placeholder = { Text(placeholder, fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textSecondary) },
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
