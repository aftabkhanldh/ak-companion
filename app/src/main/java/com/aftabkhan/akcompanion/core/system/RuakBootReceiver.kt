package com.aftabkhan.akcompanion.core.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aftabkhan.akcompanion.core.data.prefs.AkPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class RuakBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_LOCKED_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val prefs = AkPreferences(context).settingsFlow.first()
                if (prefs.autoStartOnBoot) {
                    RuakForegroundService.start(context)
                }
            }
            pendingResult.finish()
        }
    }
}
