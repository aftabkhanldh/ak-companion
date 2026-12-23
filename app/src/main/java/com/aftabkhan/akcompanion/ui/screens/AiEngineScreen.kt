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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.StarOutline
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.core.data.prefs.SecureKeyStore
import com.aftabkhan.akcompanion.core.model.AiProviderType
import com.aftabkhan.akcompanion.core.model.KeyHealthStatus
import com.aftabkhan.akcompanion.core.model.ThirdPartyPreset
import com.aftabkhan.akcompanion.ui.state.AkUiState
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.Exo2Font
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akGlassPanel
import com.aftabkhan.akcompanion.ui.theme.akPalette

@Composable
fun AiEngineScreen(
    state: AkUiState,
    onBackHome: () -> Unit,
    onOpenDrawer: () -> Unit,
    onSelectActiveProvider: (AiProviderType) -> Unit,
    onToggleAutoFallbackTp: () -> Unit,
    onToggleSmartFallback429: () -> Unit,
    onAddGeminiKey: (apiKey: String, label: String) -> Unit,
    onRemoveGeminiKey: (id: String) -> Unit,
    onPromoteGeminiKey: (id: String) -> Unit,
    onClearAllGeminiKeys: () -> Unit,
    onSaveGeminiModel: (String) -> Unit,
    onRefreshGeminiModels: (apiKeyOverride: String) -> Unit,
    onTestGeminiConnection: (apiKeyOverride: String, modelOverride: String) -> Unit,
    onSaveThirdPartyProfile: (
        existingId: String?,
        label: String,
        preset: ThirdPartyPreset,
        baseUrl: String,
        model: String,
        apiKeyInput: String
    ) -> Unit,
    onSelectThirdPartyProfile: (id: String) -> Unit,
    onDeleteThirdPartyProfile: (id: String) -> Unit,
    onFetchThirdPartyModels: (profileId: String?, baseUrl: String, apiKeyOverride: String) -> Unit,
    onTestThirdPartyConnection: (profileId: String?, baseUrl: String, apiKeyOverride: String, model: String) -> Unit
) {
    val palette = akPalette()
    var activeTab by remember { mutableStateOf(state.settings.activeAiProvider) }

    val statusColor = when (state.aiConnectionStatus) {
        "CONNECTED" -> palette.granted
        "ERROR" -> palette.danger
        else -> palette.warning
    }
    val statusText = when (state.aiConnectionStatus) {
        "CONNECTED" -> "Connected"
        "ERROR" -> "Connection Error"
        else -> if (state.hasActiveAiKey) "Ready" else "Key Required"
    }

    val activeTpProfile = state.thirdPartyProfilesWithKeys.firstOrNull {
        it.id == state.settings.activeThirdPartyProfileId
    } ?: state.thirdPartyProfilesWithKeys.firstOrNull()

    val activeModelBadge = when (state.settings.activeAiProvider) {
        AiProviderType.GEMINI -> state.settings.geminiModel
        AiProviderType.THIRD_PARTY -> activeTpProfile?.model?.ifBlank { "No model" } ?: "No profile"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        DrawerRouteTopBar(
            title = "AI ENGINE & API SETUP",
            onBackHome = onBackHome,
            onOpenDrawer = onOpenDrawer
        )

        // Live Status Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .akGlassPanel(shape = AkShapes.Tile, borderColor = statusColor.copy(alpha = 0.52f))
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(statusColor))
                Column {
                    Text(
                        statusText,
                        fontFamily = OxaniumFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = palette.textPrimary
                    )
                    if (state.aiConnectionDetail.isNotBlank()) {
                        Text(
                            state.aiConnectionDetail,
                            fontFamily = Exo2Font,
                            fontSize = 12.5.sp,
                            color = palette.textSecondary
                        )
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
                Text(
                    activeModelBadge,
                    fontFamily = OxaniumFont,
                    fontSize = 11.sp,
                    color = palette.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Active Engine Selector + Fallback Toggle
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .akGlassPanel(shape = AkShapes.Panel)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionLabel("Active Engine")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EngineSelectChip(
                    label = "Use Gemini",
                    selected = state.settings.activeAiProvider == AiProviderType.GEMINI,
                    modifier = Modifier.weight(1f)
                ) { onSelectActiveProvider(AiProviderType.GEMINI) }
                EngineSelectChip(
                    label = "Use 3rd-Party",
                    selected = state.settings.activeAiProvider == AiProviderType.THIRD_PARTY,
                    modifier = Modifier.weight(1f)
                ) { onSelectActiveProvider(AiProviderType.THIRD_PARTY) }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        "Auto-Fallback to 3rd-Party on Quota Limit",
                        fontFamily = OxaniumFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = palette.textPrimary
                    )
                    Text(
                        "Switches seamlessly if all Gemini keys hit rate limits.",
                        fontFamily = Exo2Font,
                        fontSize = 12.sp,
                        color = palette.textSecondary
                    )
                }
                Switch(
                    checked = state.settings.autoFallbackToThirdParty,
                    onCheckedChange = { onToggleAutoFallbackTp() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.voidBg,
                        checkedTrackColor = palette.accent,
                        uncheckedThumbColor = palette.textSecondary,
                        uncheckedTrackColor = palette.chipFill
                    )
                )
            }
        }

        // Chamfered Segmented Switcher: GEMINI DIRECT | 3RD-PARTY API
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AkShapes.Bar)
                .background(palette.surface)
                .border(1.dp, palette.border, AkShapes.Bar)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(AiProviderType.GEMINI to "GEMINI DIRECT", AiProviderType.THIRD_PARTY to "3RD-PARTY API").forEach { (tab, title) ->
                val selected = activeTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(AkShapes.Control)
                        .background(if (selected) palette.accent.copy(alpha = 0.16f) else androidx.compose.ui.graphics.Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = if (selected) palette.accent else androidx.compose.ui.graphics.Color.Transparent,
                            shape = AkShapes.Control
                        )
                        .clickable { activeTab = tab },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        title,
                        fontFamily = OxaniumFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        letterSpacing = 1.2.sp,
                        color = if (selected) palette.accent else palette.textSecondary
                    )
                }
            }
        }

        if (activeTab == AiProviderType.GEMINI) {
            GeminiDirectSection(
                state = state,
                onAddKey = onAddGeminiKey,
                onRemoveKey = onRemoveGeminiKey,
                onPromoteKey = onPromoteGeminiKey,
                onClearAllKeys = onClearAllGeminiKeys,
                onSaveModel = onSaveGeminiModel,
                onRefreshModels = onRefreshGeminiModels,
                onTestConnection = onTestGeminiConnection,
                onToggleSmartFallback429 = onToggleSmartFallback429
            )
        } else {
            ThirdPartySection(
                state = state,
                onSaveProfile = onSaveThirdPartyProfile,
                onSelectProfile = onSelectThirdPartyProfile,
                onDeleteProfile = onDeleteThirdPartyProfile,
                onFetchModels = onFetchThirdPartyModels,
                onTestConnection = onTestThirdPartyConnection
            )
        }
    }
}

