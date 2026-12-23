package com.aftabkhan.akcompanion.core.tasks

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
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
import com.aftabkhan.akcompanion.core.system.RoutineReminderReceiver
import com.aftabkhan.akcompanion.core.system.safeLaunchIntent
import java.net.URLEncoder
import java.util.Calendar
import java.util.Locale

class TaskExecutor(private val context: Context) {

    private var torchEnabled = false

    fun setAlarm(hour: Int, minute: Int, label: String = "RUAK Alarm"): String {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "RUAK Alarm" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return startSafe(intent, "Alarm set for %02d:%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59)))
    }

    fun setSystemTimer(seconds: Int, label: String = "RUAK Timer"): String {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceAtLeast(1))
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "RUAK Timer" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return startSafe(intent, "Timer started (${seconds}s)")
    }

    fun scheduleRoutineNotification(title: String, timeLabel: String, actionSummary: String): Boolean {
        val match = Regex("(\\d{1,2}):(\\d{2})").find(timeLabel) ?: return false
        val hour = match.groupValues[1].toIntOrNull() ?: return false
        val minute = match.groupValues[2].toIntOrNull() ?: return false
        if (hour !in 0..23 || minute !in 0..59) return false

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }

        return runCatching {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
            val reqCode = (title.hashCode() and 0x7FFF)
            val intent = Intent(context, RoutineReminderReceiver::class.java).apply {
                putExtra(RoutineReminderReceiver.EXTRA_TITLE, title)
                putExtra(RoutineReminderReceiver.EXTRA_SUMMARY, actionSummary.ifBlank { "Scheduled for $timeLabel" })
                putExtra(RoutineReminderReceiver.EXTRA_ID, reqCode)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
            true
        }.getOrDefault(false)
    }

