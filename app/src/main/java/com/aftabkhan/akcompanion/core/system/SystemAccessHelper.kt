package com.aftabkhan.akcompanion.core.system

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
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

/**
 * Safely walks the ContextWrapper chain to unwrap the hosting Activity (never throws ClassCastException).
 */
fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

/**
 * Bulletproof Intent launcher tailored for Xiaomi/MIUI and Android 9-15 OEM quirks.
 * Automatically tries fallbackIntent(s) on ActivityNotFoundException / SecurityException / IllegalStateException.
 */
fun safeLaunchIntent(
    context: Context,
    primaryIntent: Intent,
    fallbackIntent: Intent? = null,
    secondaryFallbackIntent: Intent? = null,
    onUnavailable: (String) -> Unit = {}
): Boolean {
    val activity = context.findActivity()
    val candidates = listOfNotNull(primaryIntent, fallbackIntent, secondaryFallbackIntent)
    for (candidate in candidates) {
        val launched = try {
            val intentToRun = Intent(candidate)
            if (activity != null && !activity.isFinishing && !activity.isDestroyed) {
                activity.startActivity(intentToRun)
            } else {
                intentToRun.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.applicationContext.startActivity(intentToRun)
            }
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalStateException) {
            false
        } catch (_: Exception) {
            false
        }
        if (launched) return true
    }
    onUnavailable("Unable to open this setting on your device. Please grant it manually in Settings.")
    return false
}

object SystemAccessHelper {

    private const val PREF_PERM_ASKED = "ruak_perm_rationale_prefs"

    fun wasPermissionRequested(context: Context, permission: String): Boolean =
        runCatching {
            context.getSharedPreferences(PREF_PERM_ASKED, Context.MODE_PRIVATE)
                .getBoolean(permission, false)
        }.getOrDefault(false)

    fun markPermissionRequested(context: Context, permission: String) {
        runCatching {
            context.getSharedPreferences(PREF_PERM_ASKED, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(permission, true)
                .apply()
        }
    }

    fun snapshot(context: Context): PermissionsSnapshot {
        val pm = runCatching { context.getSystemService(Context.POWER_SERVICE) as? PowerManager }.getOrNull()
        val dpm = runCatching { context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager }.getOrNull()
        val adminComp = ComponentName(context, RuakDeviceAdminReceiver::class.java)

        val enabledListeners = runCatching {
            Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
        }.getOrDefault("")
        val hasNotifAccess = RuakNotificationListenerService.connected ||
            enabledListeners.contains(context.packageName)

        val enabledA11y = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        }.getOrDefault("")
        val hasA11y = RuakAccessibilityService.isConnected() ||
            enabledA11y.contains(context.packageName)

        val notifPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isGranted(context, Manifest.permission.POST_NOTIFICATIONS)
        } else true

        val overlayGranted = runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
        val batteryIgnored = runCatching { pm?.isIgnoringBatteryOptimizations(context.packageName) == true }.getOrDefault(false)
        val adminActive = runCatching { dpm?.isAdminActive(adminComp) == true }.getOrDefault(false)

        return PermissionsSnapshot(
            microphone = isGranted(context, Manifest.permission.RECORD_AUDIO),
            notifications = notifPerm,
            phone = isGranted(context, Manifest.permission.CALL_PHONE),
            contacts = isGranted(context, Manifest.permission.READ_CONTACTS),
            camera = isGranted(context, Manifest.permission.CAMERA),
            overlay = overlayGranted,
            batteryUnrestricted = batteryIgnored,
            accessibility = hasA11y,
            notificationAccess = hasNotifAccess,
            deviceAdmin = adminActive
        )
    }

    private fun isGranted(context: Context, permission: String): Boolean =
        runCatching {
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

    private fun pkgUri(context: Context): Uri =
        Uri.fromParts("package", context.packageName, null)

    fun appDetailsIntent(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri(context))

    fun openOverlaySettings(context: Context, onUnavailable: (String) -> Unit = {}) {
        safeLaunchIntent(
            context = context,
            primaryIntent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkgUri(context)),
            fallbackIntent = appDetailsIntent(context),
            secondaryFallbackIntent = Intent(Settings.ACTION_SETTINGS),
            onUnavailable = onUnavailable
        )
    }

    @SuppressLint("BatteryLife")
    fun openBatteryOptimizationSettings(context: Context, onUnavailable: (String) -> Unit = {}) {
        safeLaunchIntent(
            context = context,
            primaryIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkgUri(context)),
            fallbackIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            secondaryFallbackIntent = appDetailsIntent(context),
            onUnavailable = onUnavailable
        )
    }

    fun openAccessibilitySettings(context: Context, onUnavailable: (String) -> Unit = {}) {
        safeLaunchIntent(
            context = context,
            primaryIntent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            fallbackIntent = Intent(Settings.ACTION_SETTINGS),
            onUnavailable = onUnavailable
        )
    }

    fun openNotificationListenerSettings(context: Context, onUnavailable: (String) -> Unit = {}) {
        safeLaunchIntent(
            context = context,
            primaryIntent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
            fallbackIntent = Intent(Settings.ACTION_SETTINGS),
            onUnavailable = onUnavailable
        )
    }

    fun openNotificationSettings(context: Context, onUnavailable: (String) -> Unit = {}) {
        val primary = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            appDetailsIntent(context)
        }
        safeLaunchIntent(
            context = context,
            primaryIntent = primary,
            fallbackIntent = appDetailsIntent(context),
            secondaryFallbackIntent = Intent(Settings.ACTION_SETTINGS),
            onUnavailable = onUnavailable
        )
    }

    fun buildDeviceAdminIntent(context: Context): Intent {
        val comp = ComponentName(context, RuakDeviceAdminReceiver::class.java)
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, comp)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Enables instant voice/tap screen locking and system security controls."
            )
        }
    }

    fun openDeviceAdminFallback(context: Context, onUnavailable: (String) -> Unit = {}) {
        safeLaunchIntent(
            context = context,
            primaryIntent = Intent(Settings.ACTION_SECURITY_SETTINGS),
            fallbackIntent = Intent(Settings.ACTION_SETTINGS),
            onUnavailable = onUnavailable
        )
    }

    fun openAppSettings(context: Context, onUnavailable: (String) -> Unit = {}) {
        safeLaunchIntent(
            context = context,
            primaryIntent = appDetailsIntent(context),
            fallbackIntent = Intent(Settings.ACTION_SETTINGS),
            onUnavailable = onUnavailable
        )
    }

    fun lockScreenNow(context: Context): String {
        val dpm = runCatching { context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager }.getOrNull()
        val comp = ComponentName(context, RuakDeviceAdminReceiver::class.java)
        val lockedByAdmin = runCatching {
            if (dpm?.isAdminActive(comp) == true) {
                dpm.lockNow()
                true
            } else false
        }.getOrDefault(false)
        if (lockedByAdmin) return "Screen locked."

        val lockedByA11y = runCatching { RuakAccessibilityService.instance?.lockScreen() == true }.getOrDefault(false)
        if (lockedByA11y) return "Screen locked."

        return "Enable Screen Lock access in Permissions first."
    }

    fun requestUnlockIfNeeded(activity: Activity, onUnlocked: () -> Unit = {}) {
        runCatching {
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
    }
}