@Composable
private fun EngineSelectChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = akPalette()
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(AkShapes.Control)
            .background(if (selected) palette.accent else palette.chipFill)
            .border(1.dp, if (selected) palette.accent else palette.border, AkShapes.Control)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontFamily = OxaniumFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            color = if (selected) palette.voidBg else palette.textPrimary
        )
    }
}

@Composable
private fun GeminiDirectSection(
    state: AkUiState,
    onAddKey: (String, String) -> Unit,
    onRemoveKey: (String) -> Unit,
    onPromoteKey: (String) -> Unit,
    onClearAllKeys: () -> Unit,
    onSaveModel: (String) -> Unit,
    onRefreshModels: (String) -> Unit,
    onTestConnection: (String, String) -> Unit,
    onToggleSmartFallback429: () -> Unit
) {
    val palette = akPalette()
    var newKey by remember { mutableStateOf("") }
    var newLabel by remember { mutableStateOf("") }
    var revealKey by remember { mutableStateOf(false) }
    var customModel by remember(state.settings.geminiModel) { mutableStateOf(state.settings.geminiModel) }

    val modelPool = remember(state.settings.cachedGeminiModels) {
        (state.settings.cachedGeminiModels + com.aftabkhan.akcompanion.core.ai.GeminiClient.FALLBACK_CHAIN)
            .filterNot { com.aftabkhan.akcompanion.core.ai.GeminiClient.isExcludedOrDeadChatModel(it) }
            .distinct()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .akGlassPanel(shape = AkShapes.Panel)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel("Gemini API Keys (${state.geminiKeyEntries.size}/${SecureKeyStore.MAX_GEMINI_KEYS})")
            if (state.geminiKeyEntries.isNotEmpty()) {
                Text(
                    "CLEAR ALL",
                    fontFamily = OxaniumFont,
                    fontSize = 11.sp,
                    color = palette.danger,
                    modifier = Modifier.clickable { onClearAllKeys() }
                )
            }
        }

        if (state.geminiKeyEntries.isEmpty()) {
            Text(
                "No Gemini keys saved yet. Add up to 10 keys for shared Chat & Studio Voice failover.",
                fontFamily = Exo2Font,
                fontSize = 13.5.sp,
                color = palette.textSecondary
            )
        } else {
            state.geminiKeyEntries.forEachIndexed { idx, entry ->
                val badgeColor = when (entry.status) {
                    KeyHealthStatus.ACTIVE -> palette.granted
                    KeyHealthStatus.COOLDOWN -> palette.warning
                    KeyHealthStatus.INVALID -> palette.danger
                    KeyHealthStatus.STANDBY -> palette.accentSecondary
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AkShapes.Control)
                        .background(palette.chipFill)
                        .border(1.dp, if (idx == 0) palette.accent.copy(alpha = 0.5f) else palette.border, AkShapes.Control)
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(entry.label, fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = palette.textPrimary)
                            Text(entry.status.label.uppercase(), fontFamily = OxaniumFont, fontSize = 10.sp, color = badgeColor)
                        }
                        Text(entry.maskedKey, fontFamily = Exo2Font, fontSize = 12.sp, color = palette.textSecondary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (idx > 0) {
                            IconButton(onClick = { onPromoteKey(entry.id) }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Outlined.StarOutline, contentDescription = "Set primary", tint = palette.accent, modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(onClick = { onRemoveKey(entry.id) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove key", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Add Key Input
        OutlinedTextField(
            value = newKey,
            onValueChange = { newKey = it },
            placeholder = { Text("Paste Gemini API key", fontFamily = Exo2Font, fontSize = 14.5.sp, color = palette.textSecondary) },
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
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AkField(newLabel, { newLabel = it }, "Label (optional)", Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .height(54.dp)
                    .clip(AkShapes.Control)
                    .background(palette.accent)
                    .clickable {
                        if (newKey.isNotBlank()) {
                            onAddKey(newKey, newLabel)
                            newKey = ""
                            newLabel = ""
                        }
                    }
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("ADD KEY", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = palette.voidBg)
            }
        }

        Text(
            "Stored privately on this device. Used only for direct live AI responses.",
            fontFamily = Exo2Font,
            fontSize = 12.5.sp,
            color = palette.textSecondary
        )

        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.border))

        // Live Model Discovery
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel("Primary Model")
            Row(
                modifier = Modifier
                    .clip(AkShapes.Control)
                    .background(palette.chipFill)
                    .border(1.dp, palette.border, AkShapes.Control)
                    .clickable(enabled = !state.isFetchingModels) { onRefreshModels(newKey) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh live models", tint = palette.accent, modifier = Modifier.size(14.dp))
                Text(
                    if (state.isFetchingModels) "Refreshing..." else "Refresh Live Models",
                    fontFamily = OxaniumFont,
                    fontSize = 11.sp,
                    color = palette.accent
                )
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            modelPool.forEach { m ->
                PillButton(m, state.settings.geminiModel == m) {
                    customModel = m
                    onSaveModel(m)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AkField(customModel, { customModel = it }, "Custom model ID", Modifier.weight(1f))
            AkActionBtn("Apply", Modifier.height(54.dp), secondary = true) { onSaveModel(customModel) }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text("Flash-Lite Quota Fallback", fontFamily = OxaniumFont, fontWeight = FontWeight.Medium, fontSize = 13.5.sp, color = palette.textPrimary)
                Text("Drops to Flash-Lite if all saved keys hit HTTP 429.", fontFamily = Exo2Font, fontSize = 12.sp, color = palette.textSecondary)
            }
            Switch(
                checked = state.settings.smartFallback429,
                onCheckedChange = { onToggleSmartFallback429() },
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
                    .clickable(enabled = !state.isTestingAi) { onTestConnection(newKey, customModel) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (state.isTestingAi) "TESTING..." else "TEST CONNECTION",
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    color = palette.voidBg
                )
            }
        }
    }
}

@Composable
private fun ThirdPartySection(
    state: AkUiState,
    onSaveProfile: (String?, String, ThirdPartyPreset, String, String, String) -> Unit,
    onSelectProfile: (String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onFetchModels: (String?, String, String) -> Unit,
    onTestConnection: (String?, String, String, String) -> Unit
) {
    val palette = akPalette()
    val profiles = state.thirdPartyProfilesWithKeys
    val activeProfile = profiles.firstOrNull { it.id == state.settings.activeThirdPartyProfileId } ?: profiles.firstOrNull()

    var editingId by remember(activeProfile?.id) { mutableStateOf(activeProfile?.id) }
    var preset by remember(activeProfile?.id) { mutableStateOf(activeProfile?.preset ?: ThirdPartyPreset.GROQ) }
    var label by remember(activeProfile?.id) { mutableStateOf(activeProfile?.label ?: ThirdPartyPreset.GROQ.displayName) }
    var baseUrl by remember(activeProfile?.id) { mutableStateOf(activeProfile?.baseUrl ?: ThirdPartyPreset.GROQ.defaultBaseUrl) }
    var model by remember(activeProfile?.id) { mutableStateOf(activeProfile?.model.orEmpty()) }
    var apiKey by remember(activeProfile?.id) { mutableStateOf("") }
    var revealKey by remember { mutableStateOf(false) }
    var modelFilter by remember { mutableStateOf("") }

    val filteredModels = remember(state.settings.cachedThirdPartyModels, modelFilter) {
        val q = modelFilter.trim().lowercase()
        state.settings.cachedThirdPartyModels.filter { q.isEmpty() || it.lowercase().contains(q) }.take(40)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .akGlassPanel(shape = AkShapes.Panel)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (profiles.isNotEmpty()) {
            SectionLabel("Saved Profiles")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                profiles.forEach { p ->
                    PillButton(p.label, editingId == p.id) {
                        onSelectProfile(p.id)
                    }
                }
                PillButton("+ New Profile", editingId == null) {
                    editingId = null
                    preset = ThirdPartyPreset.GROQ
                    label = ThirdPartyPreset.GROQ.displayName
                    baseUrl = ThirdPartyPreset.GROQ.defaultBaseUrl
                    model = ""
                    apiKey = ""
                }
            }
        }

        SectionLabel("Provider Preset")
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThirdPartyPreset.entries.forEach { pr ->
                PillButton(pr.displayName, preset == pr) {
                    preset = pr
                    if (pr != ThirdPartyPreset.CUSTOM) {
                        baseUrl = pr.defaultBaseUrl
                    }
                    label = pr.displayName
                }
            }
        }

        AkField(label, { label = it }, "Provider Label", Modifier.fillMaxWidth())
        AkField(baseUrl, { baseUrl = it }, "Base URL (e.g. https://api.groq.com/openai/v1)", Modifier.fillMaxWidth())

        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            placeholder = {
                Text(
                    if (activeProfile?.hasKey == true && editingId == activeProfile.id)
                        "Saved (${activeProfile.maskedKey}) — enter new key to replace"
                    else "Paste provider API key",
                    fontFamily = Exo2Font,
                    fontSize = 14.sp,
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

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AkActionBtn(
                if (state.isFetchingModels) "Fetching..." else "Fetch Live Models",
                Modifier.weight(1f),
                secondary = true
            ) {
                if (!state.isFetchingModels) onFetchModels(editingId, baseUrl, apiKey)
            }
            AkActionBtn(
                if (state.isTestingAi) "Testing..." else "Test Connection",
                Modifier.weight(1f),
                secondary = true
            ) {
                if (!state.isTestingAi) onTestConnection(editingId, baseUrl, apiKey, model)
            }
        }

        if (state.settings.cachedThirdPartyModels.isNotEmpty()) {
            SectionLabel("Live Models (${state.settings.cachedThirdPartyModels.size})")
            AkField(modelFilter, { modelFilter = it }, "Filter live models...", Modifier.fillMaxWidth())
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filteredModels.forEach { m ->
                    PillButton(m, model == m) { model = m }
                }
            }
        }

        AkField(model, { model = it }, "Model ID (manual override)", Modifier.fillMaxWidth())

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(AkShapes.Control)
                    .background(palette.accent)
                    .clickable {
                        onSaveProfile(editingId, label, preset, baseUrl, model, apiKey)
                        apiKey = ""
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("SAVE PROFILE", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = palette.voidBg)
            }
            if (editingId != null) {
                AkActionBtn("Delete", Modifier.height(46.dp), secondary = true) {
                    onDeleteProfile(editingId!!)
                    editingId = null
                    apiKey = ""
                }
            }
        }
    }
}