    fun searchContacts(query: String): List<ContactEntry> {
        val granted = runCatching {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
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

    fun resolvePhoneNumber(recipient: String): String {
        val raw = recipient.trim()
        if (raw.isEmpty()) return ""
        val digits = raw.filter { it.isDigit() }
        if (digits.length >= 6 && raw.count { it.isLetter() } == 0) return raw
        return searchContacts(raw).firstOrNull()?.number ?: raw
    }

    fun callOrDial(input: String, directCall: Boolean = true): String {
        val raw = input.trim()
        if (raw.isEmpty()) return "Enter a name or phone number."
        val resolved = resolvePhoneNumber(raw)

        val canDirectCall = directCall && runCatching {
            ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

        val primary = Intent(if (canDirectCall) Intent.ACTION_CALL else Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:${Uri.encode(resolved)}")
        }
        val fallback = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:${Uri.encode(resolved)}")
        }
        val label = if (canDirectCall) "Calling $resolved" else "Dialer opened for $resolved"
        return if (safeLaunchIntent(context, primary, fallback)) label else "Dialer unavailable."
    }

    fun dialOrLookup(input: String): String = callOrDial(input, directCall = false)

    fun setTorch(enabled: Boolean): Pair<Boolean, String> {
        val cm = runCatching { context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager }.getOrNull()
            ?: return false to "Flashlight unavailable."
        return runCatching {
            val camId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false to "No flash hardware found."
            cm.setTorchMode(camId, enabled)
            torchEnabled = enabled
            enabled to if (enabled) "Flashlight ON" else "Flashlight OFF"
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
        val raw = nameOrPkg.trim()
        val q = raw.lowercase(Locale.ROOT)
        val aliasKeywords = APP_NICKNAMES[q] ?: listOf(q)
        val pm = context.packageManager

        pm.getLaunchIntentForPackage(raw)?.let { direct ->
            return startSafe(direct, "Opened $raw")
        }

        val apps = getPopularInstalledApps()
        val match = apps.firstOrNull { app ->
            val lbl = app.label.lowercase(Locale.ROOT)
            val pkg = app.packageName.lowercase(Locale.ROOT)
            aliasKeywords.any { kw -> lbl == kw || lbl.contains(kw) || pkg.contains(kw) }
        } ?: return "App not found: $raw"

        val intent = pm.getLaunchIntentForPackage(match.packageName)
            ?: return "Could not open ${match.label}"
        return startSafe(intent, "Opened ${match.label}")
    }

    fun isNetworkConnected(): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }.getOrDefault(false)

    fun readTelemetry(): DeviceTelemetry {
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 0

        val am = runCatching { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull()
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

    fun adjustVolume(streamName: String, levelPercent: Int?, direction: String): Int {
        val stream = if (streamName.equals("RING", ignoreCase = true)) AudioManager.STREAM_RING else AudioManager.STREAM_MUSIC
        if (levelPercent != null) return setStreamVolume(stream, levelPercent)
        val am = runCatching { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull() ?: return 0
        val cur = am.getStreamVolume(stream)
        val max = am.getStreamMaxVolume(stream).coerceAtLeast(1)
        val currentPct = (cur * 100) / max
        val nextPct = when (direction.uppercase(Locale.ROOT)) {
            "UP" -> (currentPct + 18).coerceAtMost(100)
            "DOWN" -> (currentPct - 18).coerceAtLeast(0)
            "MUTE", "SILENT" -> 0
            "MAX", "FULL" -> 100
            else -> currentPct
        }
        return setStreamVolume(stream, nextPct)
    }

    private fun setStreamVolume(stream: Int, percent: Int): Int {
        val am = runCatching { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull() ?: return 0
        val max = am.getStreamMaxVolume(stream).coerceAtLeast(1)
        val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt()
        runCatching { am.setStreamVolume(stream, target, 0) }
        return (target * 100) / max
    }

    fun openSettingsPanel(kind: String): String {
        val k = kind.trim().lowercase(Locale.ROOT)
        val primary = when (k) {
            "wifi", "wi-fi" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent(Settings.Panel.ACTION_WIFI)
            } else Intent(Settings.ACTION_WIFI_SETTINGS)
            "bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            "display" -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
            "sound" -> Intent(Settings.ACTION_SOUND_SETTINGS)
            "power", "battery" -> Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            else -> Intent(Settings.ACTION_SETTINGS)
        }
        val fallback = when (k) {
            "wifi", "wi-fi" -> Intent(Settings.ACTION_WIFI_SETTINGS)
            else -> Intent(Settings.ACTION_SETTINGS)
        }
        return if (safeLaunchIntent(context, primary, fallback, Intent(Settings.ACTION_SETTINGS))) {
            "Opened ${k.replaceFirstChar { it.uppercase() }} settings"
        } else {
            "Settings unavailable."
        }
    }

    fun openWebSearch(queryOrUrl: String): String {
        val q = queryOrUrl.trim()
        if (q.isEmpty()) return "Enter a search query or URL."
        val targetUrl = if (q.startsWith("http://") || q.startsWith("https://")) q
        else "https://www.google.com/search?q=${URLEncoder.encode(q, Charsets.UTF_8.name())}"
        return startSafe(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)), "Opened browser")
    }

    fun openWhatsAppDraft(recipient: String, message: String): String {
        val resolved = resolvePhoneNumber(recipient)
        val digits = resolved.filter { it.isDigit() }
        val encoded = URLEncoder.encode(message.trim(), Charsets.UTF_8.name())
        val uri = if (digits.length >= 6) Uri.parse("https://wa.me/$digits?text=$encoded")
        else Uri.parse("https://api.whatsapp.com/send?text=$encoded")
        val primary = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.whatsapp")
        }
        val fallback = Intent(Intent.ACTION_VIEW, uri)
        return if (safeLaunchIntent(context, primary, fallback)) "WhatsApp draft opened" else "WhatsApp unavailable."
    }

    fun openSmsDraft(recipient: String, message: String): String {
        val resolved = resolvePhoneNumber(recipient)
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(resolved)}")).apply {
            putExtra("sms_body", message.trim())
        }
        return startSafe(intent, "SMS draft opened")
    }

    private fun startSafe(intent: Intent, successMessage: String): String {
        return if (safeLaunchIntent(context, intent)) successMessage else "Action unavailable."
    }

    companion object {
        private val APP_NICKNAMES = mapOf(
            "wa" to listOf("whatsapp"),
            "whatsapp" to listOf("whatsapp"),
            "yt" to listOf("youtube"),
            "youtube" to listOf("youtube"),
            "insta" to listOf("instagram"),
            "ig" to listOf("instagram"),
            "instagram" to listOf("instagram"),
            "chrome" to listOf("chrome"),
            "browser" to listOf("chrome", "browser"),
            "camera" to listOf("camera"),
            "gallery" to listOf("gallery", "photos"),
            "photos" to listOf("photos", "gallery"),
            "spotify" to listOf("spotify"),
            "settings" to listOf("settings"),
            "maps" to listOf("maps")
        )
    }
}
