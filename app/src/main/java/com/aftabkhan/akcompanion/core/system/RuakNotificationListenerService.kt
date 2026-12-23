package com.aftabkhan.akcompanion.core.system

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class RuakNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        connected = true
    }

    override fun onListenerDisconnected() {
        connected = false
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val extras = sbn?.notification?.extras ?: return
        val title = extras.getString("android.title").orEmpty()
        val text = extras.getCharSequence("android.text")?.toString().orEmpty()
        if (title.isNotBlank() || text.isNotBlank()) {
            latestSummary = listOf(title, text).filter { it.isNotBlank() }.joinToString(": ")
        }
    }

    companion object {
        @Volatile
        var connected: Boolean = false
            private set

        @Volatile
        var latestSummary: String = ""
            private set
    }
}
