package com.aftabkhan.akcompanion.core.system

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.aftabkhan.akcompanion.MainActivity
import com.aftabkhan.akcompanion.R

class RoutineReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val title = intent?.getStringExtra(EXTRA_TITLE)?.ifBlank { "RUAK Reminder" } ?: "RUAK Reminder"
        val summary = intent?.getStringExtra(EXTRA_SUMMARY)?.ifBlank { "Scheduled routine is due." } ?: "Scheduled routine is due."
        val notifId = intent?.getIntExtra(EXTRA_ID, (System.currentTimeMillis() and 0x7FFF).toInt()) ?: 4010

        runCatching {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "RUAK Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Scheduled routine and task reminders"
                }
                nm.createNotificationChannel(channel)
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pi = PendingIntent.getActivity(
                context,
                notifId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_ruak_notif)
                .setContentTitle(title)
                .setContentText(summary)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setColor(0xFFE2B46E.toInt())
                .setContentIntent(pi)
                .build()

            nm.notify(notifId, notification)
        }
    }

    companion object {
        const val CHANNEL_ID = "ruak_reminders_channel"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_SUMMARY = "extra_summary"
        const val EXTRA_ID = "extra_id"
    }
}
