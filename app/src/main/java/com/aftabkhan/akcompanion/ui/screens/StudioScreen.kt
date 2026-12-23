package com.aftabkhan.akcompanion.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.core.model.AvatarType
import com.aftabkhan.akcompanion.core.model.EnvironmentTheme
import com.aftabkhan.akcompanion.core.model.PauseSensitivity
import com.aftabkhan.akcompanion.core.model.StudioTab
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
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun StudioScreen(
    state: AkUiState,
    onOpenDrawer: () -> Unit,
    onSelectTab: (StudioTab) -> Unit,
    onSelectAvatar: (AvatarType) -> Unit,
    onSelectTheme: (EnvironmentTheme) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onVoiceConfigChange: (VoiceConfig) -> Unit,
    onTestVoice: () -> Unit
) {
    val palette = akPalette()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row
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
            Text(
                text = "STUDIO",
                fontFamily = OxaniumFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 19.sp,
                letterSpacing = 2.8.sp,
                color = palette.textPrimary
            )
        }

        // Top Chamfered Segmented Switcher: AVATARS | THEMES | VOICE
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .akGlassPanel(shape = AkShapes.Bar)
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioTab.entries.forEach { tab ->
                val active = state.studioTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(AkShapes.Control)
                        .then(
                            if (active) {
                                Modifier
                                    .background(palette.accent.copy(alpha = 0.16f))
                                    .border(1.dp, palette.accent.copy(alpha = 0.65f), AkShapes.Control)
                            } else Modifier
                        )
                        .clickable { onSelectTab(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        fontFamily = OxaniumFont,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 12.sp,
                        letterSpacing = 1.2.sp,
                        color = if (active) palette.accent else palette.textSecondary
                    )
                }
            }
        }

        when (state.studioTab) {
            StudioTab.AVATARS -> AvatarShowcaseTab(state, onSelectAvatar, Modifier.weight(1f))
            StudioTab.THEMES -> ThemeSpectrumTab(state, onSelectTheme, Modifier.weight(1f))
            StudioTab.VOICE -> VoiceLabTab(state, onIntensityChange, onVoiceConfigChange, onTestVoice, Modifier.weight(1f))
        }
    }
}

@Composable
private fun AvatarShowcaseTab(
    state: AkUiState,
    onSelectAvatar: (AvatarType) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = akPalette()
    val avatars = AvatarType.entries
    val initial = avatars.indexOf(state.settings.avatar).coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initial, pageCount = { avatars.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            val avatar = avatars[page]
            val isActive = state.settings.avatar == avatar

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                // Framed Obsidian Live 60fps Stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .akGlassPanel(
                            shape = AkShapes.Panel,
                            borderColor = if (isActive) palette.accent.copy(alpha = 0.7f) else palette.border
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    MorphAvatarCanvas(
                        avatarType = avatar,
                        voiceState = if (isActive) state.voiceState else VoiceState.IDLE,
                        audioLevel = if (isActive) state.audioLevel else 0f,
                        lowPowerMode = state.settings.lowPowerMode,
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .aspectRatio(1f)
                    )
                    if (isActive) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(14.dp)
                                .clip(AkShapes.Control)
                                .background(palette.accent.copy(alpha = 0.16f))
                                .border(1.dp, palette.accent.copy(alpha = 0.6f), AkShapes.Control)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "ACTIVE",
                                fontFamily = OxaniumFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                letterSpacing = 1.sp,
                                color = palette.accent
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = avatar.displayName,
                        fontFamily = OxaniumFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 22.sp,
                        letterSpacing = 0.8.sp,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = avatar.summary,
                        fontFamily = Exo2Font,
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(14.dp))

                // High-contrast ACTIVATE / ACTIVE CTA
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(AkShapes.Button)
                        .background(if (isActive) palette.chipFill else palette.accent)
                        .border(1.dp, palette.accent, AkShapes.Button)
                        .clickable(enabled = !isActive) { onSelectAvatar(avatar) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isActive) "ACTIVE ON HOME" else "ACTIVATE",
                        fontFamily = OxaniumFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        letterSpacing = 1.8.sp,
                        color = if (isActive) palette.accent else palette.voidBg
                    )
                }
            }
        }

        // Subtle Prev / Dots / Next Rail
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = {
                    val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
                    scope.launch { pagerState.animateScrollToPage(prev) }
                },
                enabled = pagerState.currentPage > 0
            ) {
                Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous avatar", tint = if (pagerState.currentPage > 0) palette.textPrimary else palette.border)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                avatars.forEachIndexed { idx, _ ->
                    val current = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .size(width = if (current) 22.dp else 7.dp, height = 7.dp)
                            .clip(CircleShape)
                            .background(if (current) palette.accent else palette.border)
                            .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                    )
                }
            }

            IconButton(
                onClick = {
                    val next = (pagerState.currentPage + 1).coerceAtMost(avatars.lastIndex)
                    scope.launch { pagerState.animateScrollToPage(next) }
                },
                enabled = pagerState.currentPage < avatars.lastIndex
            ) {
                Icon(Icons.Outlined.ChevronRight, contentDescription = "Next avatar", tint = if (pagerState.currentPage < avatars.lastIndex) palette.textPrimary else palette.border)
            }
        }
    }
}

