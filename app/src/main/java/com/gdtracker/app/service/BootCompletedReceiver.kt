package com.gdtracker.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gdtracker.app.GDTrackerApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val app = context.applicationContext as GDTrackerApp
                    val prefs = app.prefsRepository.getSnapshot()
                    if (prefs.isMonitoringEnabled || prefs.isStrictFocusActive()) {
                        MonitoringService.start(context.applicationContext)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
