package com.aftabkhan.akcompanion.core.tasks

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.aftabkhan.akcompanion.core.model.DeviceTelemetry
import com.aftabkhan.akcompanion.core.model.LaunchableApp
import java.net.URLEncoder
import java.util.Locale

class TaskExecutor(private val context: Context) {

    private var torchEnabled = false

    /* 1. Alarm & System Timer */
    fun setAlarm(hour: Int, minute: Int, label: String = "AK Alarm"): String {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent, "Alarm intent sent for %02d:%02d".format(hour, minute))
    }

    fun setSystemTimer(seconds: Int, label: String = "AK Timer"): String {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceAtLeast(1))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent, "System timer started (${seconds}s)")
    }

    /* 2. Direct Call / Dialer (+ Contact name lookup when READ_CONTACTS granted) */
    fun dialOrLookup(input: String): String {
        val raw = input.trim()
        if (raw.isEmpty()) return "Number ya naam daalo."
        val isPhone = raw.any { it.isDigit() }
        val resolved = if (isPhone) raw else lookupContactNumber(raw) ?: raw
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:${Uri.encode(resolved)}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent, "Dialer opened: $resolved")
    }

    private fun lookupContactNumber(nameQuery: String): String? {
        val granted = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return null

        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        return runCatching {
            context.contentResolver.query(
                uri,
                projection,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$nameQuery%"),
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(1) else null
            }
        }.getOrNull()
    }

    /* 3. Flashlight / Torch Toggle via CameraManager */
    fun setTorch(enabled: Boolean): Pair<Boolean, String> {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return false to "CameraManager unavailable."
        return runCatching {
            val camId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false to "No flash unit detected."
            cm.setTorchMode(camId, enabled)
            torchEnabled = enabled
            enabled to if (enabled) "Torch ON." else "Torch OFF."
        }.getOrElse {
            torchEnabled to "Torch error: ${it.message}"
        }
    }

    fun isTorchEnabled(): Boolean = torchEnabled

    /* 4. Launch Any Installed App via PackageManager */
    fun getPopularInstalledApps(): List<LaunchableApp> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(mainIntent, 0)
            }
        }.getOrDefault(emptyList())

        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                LaunchableApp(
                    label = info.loadLabel(pm).toString(),
                    packageName = pkg
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.ROOT) }
    }

    fun launchApp(nameOrPkg: String): String {
        val q = nameOrPkg.trim().lowercase(Locale.ROOT)
        val pm = context.packageManager

        // Direct package match first
        pm.getLaunchIntentForPackage(nameOrPkg.trim())?.let { direct ->
            direct.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return startSafe(direct, "Launched ${nameOrPkg.trim()}")
        }

        // Lookup by friendly label
        val match = getPopularInstalledApps().firstOrNull {
            it.label.lowercase(Locale.ROOT).contains(q) || it.packageName.lowercase(Locale.ROOT).contains(q)
        } ?: return "Installed app nahi mila: $nameOrPkg"

        val intent = pm.getLaunchIntentForPackage(match.packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return "Could not open ${match.label}"
        return startSafe(intent, "Launched ${match.label}")
    }

    /* 6. System Telemetry & Quick Controls */
    fun readTelemetry(): DeviceTelemetry {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 0

        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val cur = am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        val max = am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 1
        return DeviceTelemetry(
            batteryPercent = pct,
            isCharging = charging,
            mediaVolumePercent = (cur * 100) / max
        )
    }

    fun setMediaVolumePercent(percent: Int): Int {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 0
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt()
        am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        return (target * 100) / max
    }

    fun openSettingsPanel(kind: String): String {
        val intent = when (kind) {
            "wifi" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent(Settings.Panel.ACTION_WIFI)
            } else Intent(Settings.ACTION_WIFI_SETTINGS)
            "bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            "display" -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
            "power" -> Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            else -> Intent(Settings.ACTION_SETTINGS)
        }.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        return startSafe(intent, "Opened $kind settings")
    }

    /* 7. Quick Web Search / URL Open */
    fun openWebSearch(queryOrUrl: String): String {
        val q = queryOrUrl.trim()
        if (q.isEmpty()) return "Query khali hai."
        val targetUrl = if (q.startsWith("http://") || q.startsWith("https://")) q
        else "https://www.google.com/search?q=${URLEncoder.encode(q, Charsets.UTF_8.name())}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent, "Opened browser: $q")
    }

    /* 8. WhatsApp / SMS Draft */
    fun openWhatsAppDraft(phone: String, message: String): String {
        val digits = phone.filter { it.isDigit() }
        val encoded = URLEncoder.encode(message.trim(), Charsets.UTF_8.name())
        val uri = if (digits.isNotEmpty()) Uri.parse("https://wa.me/$digits?text=$encoded")
        else Uri.parse("https://api.whatsapp.com/send?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent, "WhatsApp draft ready")
    }

    fun openSmsDraft(phone: String, message: String): String {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phone.trim())}")).apply {
            putExtra("sms_body", message.trim())
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent, "SMS draft ready")
    }

    private fun startSafe(intent: Intent, successMessage: String): String {
        return runCatching {
            context.startActivity(intent)
            successMessage
        }.getOrElse {
            "Action unavailable: ${it.message}"
        }
    }
}
