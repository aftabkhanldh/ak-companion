package com.aftabkhan.akcompanion.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.aftabkhan.akcompanion.core.model.AkRoute
import com.aftabkhan.akcompanion.ui.state.AkUiState
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.Exo2Font
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akGlassPanel
import com.aftabkhan.akcompanion.ui.theme.akPalette

/**
 * Clean, zero-placeholder views for secondary drawer routes ready to expand in Parts 2 and 3.
 */
@Composable
fun ModuleRouteScreen(
    route: AkRoute,
    state: AkUiState,
    onBackHome: () -> Unit,
    onSaveGeminiConfig: (String, String) -> Unit,
    onClearGeminiKey: () -> Unit,
    onClearHistory: () -> Unit,
    onToggleAutoTalk: () -> Unit,
    onToggleLowPower: () -> Unit,
    onReplayIntro: () -> Unit
) {
    val palette = akPalette()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = route.category,
                    fontFamily = OxaniumFont,
                    fontSize = 12.sp,
                    letterSpacing = 1.4.sp,
                    color = palette.accent
                )
                Text(
                    text = route.label,
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                    color = palette.textPrimary
                )
            }
            AkActionBtn("Home", Modifier.width(78.dp), secondary = true, onClick = onBackHome)
        }

        when (route) {
            AkRoute.AI_ENGINE_SETUP -> {
                var apiKey by remember { mutableStateOf("") }
                var model by remember(state.settings.geminiModel) { mutableStateOf(state.settings.geminiModel) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .akGlassPanel(shape = AkShapes.Panel)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (state.hasGeminiKey) "Gemini API key is saved on this device."
                        else "No API key configured. Add your Gemini key below to enable full cloud conversations.",
                        fontFamily = Exo2Font,
                        fontSize = 15.sp,
                        color = if (state.hasGeminiKey) palette.textPrimary else palette.warning
                    )
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        placeholder = {
                            Text(
                                if (state.hasGeminiKey) "Key saved — enter a new key to replace" else "Paste API key",
                                fontFamily = Exo2Font,
                                fontSize = 15.sp,
                                color = palette.textSecondary
                            )
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = AkShapes.Control,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        )
                    )
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        label = { Text("Model", fontFamily = OxaniumFont, fontSize = 12.sp) },
                        singleLine = true,
                        shape = AkShapes.Control,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        )
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AkActionBtn("Save Key", Modifier.weight(1f)) {
                            onSaveGeminiConfig(apiKey, model)
                            apiKey = ""
                        }
                        AkActionBtn("Clear", Modifier.width(92.dp), secondary = true, onClick = onClearGeminiKey)
                    }
                }
            }

            AkRoute.CONVERSATION_HISTORY -> {
                if (state.chatMessages.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .akGlassPanel(shape = AkShapes.Panel)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "No conversations yet.",
                            fontFamily = Exo2Font,
                            fontSize = 15.sp,
                            color = palette.textSecondary
                        )
                    }
                } else {
                    AkActionBtn("Clear History", Modifier.fillMaxWidth(), secondary = true, onClick = onClearHistory)
                    state.chatMessages.reversed().forEach { msg ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .akGlassPanel(shape = AkShapes.Tile)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (msg.fromUser) "You · ${msg.timestamp}" else "RUAK · ${msg.timestamp}",
                                fontFamily = OxaniumFont,
                                fontSize = 12.sp,
                                color = if (msg.fromUser) palette.accentSecondary else palette.accent
                            )
                            Text(msg.text, fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textPrimary)
                        }
                    }
                }
            }

            AkRoute.PERMISSIONS -> {
                val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                val contactsGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
                val cameraGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .akGlassPanel(shape = AkShapes.Panel)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PermRow("Microphone", micGranted)
                    PermRow("Contacts", contactsGranted)
                    PermRow("Camera Flash", cameraGranted)
                    AkActionBtn("Open App Settings", Modifier.fillMaxWidth()) {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    }
                }
            }

            AkRoute.PREFERENCES, AkRoute.BACKGROUND_OVERLAY -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .akGlassPanel(shape = AkShapes.Panel)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Hands-Free Voice Call", fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textPrimary)
                        Switch(
                            checked = state.settings.autoTalk,
                            onCheckedChange = { onToggleAutoTalk() },
                            colors = SwitchDefaults.colors(checkedThumbColor = palette.voidBg, checkedTrackColor = palette.accent)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Reduced Motion", fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textPrimary)
                        Switch(
                            checked = state.settings.lowPowerMode,
                            onCheckedChange = { onToggleLowPower() },
                            colors = SwitchDefaults.colors(checkedThumbColor = palette.voidBg, checkedTrackColor = palette.accent)
                        )
                    }
                    AkActionBtn("Replay Intro Sequence", Modifier.fillMaxWidth(), secondary = true, onClick = onReplayIntro)
                }
            }

            AkRoute.ROUTINES -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .akGlassPanel(shape = AkShapes.Panel)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "No routines created yet.",
                        fontFamily = Exo2Font,
                        fontSize = 15.sp,
                        color = palette.textSecondary
                    )
                    Text(
                        "Use Tasks to set quick alarms, timers, and reminders.",
                        fontFamily = Exo2Font,
                        fontSize = 15.sp,
                        color = palette.textSecondary
                    )
                }
            }

            else -> Unit
        }
    }
}

@Composable
private fun PermRow(label: String, granted: Boolean) {
    val palette = akPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AkShapes.Control)
            .background(palette.chipFill)
            .border(1.dp, palette.border, AkShapes.Control)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textPrimary)
        Text(
            text = if (granted) "ALLOWED" else "NOT SET",
            fontFamily = OxaniumFont,
            fontSize = 12.sp,
            color = if (granted) palette.accent else palette.warning
        )
    }
}
