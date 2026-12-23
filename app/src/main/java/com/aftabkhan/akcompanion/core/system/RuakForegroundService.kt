package com.aftabkhan.akcompanion.core.system

import android.Manifest
import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.aftabkhan.akcompanion.MainActivity
import com.aftabkhan.akcompanion.R
import com.aftabkhan.akcompanion.core.model.VoiceState
import com.aftabkhan.akcompanion.core.voice.RuakWakeWordEngine

class RuakForegroundService : Service() {

    private var wakeEngine: RuakWakeWordEngine? = null
    private var wakeWordEnabled = false

    override fun onCreate() {
        super.onCreate()
        runCatching { createNotificationChannel() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                wakeEngine?.stop()
                runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_ENABLE_WAKE -> wakeWordEnabled = true
            ACTION_DISABLE_WAKE -> {
                wakeWordEnabled = false
                wakeEngine?.stop()
            }
        }

        val hasMic = runCatching {
            ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (wakeWordEnabled && hasMic) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            }
        } else 0

        val notification = buildNotification(wakeWordEnabled && hasMic)
        val started = try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
            true
        } catch (_: SecurityException) {
            // Fall back to specialUse only if OEM blocks microphone FGS type
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                runCatching {
                    ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                    true
                }.getOrDefault(false)
            } else false
        } catch (_: Exception) {
            false
        }

        if (!started) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (wakeWordEnabled && hasMic) {
            ensureWakeEngine().start()
        } else {
            wakeEngine?.stop()
        }
        return START_STICKY
    }

    private fun ensureWakeEngine(): RuakWakeWordEngine {
        return wakeEngine ?: RuakWakeWordEngine(this) { match ->
            acquireBriefWakeLock()
            RuakRuntimeBus.setOrbState(VoiceState.LISTENING)
            RuakRuntimeBus.emitWake(match.phraseMatched, match.commandAfterWake)

            if (!RuakRuntimeBus.appInForeground.value) {
                val launch = Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(EXTRA_WAKE_TRIGGERED, true)
                    if (!match.commandAfterWake.isNullOrBlank()) {
                        putExtra(EXTRA_WAKE_COMMAND, match.commandAfterWake)
                    }
                }
                runCatching { startActivity(launch) }
            }
        }.also { wakeEngine = it }
    }

    private fun acquireBriefWakeLock() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            @Suppress("DEPRECATION")
            val wl = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "ruak:wake_trigger"
            )
            wl.setReferenceCounted(false)
            wl.acquire(3500L)
        }
    }

    override fun onDestroy() {
        wakeEngine?.stop()
        wakeEngine = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "RUAK Active Status",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps RUAK ready in the background"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(wakeActive: Boolean): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = if (wakeActive) "Wake Ready • Oye RUAK / Oye AK / Oye Bro" else "Tap to summon"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_ruak_notif)
            .setContentTitle(if (wakeActive) "RUAK Wake Ready" else "RUAK Active")
            .setContentText(text)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setColor(0xFFE2B46E.toInt())
            .setContentIntent(pending)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "ruak_active_channel"
        private const val NOTIFICATION_ID = 2050
        private const val ACTION_STOP = "com.aftabkhan.akcompanion.action.STOP_FGS"
        private const val ACTION_ENABLE_WAKE = "com.aftabkhan.akcompanion.action.ENABLE_WAKE"
        private const val ACTION_DISABLE_WAKE = "com.aftabkhan.akcompanion.action.DISABLE_WAKE"
        const val EXTRA_WAKE_TRIGGERED = "ruak_extra_wake_triggered"
        const val EXTRA_WAKE_COMMAND = "ruak_extra_wake_command"

        fun start(context: Context, enableWakeWord: Boolean = false): Boolean {
            val intent = Intent(context, RuakForegroundService::class.java).apply {
                action = if (enableWakeWord) ACTION_ENABLE_WAKE else ACTION_DISABLE_WAKE
            }
            return try {
                ContextCompat.startForegroundService(context.applicationContext, intent)
                true
            } catch (e: Exception) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                    false
                } else {
                    false
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.applicationContext.stopService(Intent(context, RuakForegroundService::class.java))
            }
        }
    }
}
