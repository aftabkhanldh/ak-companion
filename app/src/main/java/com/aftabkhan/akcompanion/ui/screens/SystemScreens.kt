package com.aftabkhan.akcompanion.ui.screens

import android.Manifest
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aftabkhan.akcompanion.core.system.SystemAccessHelper
import com.aftabkhan.akcompanion.ui.state.AkUiState
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.Exo2Font
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akGlassPanel
import com.aftabkhan.akcompanion.ui.theme.akPalette

@Composable
fun PermissionsScreen(
    state: AkUiState,
    onOpenDrawer: () -> Unit,
    onRequestPermission: (String) -> Unit
) {
    val palette = akPalette()
    val context = LocalContext.current
    val p = state.permissions

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onOpenDrawer, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Outlined.Menu, contentDescription = "Open menu", tint = palette.textPrimary)
            }
            Spacer(Modifier.width(6.dp))
            Text("PERMISSIONS", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, letterSpacing = 2.4.sp, color = palette.textPrimary)
        }

        SectionLabel("Voice & Core")
        PermissionRow("Microphone", "Voice capture and hands-free talk", p.microphone) {
            onRequestPermission(Manifest.permission.RECORD_AUDIO)
        }
        PermissionRow("Notifications", "Background active status and alerts", p.notifications) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                onRequestPermission(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                SystemAccessHelper.openAppSettings(context)
            }
        }

        SectionLabel("Device Tasks")
        PermissionRow("Phone & Dialer", "Direct call and dialer access", p.phone) {
            onRequestPermission(Manifest.permission.CALL_PHONE)
        }
        PermissionRow("Contacts", "Search saved contacts when dialing", p.contacts) {
            onRequestPermission(Manifest.permission.READ_CONTACTS)
        }
        PermissionRow("Camera (Flashlight)", "Hardware torch control", p.camera) {
            onRequestPermission(Manifest.permission.CAMERA)
        }

        SectionLabel("Advanced System Access")
        PermissionRow("Overlay Over Apps", "Floating summon orb above other apps", p.overlay) {
            SystemAccessHelper.openOverlaySettings(context)
        }
        PermissionRow("Battery Optimization Bypass", "Keep voice readiness active reliably", p.batteryUnrestricted) {
            SystemAccessHelper.openBatteryOptimizationSettings(context)
        }
        PermissionRow("Accessibility Engine", "Quick home, back, shade, and lock actions", p.accessibility) {
            SystemAccessHelper.openAccessibilitySettings(context)
        }
        PermissionRow("Notification Access", "Read incoming alert summaries", p.notificationAccess) {
            SystemAccessHelper.openNotificationListenerSettings(context)
        }
        PermissionRow(
            "Device Administrator",
            "Enables instant voice/tap screen locking and system security controls.",
            p.deviceAdmin
        ) {
            SystemAccessHelper.openDeviceAdminActivation(context)
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onEnable: () -> Unit
) {
    val palette = akPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .akGlassPanel(
                shape = AkShapes.Control,
                borderColor = if (granted) palette.granted.copy(alpha = 0.42f) else palette.border
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = palette.textPrimary)
            Text(subtitle, fontFamily = Exo2Font, fontSize = 12.sp, lineHeight = 16.sp, color = palette.textSecondary)
        }
        Box(
            modifier = Modifier
                .clip(AkShapes.Control)
                .background(if (granted) palette.granted.copy(alpha = 0.14f) else palette.accent)
                .border(1.dp, if (granted) palette.granted.copy(alpha = 0.6f) else palette.accent, AkShapes.Control)
                .clickable(enabled = !granted) { onEnable() }
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Text(
                text = if (granted) "GRANTED" else "ENABLE",
                fontFamily = OxaniumFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                letterSpacing = 0.8.sp,
                color = if (granted) palette.granted else palette.voidBg
            )
        }
    }
}

@Composable
fun BackgroundOverlayScreen(
    state: AkUiState,
    onOpenDrawer: () -> Unit,
    onToggleBgService: () -> Unit,
    onToggleLockScreen: () -> Unit,
    onToggleOverlay: () -> Unit,
    onToggleAutoBoot: () -> Unit,
    onToggleKeepAwake: () -> Unit
) {
    val palette = akPalette()
    val s = state.settings

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onOpenDrawer, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Outlined.Menu, contentDescription = "Open menu", tint = palette.textPrimary)
            }
            Spacer(Modifier.width(6.dp))
            Text("BACKGROUND & OVERLAY", fontFamily = OxaniumFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, letterSpacing = 1.8.sp, color = palette.textPrimary)
        }

        ToggleCeramicRow(
            "Background Service",
            "Keeps RUAK active with a quiet persistent notification.",
            s.bgServiceEnabled,
            onToggleBgService
        )
        ToggleCeramicRow(
            "Lock-Screen Companion Mode",
            "Allows RUAK to wake and display over the lock screen.",
            s.lockScreenMode,
            onToggleLockScreen
        )
        ToggleCeramicRow(
            "Floating Overlay Core",
            "Draggable quick-summon orb shown above other apps.",
            s.floatingOverlayEnabled,
            onToggleOverlay
        )
        ToggleCeramicRow(
            "Auto-Start on Boot",
            "Automatically restores background readiness after restart.",
            s.autoStartOnBoot,
            onToggleAutoBoot
        )
        ToggleCeramicRow(
            "Keep Screen Awake on Home",
            "Prevents screen sleep during desk or bedside conversations.",
            s.keepScreenAwake,
            onToggleKeepAwake
        )
    }
}

@Composable
private fun ToggleCeramicRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val palette = akPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .akGlassPanel(
                shape = AkShapes.Tile,
                borderColor = if (checked) palette.accent.copy(alpha = 0.65f) else palette.border
            )
            .clickable { onToggle() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
