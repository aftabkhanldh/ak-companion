package com.aftabkhan.akcompanion.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.ui.state.AkUiState
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.Exo2Font
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akGlassPanel
import com.aftabkhan.akcompanion.ui.theme.akPalette

@Composable
fun PreferencesScreen(
    state: AkUiState,
    onOpenDrawer: () -> Unit,
    onReplayIntro: () -> Unit,
    onToggleShowTranscript: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleBiometricLock: () -> Unit,
    onToggleLowPower: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onClearHistory: () -> Unit
) {
    val palette = akPalette()
    val s = state.settings
    var showClearConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onOpenDrawer, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Outlined.Menu, contentDescription = "Open menu", tint = palette.textPrimary)
            }
            Spacer(Modifier.width(6.dp))
            Text("PREFERENCES", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, letterSpacing = 2.2.sp, color = palette.textPrimary)
        }

        SectionLabel("Experience")
        AkActionBtn("Replay Intro Sequence", Modifier.fillMaxWidth(), onClick = onReplayIntro)
        PrefToggleRow(
            "Show Live Transcript on Home",
            "Displays the latest reply gently below the mode dial.",
            s.showLiveTranscript,
            onToggleShowTranscript
        )
        PrefToggleRow(
            "Haptic Feedback",
            "Subtle tactile confirmation for mic and key controls.",
            s.hapticFeedback,
            onToggleHaptics
        )
        PrefToggleRow(
            "Biometric Lock for Memory Vault",
            "Requires device fingerprint or face authentication to open Vault.",
            s.biometricVaultLock,
            onToggleBiometricLock
        )
        PrefToggleRow(
            "Reduced Motion",
            "Slows ambient and avatar animations to conserve power.",
            s.lowPowerMode,
            onToggleLowPower
        )

        Spacer(Modifier.height(4.dp))
        SectionLabel("Data Management")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .akGlassPanel(shape = AkShapes.Panel)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AkActionBtn("Export Vault & Notes (JSON)", Modifier.fillMaxWidth(), secondary = true, onClick = onExportJson)
            AkActionBtn("Import Backup (JSON)", Modifier.fillMaxWidth(), secondary = true, onClick = onImportJson)
            AkActionBtn("Clear Conversation History", Modifier.fillMaxWidth(), secondary = true) { showClearConfirm = true }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "RUAK • v1.0",
            fontFamily = OxaniumFont,
            fontSize = 12.sp,
            letterSpacing = 2.sp,
            color = palette.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = palette.ambientBg,
            title = { Text("Clear Conversation History", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, color = palette.textPrimary) },
            text = {
                Text(
                    "All recorded voice and text conversations will be removed permanently.",
                    fontFamily = Exo2Font,
                    fontSize = 15.sp,
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onClearHistory()
                    showClearConfirm = false
                }) { Text("Clear All", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, color = palette.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel", fontFamily = OxaniumFont, color = palette.textSecondary) }
            }
        )
    }
}

@Composable
private fun PrefToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val palette = akPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .akGlassPanel(shape = AkShapes.Tile, borderColor = if (checked) palette.accent.copy(alpha = 0.65f) else palette.border)
            .clickable { onToggle() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = palette.textPrimary)
            Text(subtitle, fontFamily = Exo2Font, fontSize = 13.sp, lineHeight = 18.sp, color = palette.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.voidBg,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.chipFill
            )
        )
    }
}