@Composable
private fun ThemeSpectrumTab(
    state: AkUiState,
    onSelectTheme: (EnvironmentTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = akPalette()
    val themes = EnvironmentTheme.entries

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        themes.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { env ->
                    val p = paletteFor(env)
                    val active = state.settings.theme == env
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .akGlassPanel(
                                shape = AkShapes.Tile,
                                borderColor = if (active) p.accent else palette.border,
                                borderWidth = if (active) 1.4.dp else 1.dp,
                                elevated = active
                            )
                            .clickable { onSelectTheme(env) }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Crisp layered mini-preview swatch
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(AkShapes.Control)
                        ) {
                            drawRect(Brush.linearGradient(listOf(p.voidBg, p.ambientBg, p.surface)))
                            drawCircle(
                                Brush.radialGradient(listOf(p.accent.copy(alpha = 0.5f), Color.Transparent), Offset(size.width * 0.72f, size.height * 0.4f), size.width * 0.65f),
                                radius = size.width * 0.65f,
                                center = Offset(size.width * 0.72f, size.height * 0.4f)
                            )
                            drawCircle(p.accentSecondary.copy(alpha = 0.45f), size.height * 0.28f, Offset(size.width * 0.74f, size.height * 0.5f), style = Stroke(1.4f))
                            drawCircle(p.accent, size.height * 0.14f, Offset(size.width * 0.74f, size.height * 0.5f))
                        }

                        Text(
                            text = env.displayName,
                            fontFamily = OxaniumFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = if (active) p.accent else palette.textPrimary
                        )
                        // Full untruncated readable description
                        Text(
                            text = env.desc,
                            fontFamily = Exo2Font,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun VoiceLabTab(
    state: AkUiState,
    onIntensityChange: (Float) -> Unit,
    onVoiceConfigChange: (VoiceConfig) -> Unit,
    onTestVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = akPalette()
    val vc = state.settings.voiceConfig

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Dual-Mode Voice Engine Switcher
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .akGlassPanel(shape = AkShapes.Panel)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionLabel("Voice Engine")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AkShapes.Bar)
                    .background(palette.voidBg)
                    .border(1.dp, palette.border, AkShapes.Bar)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                com.aftabkhan.akcompanion.core.model.VoiceEngineMode.entries.forEach { mode ->
                    val selected = vc.engineMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(AkShapes.Control)
                            .background(if (selected) palette.accent.copy(alpha = 0.16f) else Color.Transparent)
                            .border(1.dp, if (selected) palette.accent else Color.Transparent, AkShapes.Control)
                            .clickable { onVoiceConfigChange(vc.copy(engineMode = mode)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            mode.label,
                            fontFamily = OxaniumFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            letterSpacing = 1.sp,
                            color = if (selected) palette.accent else palette.textSecondary
                        )
                    }
                }
            }
            if (state.lastVoiceOutputLabel.isNotBlank()) {
                Text(
                    state.lastVoiceOutputLabel,
                    fontFamily = OxaniumFont,
                    fontSize = 11.5.sp,
                    color = palette.accentSecondary
                )
            }

            if (vc.engineMode == com.aftabkhan.akcompanion.core.model.VoiceEngineMode.GEMINI_STUDIO) {
                Text(
                    "Studio Voice Persona (Shares 10-Key Pool)",
                    fontFamily = OxaniumFont,
                    fontSize = 11.5.sp,
                    color = palette.textSecondary
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    com.aftabkhan.akcompanion.core.model.GeminiStudioVoice.entries.forEach { sv ->
                        val active = vc.studioVoice == sv
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(AkShapes.Control)
                                .background(if (active) palette.accent.copy(alpha = 0.14f) else palette.chipFill)
                                .border(1.dp, if (active) palette.accent else palette.border, AkShapes.Control)
                                .clickable { onVoiceConfigChange(vc.copy(studioVoice = sv)) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(sv.voiceName, fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = if (active) palette.accent else palette.textPrimary)
                            Text(sv.roleLabel, fontFamily = Exo2Font, fontSize = 12.sp, color = palette.textSecondary)
                        }
                    }
                }
            } else {
                Text(
                    "Device Voice Profile (Google Neural Recommended)",
                    fontFamily = OxaniumFont,
                    fontSize = 11.5.sp,
                    color = palette.textSecondary
                )
                if (state.availableDeviceVoices.isEmpty()) {
                    Text(
                        "System default Google Neural hi-IN voice will be selected automatically.",
                        fontFamily = Exo2Font,
                        fontSize = 12.5.sp,
                        color = palette.textSecondary
                    )
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PillButton("Auto Best", vc.preferredDeviceVoice.isBlank()) {
                            onVoiceConfigChange(vc.copy(preferredDeviceVoice = ""))
                        }
                        state.availableDeviceVoices.forEach { dv ->
                            PillButton(dv.displayLabel, vc.preferredDeviceVoice == dv.id) {
                                onVoiceConfigChange(vc.copy(preferredDeviceVoice = dv.id))
                            }
                        }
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
            VoiceSlider("Speech Speed", "${"%.2f".format(vc.speed)}x", vc.speed, 0.75f..1.50f) {
                onVoiceConfigChange(vc.copy(speed = it))
            }
            VoiceSlider("Voice Pitch", "%.2f".format(vc.pitch), vc.pitch, 0.75f..1.35f) {
                onVoiceConfigChange(vc.copy(pitch = it))
            }
            VoiceSlider("Ambient Motion", "${(state.settings.bgIntensity * 100).roundToInt()}%", state.settings.bgIntensity, 0f..1f) {
                onIntensityChange(it)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .akGlassPanel(shape = AkShapes.Panel)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Voice Tone", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, letterSpacing = 1.2.sp, color = palette.textSecondary)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VoiceTone.entries.forEach { tone ->
                    PillButton(tone.label, vc.tone == tone) { onVoiceConfigChange(vc.copy(tone = tone)) }
                }
            }

            Text("Voice Accent", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, letterSpacing = 1.2.sp, color = palette.textSecondary)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton("Hindi / Hinglish", vc.localeTag == "hi-IN") { onVoiceConfigChange(vc.copy(localeTag = "hi-IN")) }
                PillButton("English (India)", vc.localeTag == "en-IN") { onVoiceConfigChange(vc.copy(localeTag = "en-IN")) }
            }

            Text("Hands-Free Pause Sensitivity", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, letterSpacing = 1.2.sp, color = palette.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PauseSensitivity.entries.forEach { p ->
                    PillButton(p.label, vc.pauseSensitivity == p) { onVoiceConfigChange(vc.copy(pauseSensitivity = p)) }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(AkShapes.Button)
                .background(palette.accent)
                .clickable { onTestVoice() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "TEST VOICE",
                fontFamily = OxaniumFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                letterSpacing = 2.sp,
                color = palette.voidBg
            )
        }
    }
}

@Composable
private fun VoiceSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val palette = akPalette()
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontFamily = OxaniumFont, fontSize = 12.sp, letterSpacing = 0.8.sp, color = palette.textSecondary)
            Text(valueText, fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = palette.accent)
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

@Composable
internal fun SectionLabel(text: String) {
    val palette = akPalette()
    Text(
        text = text.uppercase(),
        fontFamily = OxaniumFont,
        fontWeight = FontWeight.SemiBold,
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
            .background(if (selected) palette.accent.copy(alpha = 0.16f) else palette.chipFill)
            .border(1.dp, if (selected) palette.accent else palette.border, AkShapes.Control)
            .clickable { onClick() }
            .padding(horizontal = 13.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            fontFamily = OxaniumFont,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 12.sp,
            color = if (selected) palette.accent else palette.textSecondary
        )
    }
}
