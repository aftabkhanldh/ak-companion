package com.aftabkhan.akcompanion.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aftabkhan.akcompanion.core.system.SystemAccessHelper
import com.aftabkhan.akcompanion.core.system.findActivity
import com.aftabkhan.akcompanion.ui.state.AkUiState
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.Exo2Font
import com.aftabkhan.akcompanion.ui.theme.OxaniumFont
import com.aftabkhan.akcompanion.ui.theme.akGlassPanel
import com.aftabkhan.akcompanion.ui.theme.akPalette

@Composable
fun PermissionsScreen(
    state: AkUiState,
    onBackHome: () -> Unit,
    onOpenDrawer: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val palette = akPalette()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val p = state.permissions

    // Live auto-refresh immediately when returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) onRefreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val runtimePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onRefreshPermissions()
        if (granted) onShowToast("Permission granted")
    }

    val deviceAdminLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshPermissions()
    }

    fun requestRuntimeSafely(permission: String) {
        if (permission == Manifest.permission.POST_NOTIFICATIONS && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            SystemAccessHelper.openNotificationSettings(context, onShowToast)
            return
        }
        val activity = context.findActivity()
        val previouslyAsked = SystemAccessHelper.wasPermissionRequested(context, permission)
        val shouldShowRationale = activity != null && runCatching {
            ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        }.getOrDefault(false)

        if (previouslyAsked && !shouldShowRationale) {
            onShowToast("Enable this permission in App Settings")
            SystemAccessHelper.openAppSettings(context, onShowToast)
            return
        }

        SystemAccessHelper.markPermissionRequested(context, permission)
        runCatching {
            runtimePermLauncher.launch(permission)
        }.onFailure {
            onShowToast("Opening App Settings")
            SystemAccessHelper.openAppSettings(context, onShowToast)
        }
    }

    fun launchDeviceAdminSafely() {
        runCatching {
            deviceAdminLauncher.launch(SystemAccessHelper.buildDeviceAdminIntent(context))
        }.onFailure {
            SystemAccessHelper.openDeviceAdminFallback(context, onShowToast)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        DrawerRouteTopBar(
            title = "PERMISSIONS",
            onBackHome = onBackHome,
            onOpenDrawer = onOpenDrawer
        )

        SectionLabel("Voice & Core")
        PermissionRow("Microphone", "Voice capture and hands-free talk", p.microphone) {
            requestRuntimeSafely(Manifest.permission.RECORD_AUDIO)
        }
        PermissionRow("Notifications", "Background active status and alerts", p.notifications) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                requestRuntimeSafely(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                SystemAccessHelper.openNotificationSettings(context, onShowToast)
            }
        }

        SectionLabel("Device Tasks")
        PermissionRow("Phone & Dialer", "Direct call and dialer access", p.phone) {
            requestRuntimeSafely(Manifest.permission.CALL_PHONE)
        }
        PermissionRow("Contacts", "Search saved contacts when dialing", p.contacts) {
            requestRuntimeSafely(Manifest.permission.READ_CONTACTS)
        }
        PermissionRow("Camera (Flashlight)", "Hardware torch control", p.camera) {
            requestRuntimeSafely(Manifest.permission.CAMERA)
        }

        SectionLabel("Advanced System Access")
        PermissionRow("Overlay Over Apps", "Floating summon orb above other apps", p.overlay) {
            SystemAccessHelper.openOverlaySettings(context, onShowToast)
        }
        PermissionRow("Battery Optimization Bypass", "Keep voice readiness active reliably", p.batteryUnrestricted) {
            SystemAccessHelper.openBatteryOptimizationSettings(context, onShowToast)
        }
        PermissionRow("Accessibility Engine", "Quick home, back, shade, and lock actions", p.accessibility) {
            SystemAccessHelper.openAccessibilitySettings(context, onShowToast)
        }
        Text(
            text = "Tip: Turn off 'Accessibility shortcut' in Android Settings to hide the system button—use RUAK's Floating Core Orb instead.",
            fontFamily = Exo2Font,
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
            color = palette.textSecondary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        PermissionRow("Notification Access", "Read incoming alert summaries", p.notificationAccess) {
            SystemAccessHelper.openNotificationListenerSettings(context, onShowToast)
        }
        PermissionRow(
            "Device Administrator",
            "Enables instant voice/tap screen locking and system security controls.",
            p.deviceAdmin
        ) {
            launchDeviceAdminSafely()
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
    onBackHome: () -> Unit,
    onOpenDrawer: () -> Unit,
    onToggleBgService: () -> Unit,
    onToggleWakeWord: () -> Unit,
    onToggleLockScreen: () -> Unit,
    onToggleOverlay: () -> Unit,
    onToggleAutoBoot: () -> Unit,
    onToggleKeepAwake: () -> Unit
) {
    val s = state.settings
    val palette = akPalette()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DrawerRouteTopBar(
            title = "BACKGROUND & OVERLAY",
            onBackHome = onBackHome,
            onOpenDrawer = onOpenDrawer
        )

        ToggleCeramicRow(
            "Always-On Wake Word",
            "Oye RUAK • Oye AK • Oye Bro • Oye Sun Raha Hai",
            s.wakeWordEnabled,
            onToggleWakeWord
        )
        if (s.wakeWordEnabled) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .akGlassPanel(shape = AkShapes.Control, borderColor = palette.accent.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (state.isWakeWordReady) "WAKE READY • Listening passively" else "Grant Microphone access to activate wake word",
                    fontFamily = OxaniumFont,
                    fontSize = 11.5.sp,
                    color = if (state.isWakeWordReady) palette.accent else palette.warning
                )
            }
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
            "60dp Chrono-Core Orb with edge snap and long-press quick pill.",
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
internal fun DrawerRouteTopBar(
    title: String,
    onBackHome: () -> Unit,
    onOpenDrawer: () -> Unit
) {
    val palette = akPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            IconButton(onClick = onBackHome, modifier = Modifier.size(38.dp)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to Home", tint = palette.textPrimary)
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = title,
                fontFamily = OxaniumFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                letterSpacing = 1.8.sp,
                color = palette.textPrimary,
                maxLines = 1
            )
        }
        IconButton(onClick = onOpenDrawer, modifier = Modifier.size(38.dp)) {
            Icon(Icons.Outlined.Menu, contentDescription = "Open menu", tint = palette.textSecondary)
        }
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
