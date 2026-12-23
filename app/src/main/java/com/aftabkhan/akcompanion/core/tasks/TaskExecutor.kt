package com.aftabkhan.akcompanion.core.tasks

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.aftabkhan.akcompanion.core.model.ContactEntry
import com.aftabkhan.akcompanion.core.model.DeviceTelemetry
import com.aftabkhan.akcompanion.core.model.LaunchableApp
import java.net.URLEncoder
import java.util.Locale

class TaskExecutor(private val context: Context) {

    private var torchEnabled = false

    fun setAlarm(hour: Int, minute: Int, label: String = "RUAK Alarm"): String {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent, "Alarm set for %02d:%02d".format(hour, minute))
    }

    fun setSystemTimer(seconds: Int, label: String = "RUAK Timer"): String {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceAtLeast(1))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent, "Timer started (${seconds}s)")
    }

    fun searchContacts(query: String): List<ContactEntry> {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return emptyList()

        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val q = query.trim()
        val selection = if (q.isNotEmpty()) {
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
        } else null
        val args = if (q.isNotEmpty()) arrayOf("%$q%", "%$q%") else null

        val list = mutableListOf<ContactEntry>()
        runCatching {
            context.contentResolver.query(
                uri,
                projection,
                selection,
                args,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { c ->
                while (c.moveToNext() && list.size < 40) {
                    val name = c.getString(0).orEmpty()
                    val num = c.getString(1).orEmpty()
                    if (name.isNotBlank() && num.isNotBlank()) list.add(ContactEntry(name, num))
                }
            }
        }
        return list.distinctBy { "${it.name}|${it.number.filter(Char::isDigit)}" }
    }

    fun callOrDial(input: String, directCall: Boolean = true): String {
        val raw = input.trim()
        if (raw.isEmpty()) return "Enter a name or phone number."
        val isPhone = raw.any { it.isDigit() }
        val resolved = if (isPhone) raw else searchContacts(raw).firstOrNull()?.number ?: raw

        val canDirectCall = directCall && ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        val intent = Intent(if (canDirectCall) Intent.ACTION_CALL else Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:${Uri.encode(resolved)}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val label = if (canDirectCall) "Calling $resolved" else "Dialer opened for $resolved"
        return startSafe(intent, label)
    }

    fun dialOrLookup(input: String): String = callOrDial(input, directCall = false)

    fun setTorch(enabled: Boolean): Pair<Boolean, String> {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return false to "Flashlight unavailable."
        return runCatching {
            val camId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false to "No flash hardware found."
            cm.setTorchMode(camId, enabled)
            torchEnabled = enabled
            enabled to if (enabled) "Flashlight on." else "Flashlight off."
        }.getOrElse {
            torchEnabled to "Could not toggle flashlight."
        }
    }

    fun isTorchEnabled(): Boolean = torchEnabled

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

        pm.getLaunchIntentForPackage(nameOrPkg.trim())?.let { direct ->
            direct.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return startSafe(direct, "Opened ${nameOrPkg.trim()}")
        }

        val match = getPopularInstalledApps().firstOrNull {
            it.label.lowercase(Locale.ROOT).contains(q) || it.packageName.lowercase(Locale.ROOT).contains(q)
        } ?: return "App not found: $nameOrPkg"

        val intent = pm.getLaunchIntentForPackage(match.packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return "Could not open ${match.label}"
        return startSafe(intent, "Opened ${match.label}")
    }

    fun isNetworkConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun readTelemetry(): DeviceTelemetry {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 0

        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val mediaCur = am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        val mediaMax = am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 1
        val ringCur = am?.getStreamVolume(AudioManager.STREAM_RING) ?: 0
        val ringMax = am?.getStreamMaxVolume(AudioManager.STREAM_RING)?.coerceAtLeast(1) ?: 1
        return DeviceTelemetry(
            batteryPercent = pct,
            isCharging = charging,
            mediaVolumePercent = (mediaCur * 100) / mediaMax,
            ringVolumePercent = (ringCur * 100) / ringMax,
            isOnline = isNetworkConnected()
        )
    }

    fun setMediaVolumePercent(percent: Int): Int = setStreamVolume(AudioManager.STREAM_MUSIC, percent)

    fun setRingVolumePercent(percent: Int): Int = setStreamVolume(AudioManager.STREAM_RING, percent)

    private fun setStreamVolume(stream: Int, percent: Int): Int {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 0
        val max = am.getStreamMaxVolume(stream).coerceAtLeast(1)
        val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt()
        runCatching { am.setStreamVolume(stream, target, 0) }
        return (target * 100) / max
    }

    fun openSettingsPanel(kind: String): String {
        val intent = when (kind) {
            "wifi" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent(Settings.Panel.ACTION_WIFI)
            } else Intent(Settings.ACTION_WIFI_SETTINGS)
            "bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            "display" -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
            "sound" -> Intent(Settings.ACTION_SOUND_SETTINGS)
            "power" -> Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            else -> Intent(Settings.ACTION_SETTINGS)
        }.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        return startSafe(intent, "Opened $kind settings")
    }

    fun openWebSearch(queryOrUrl: String): String {
        val q = queryOrUrl.trim()
        if (q.isEmpty()) return "Enter a search query or URL."
        val targetUrl = if (q.startsWith("http://") || q.startsWith("https://")) q
        else "https://www.google.com/search?q=${URLEncoder.encode(q, Charsets.UTF_8.name())}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent, "Opened browser")
    }

    fun openWhatsAppDraft(phone: String, message: String): String {
        val digits = phone.filter { it.isDigit() }
        val encoded = URLEncoder.encode(message.trim(), Charsets.UTF_8.name())
        val uri = if (digits.isNotEmpty()) Uri.parse("https://wa.me/$digits?text=$encoded")
        else Uri.parse("https://api.whatsapp.com/send?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent, "WhatsApp draft opened")
    }

    fun openSmsDraft(phone: String, message: String): String {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phone.trim())}")).apply {
            putExtra("sms_body", message.trim())
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent, "SMS draft opened")
    }

    private fun startSafe(intent: Intent, successMessage: String): String {
        return runCatching {
            context.startActivity(intent)
            successMessage
        }.getOrElse {
            "Action unavailable."
        }
    }
}
