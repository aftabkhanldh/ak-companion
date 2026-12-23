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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.ui.state.AkUiState
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.Exo2Font
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akGlassPanel
import com.aftabkhan.akcompanion.ui.theme.akPalette

@Composable
fun AiEngineScreen(
    state: AkUiState,
    onOpenDrawer: () -> Unit,
    onSaveConfig: (String, String) -> Unit,
    onTestConnection: (String, String) -> Unit,
    onClearKey: () -> Unit,
    onToggleSmartFallback: () -> Unit
) {
    val palette = akPalette()
    var apiKey by remember { mutableStateOf("") }
    var revealKey by remember { mutableStateOf(false) }

    val savedModel = state.settings.geminiModel
    val initialPreset = when (savedModel) {
        "gemini-2.5-flash" -> "gemini-2.5-flash"
        "gemini-2.5-flash-lite" -> "gemini-2.5-flash-lite"
        else -> "Custom"
    }
    var modelChoice by remember(savedModel) { mutableStateOf(initialPreset) }
    var customModel by remember(savedModel) {
        mutableStateOf(if (initialPreset == "Custom") savedModel else "")
    }
    val effectiveModel = if (modelChoice == "Custom") customModel.trim().ifBlank { "gemini-2.5-flash" } else modelChoice

    val statusColor = when (state.aiConnectionStatus) {
        "CONNECTED" -> palette.granted
        "ERROR" -> palette.danger
        else -> palette.warning
    }
    val statusText = when (state.aiConnectionStatus) {
        "CONNECTED" -> "Connected"
        "ERROR" -> "Connection Error"
        else -> if (state.hasGeminiKey) "Key Saved" else "Key Required"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onOpenDrawer, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Outlined.Menu, contentDescription = "Open menu", tint = palette.textPrimary)
            }
            Spacer(Modifier.width(6.dp))
            Text("AI ENGINE & API SETUP", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, letterSpacing = 1.8.sp, color = palette.textPrimary)
        }

        // Live Status Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .akGlassPanel(shape = AkShapes.Tile, borderColor = statusColor.copy(alpha = 0.52f))
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(statusColor))
                Column {
                    Text(statusText, fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = palette.textPrimary)
                    if (state.aiConnectionDetail.isNotBlank()) {
                        Text(state.aiConnectionDetail, fontFamily = Exo2Font, fontSize = 12.5.sp, color = palette.textSecondary)
                    }
                }
            }
            Box(
                modifier = Modifier
                    .clip(AkShapes.Control)
                    .background(palette.chipFill)
                    .border(1.dp, palette.border, AkShapes.Control)
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Text(effectiveModel, fontFamily = OxaniumFont, fontSize = 11.sp, color = palette.accent, maxLines = 1)
            }
        }

        // API Configuration Panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .akGlassPanel(shape = AkShapes.Panel)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionLabel("Gemini API Key")
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                placeholder = {
                    Text(
                        if (state.hasGeminiKey) "Key saved — enter a new key to replace" else "Paste your Gemini API key",
                        fontFamily = Exo2Font,
                        fontSize = 15.sp,
                        color = palette.textSecondary
                    )
                },
                visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { revealKey = !revealKey }) {
                        Icon(
                            if (revealKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (revealKey) "Hide key" else "Show key",
                            tint = palette.textSecondary
                        )
                    }
                },
                singleLine = true,
                shape = AkShapes.Control,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    cursorColor = palette.accent
                )
            )
            Text(
                "Stored privately on this device. Used only for live AI responses.",
                fontFamily = Exo2Font,
                fontSize = 13.sp,
                color = palette.textSecondary
            )

            Spacer(Modifier.height(2.dp))
            SectionLabel("Primary Model")
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton("gemini-2.5-flash (Recommended)", modelChoice == "gemini-2.5-flash") { modelChoice = "gemini-2.5-flash" }
                PillButton("gemini-2.5-flash-lite (Fast)", modelChoice == "gemini-2.5-flash-lite") { modelChoice = "gemini-2.5-flash-lite" }
                PillButton("Custom", modelChoice == "Custom") { modelChoice = "Custom" }
            }
            if (modelChoice == "Custom") {
                AkField(customModel, { customModel = it }, "Enter model name", Modifier.fillMaxWidth())
            }

            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.border))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text("Smart Rate-Limit Fallback", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = palette.textPrimary)
                    Text(
                        "Automatically switches to gemini-2.5-flash-lite if HTTP 429 occurs during long conversations.",
                        fontFamily = Exo2Font,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = palette.textSecondary
                    )
                }
                Switch(
                    checked = state.settings.smartFallback429,
                    onCheckedChange = { onToggleSmartFallback() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.voidBg,
                        checkedTrackColor = palette.accent,
                        uncheckedThumbColor = palette.textSecondary,
                        uncheckedTrackColor = palette.chipFill
                    )
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(AkShapes.Control)
                        .background(palette.accent)
                        .clickable {
                            onSaveConfig(apiKey, effectiveModel)
                            apiKey = ""
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Save", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = palette.voidBg)
                }
                AkActionBtn(
                    if (state.isTestingAi) "Testing..." else "Test Connection",
                    Modifier.weight(1.3f),
                    secondary = true
                ) {
                    if (!state.isTestingAi) onTestConnection(apiKey, effectiveModel)
                }
            }

            AkActionBtn("Clear Key", Modifier.fillMaxWidth(), secondary = true) {
                onClearKey()
                apiKey = ""
            }
        }
    }
}
