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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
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
import com.aftabkhan.akcompanion.ui.theme.akGlassPanel
import com.aftabkhan.akcompanion.ui.theme.akPalette
import com.aftabkhan.akcompanion.ui.theme.paletteFor
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
    state: AkUiState,
    onSelectAvatar: (AvatarType) -> Unit,
    onSelectTheme: (EnvironmentTheme) -> Unit,
    onIntensityChange: (Float) -> Unit,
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
            .padding(horizontal = 16.dp)
            .padding(top = 14.dp, bottom = 94.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column {
            Text("STUDIO LAB", fontFamily = FontFamily.Monospace, fontSize = 10.sp, letterSpacing = 2.sp, color = palette.textMuted)
            Text("Morph, Environment & Voice", fontSize = 22.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
            Text("7 procedural avatars, 8 cinema environments, aur voice calibration.", fontSize = 12.sp, color = palette.textMuted)
        }

        // 01 / 7 Morph Avatars Live Preview Strip & Grid
        SectionLabel("01 / MORPH AVATARS")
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
                            cornerRadius = 16.dp,
                            borderColor = if (selected) palette.accent.copy(alpha = 0.55f) else palette.hairline
                        )
                        .clickable { onSelectAvatar(avatar) }
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    MorphAvatarCanvas(
                        avatarType = avatar,
                        voiceState = if (selected) state.voiceState else VoiceState.IDLE,
                        audioLevel = if (selected) state.audioLevel else 0f,
                        withVisualizerRing = false,
                        modifier = Modifier.size(84.dp)
                    )
                    Text(
                        text = avatar.displayName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = avatar.tag,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        letterSpacing = 1.2.sp,
                        color = if (selected) palette.accent else palette.textMuted
                    )
                }
            }
        }

        // 02 / Environment Spectrum Themes
        SectionLabel("02 / ENVIRONMENT SPECTRUM")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EnvironmentTheme.entries.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { env ->
                        val p = paletteFor(env)
                        val selected = state.settings.theme == env
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .akGlassPanel(
                                    cornerRadius = 14.dp,
                                    borderColor = if (selected) palette.accent.copy(alpha = 0.55f) else palette.hairline
                                )
                                .clickable { onSelectTheme(env) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Brush.linearGradient(listOf(p.baseBg, p.accent)))
                                    .border(1.dp, palette.hairline, RoundedCornerShape(8.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(env.displayName, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary, maxLines = 1)
                                Text(env.desc, fontSize = 9.sp, color = palette.textMuted, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // 03 / Voice & Background Intensity Lab
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .akGlassPanel(cornerRadius = 18.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionLabel("03 / VOICE & ATMOSPHERE LAB")

            LabeledSlider("SPEECH SPEED", "${"%.2f".format(vc.speed)}x", vc.speed, 0.7f..1.5f) {
                onVoiceConfigChange(vc.copy(speed = it))
            }
            LabeledSlider("PITCH", "%.2f".format(vc.pitch), vc.pitch, 0.7f..1.3f) {
                onVoiceConfigChange(vc.copy(pitch = it))
            }
            LabeledSlider("BACKGROUND INTENSITY", "${(state.settings.bgIntensity * 100).roundToInt()}%", state.settings.bgIntensity, 0f..1f) {
                onIntensityChange(it)
            }

            Text("TONE", fontFamily = FontFamily.Monospace, fontSize = 9.sp, letterSpacing = 1.4.sp, color = palette.textMuted)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VoiceTone.entries.forEach { tone ->
                    PillButton(tone.label, vc.tone == tone) {
                        onVoiceConfigChange(vc.copy(tone = tone))
                    }
                }
            }

            Text("LOCALE", fontFamily = FontFamily.Monospace, fontSize = 9.sp, letterSpacing = 1.4.sp, color = palette.textMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("en-IN", "hi-IN").forEach { loc ->
                    PillButton(loc, vc.localeTag == loc) {
                        onVoiceConfigChange(vc.copy(localeTag = loc))
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.accent.copy(alpha = 0.14f))
                    .border(1.dp, palette.accent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .clickable { onTestVoice() }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("TEST VOICE OUTPUT", fontFamily = FontFamily.Monospace, fontSize = 11.sp, letterSpacing = 1.4.sp, color = palette.textPrimary)
            }
        }

        // 04 / Gemini Engine Key (EncryptedSharedPreferences)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .akGlassPanel(cornerRadius = 18.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SectionLabel("04 / GEMINI ENGINE KEY")
                Text(
                    text = if (state.hasGeminiKey) "ENCRYPTED" else "LOCAL CORE",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = if (state.hasGeminiKey) palette.ok else palette.textMuted
                )
            }
            Text(
                "API key EncryptedSharedPreferences ke zariye device Keystore mein safe rehti hai. Blank chhodne pe built-in Hinglish Local Core chalega.",
                fontSize = 12.sp,
                color = palette.textSecondary
            )
            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                placeholder = { Text(if (state.hasGeminiKey) "•••••••••••• (saved)" else "AIza...", color = palette.textMuted, fontSize = 12.sp) },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent.copy(alpha = 0.6f),
                    unfocusedBorderColor = palette.hairline,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                )
            )
            OutlinedTextField(
                value = modelInput,
                onValueChange = { modelInput = it },
                label = { Text("Model", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent.copy(alpha = 0.6f),
                    unfocusedBorderColor = palette.hairline,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                )
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.accent.copy(alpha = 0.16f))
                        .border(1.dp, palette.accent.copy(alpha = 0.42f), RoundedCornerShape(10.dp))
                        .clickable {
                            onSaveGeminiConfig(apiKeyInput, modelInput)
                            apiKeyInput = ""
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("SAVE", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = palette.textPrimary)
                }
                Box(
                    modifier = Modifier
                        .width(92.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.danger.copy(alpha = 0.12f))
                        .border(1.dp, palette.danger.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .clickable { onClearGeminiKey() }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("CLEAR", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = palette.danger)
                }
            }
        }
    }
}

@Composable
internal fun SectionLabel(text: String) {
    val palette = akPalette()
    Text(
        text = text,
        fontFamily = FontFamily.Monospace,
        fontSize = 10.sp,
        letterSpacing = 1.8.sp,
        color = palette.textSecondary
    )
}

@Composable
internal fun PillButton(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = akPalette()
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) palette.accent.copy(alpha = 0.16f) else palette.voidBg.copy(alpha = 0.55f))
            .border(1.dp, if (selected) palette.accent.copy(alpha = 0.44f) else palette.hairline, RoundedCornerShape(999.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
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
            Text(label, fontFamily = FontFamily.Monospace, fontSize = 9.sp, letterSpacing = 1.2.sp, color = palette.textSecondary)
            Text(valueText, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = palette.accent)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.hairline
            )
        )
    }
}
