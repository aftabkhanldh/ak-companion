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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.core.model.AvatarType
import com.aftabkhan.akcompanion.core.model.EnvironmentTheme
import com.aftabkhan.akcompanion.core.model.VoiceConfig
import com.aftabkhan.akcompanion.core.model.VoiceState
import com.aftabkhan.akcompanion.core.model.VoiceTone
import com.aftabkhan.akcompanion.ui.components.MorphAvatarCanvas
import com.aftabkhan.akcompanion.ui.state.AkUiState
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.Exo2Font
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akGlassPanel
import com.aftabkhan.akcompanion.ui.theme.akPalette
import com.aftabkhan.akcompanion.ui.theme.paletteFor
import kotlin.math.roundToInt

/**
 * Interim cleaned Studio screen (kept compiling inside the new docked Scaffold pending Step 2 redesign).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
    state: AkUiState,
    onSelectAvatar: (AvatarType) -> Unit,
    onSelectTheme: (EnvironmentTheme) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onToggleLowPower: () -> Unit,
    onVoiceConfigChange: (VoiceConfig) -> Unit,
    onTestVoice: () -> Unit,
    onSaveGeminiConfig: (String, String) -> Unit,
    onClearGeminiKey: () -> Unit
) {
    val palette = akPalette()
    val vc = state.settings.voiceConfig
    var apiKeyInput by remember { mutableStateOf("") }
    var modelInput by remember(state.settings.geminiModel) { mutableStateOf(state.settings.geminiModel) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Studio", fontFamily = OxaniumFont, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
            Text("Customize appearance, voice, and AI settings.", fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textSecondary)
        }

        SectionLabel("Morph Avatars")
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            maxItemsInEachRow = 2
        ) {
            AvatarType.entries.forEach { avatar ->
                val selected = state.settings.avatar == avatar
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .akGlassPanel(
                            shape = AkShapes.Tile,
                            borderColor = if (selected) palette.accent else palette.border
                        )
                        .clickable { onSelectAvatar(avatar) }
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    MorphAvatarCanvas(
                        avatarType = avatar,
                        voiceState = if (selected) state.voiceState else VoiceState.IDLE,
                        audioLevel = if (selected) state.audioLevel else 0f,
                        lowPowerMode = state.settings.lowPowerMode,
                        modifier = Modifier.size(82.dp)
                    )
                    Text(
                        text = avatar.displayName,
                        fontFamily = OxaniumFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (selected) palette.accent else palette.textPrimary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        SectionLabel("Environment Themes")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EnvironmentTheme.entries.forEach { env ->
                val p = paletteFor(env)
                val selected = state.settings.theme == env
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .akGlassPanel(
                            shape = AkShapes.Control,
                            borderColor = if (selected) palette.accent else palette.border
                        )
                        .clickable { onSelectTheme(env) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(AkShapes.Control)
                            .background(Brush.linearGradient(listOf(p.surface, p.accent)))
                            .border(0.8.dp, p.border, AkShapes.Control)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(env.displayName, fontFamily = OxaniumFont, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                        Text(env.desc, fontFamily = Exo2Font, fontSize = 13.sp, color = palette.textSecondary)
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .akGlassPanel(shape = AkShapes.Panel)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionLabel("Voice & Motion")
            LabeledSlider("Speed", "${"%.2f".format(vc.speed)}x", vc.speed, 0.7f..1.5f) {
                onVoiceConfigChange(vc.copy(speed = it))
            }
            LabeledSlider("Pitch", "%.2f".format(vc.pitch), vc.pitch, 0.7f..1.3f) {
                onVoiceConfigChange(vc.copy(pitch = it))
            }
            LabeledSlider("Background Motion", "${(state.settings.bgIntensity * 100).roundToInt()}%", state.settings.bgIntensity, 0f..1f) {
                onIntensityChange(it)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Low Power Mode", fontFamily = Exo2Font, fontSize = 15.sp, color = palette.textPrimary)
                Switch(
                    checked = state.settings.lowPowerMode,
                    onCheckedChange = { onToggleLowPower() },
                    colors = SwitchDefaults.colors(checkedThumbColor = palette.voidBg, checkedTrackColor = palette.accent)
                )
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VoiceTone.entries.forEach { tone ->
                    PillButton(tone.label, vc.tone == tone) { onVoiceConfigChange(vc.copy(tone = tone)) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("en-IN", "hi-IN").forEach { loc ->
                    PillButton(loc, vc.localeTag == loc) { onVoiceConfigChange(vc.copy(localeTag = loc)) }
                }
            }
            AkActionBtn("Test Voice", Modifier.fillMaxWidth()) { onTestVoice() }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .akGlassPanel(shape = AkShapes.Panel)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionLabel("Advanced")
            Text(
                "Add your Gemini API key to enable cloud responses. Stored privately on this device.",
                fontFamily = Exo2Font,
                fontSize = 15.sp,
                color = palette.textSecondary
            )
            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                placeholder = {
                    Text(
                        if (state.hasGeminiKey) "Key saved" else "API key",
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
                value = modelInput,
                onValueChange = { modelInput = it },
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
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AkActionBtn("Save", Modifier.weight(1f)) {
                    onSaveGeminiConfig(apiKeyInput, modelInput)
                    apiKeyInput = ""
                }
                AkActionBtn("Clear", Modifier.width(96.dp), secondary = true) { onClearGeminiKey() }
            }
        }
    }
}

@Composable
internal fun SectionLabel(text: String) {
    val palette = akPalette()
    Text(
        text = text.uppercase(),
        fontFamily = OxaniumFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 1.4.sp,
        color = palette.textSecondary
    )
}

@Composable
internal fun PillButton(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = akPalette()
    Box(
        modifier = Modifier
            .clip(AkShapes.Control)
            .background(if (selected) palette.accent.copy(alpha = 0.16f) else palette.surface)
            .border(0.85.dp, if (selected) palette.accent else palette.border, AkShapes.Control)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            fontFamily = OxaniumFont,
            fontSize = 12.sp,
            color = if (selected) palette.accent else palette.textSecondary
        )
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val palette = akPalette()
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontFamily = OxaniumFont, fontSize = 12.sp, color = palette.textSecondary)
            Text(valueText, fontFamily = OxaniumFont, fontSize = 12.sp, color = palette.accent)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.border
            )
        )
    }
}
