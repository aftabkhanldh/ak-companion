package com.aftabkhan.akcompanion.core.system

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat

data class PermissionsSnapshot(
    val microphone: Boolean = false,
    val notifications: Boolean = false,
    val phone: Boolean = false,
    val contacts: Boolean = false,
    val camera: Boolean = false,
    val overlay: Boolean = false,
    val batteryUnrestricted: Boolean = false,
    val accessibility: Boolean = false,
    val notificationAccess: Boolean = false,
    val deviceAdmin: Boolean = false
)

object SystemAccessHelper {

    fun snapshot(context: Context): PermissionsSnapshot {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val adminComp = ComponentName(context, RuakDeviceAdminReceiver::class.java)

        val enabledListeners = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        val hasNotifAccess = RuakNotificationListenerService.connected ||
            enabledListeners.contains(context.packageName)

        val enabledA11y = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        val hasA11y = RuakAccessibilityService.isConnected() ||
            enabledA11y.contains(context.packageName)

        val notifPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isGranted(context, Manifest.permission.POST_NOTIFICATIONS)
        } else true

        return PermissionsSnapshot(
            microphone = isGranted(context, Manifest.permission.RECORD_AUDIO),
            notifications = notifPerm,
            phone = isGranted(context, Manifest.permission.CALL_PHONE),
            contacts = isGranted(context, Manifest.permission.READ_CONTACTS),
            camera = isGranted(context, Manifest.permission.CAMERA),
            overlay = Settings.canDrawOverlays(context),
            batteryUnrestricted = pm?.isIgnoringBatteryOptimizations(context.packageName) == true,
            accessibility = hasA11y,
            notificationAccess = hasNotifAccess,
            deviceAdmin = dpm?.isAdminActive(adminComp) == true
        )
    }

    private fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun openOverlaySettings(context: Context) {
        launchSafe(
            context,
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
        )
    }

    @SuppressLint("BatteryLife")
    fun openBatteryOptimizationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        val ok = launchSafe(context, intent)
        if (!ok) launchSafe(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }

    fun openAccessibilitySettings(context: Context) {
        launchSafe(context, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    fun openNotificationListenerSettings(context: Context) {
        launchSafe(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    fun openDeviceAdminActivation(context: Context) {
        val comp = ComponentName(context, RuakDeviceAdminReceiver::class.java)
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, comp)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Enables instant voice/tap screen locking and system security controls."
            )
        }
        launchSafe(context, intent)
    }

    fun openAppSettings(context: Context) {
        launchSafe(
            context,
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        )
    }

    fun lockScreenNow(context: Context): String {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val comp = ComponentName(context, RuakDeviceAdminReceiver::class.java)
        if (dpm?.isAdminActive(comp) == true) {
            dpm.lockNow()
            return "Screen locked."
        }
        if (RuakAccessibilityService.instance?.lockScreen() == true) {
            return "Screen locked."
        }
        return "Enable Screen Lock access in Permissions first."
    }

    fun requestUnlockIfNeeded(activity: Activity, onUnlocked: () -> Unit = {}) {
        val km = activity.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return
        if (!km.isKeyguardLocked) {
            onUnlocked()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            km.requestDismissKeyguard(
                activity,
                object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() {
                        onUnlocked()
                    }
                }
            )
        }
    }

    private fun launchSafe(context: Context, intent: Intent): Boolean {
        return runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
