package com.gdtracker.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.gdtracker.app.data.gamification.GamificationEngine
import com.gdtracker.app.data.local.datastore.UserPreferencesRepository
import com.gdtracker.app.data.local.db.AppDatabase
import com.gdtracker.app.data.system.InstalledAppsRepository
import com.gdtracker.app.data.system.UsageStatsHelper
import com.gdtracker.app.overlay.OverlayController

class GDTrackerApp : Application() {

    lateinit var database: AppDatabase
        private set
    lateinit var prefsRepository: UserPreferencesRepository
        private set
    lateinit var installedAppsRepository: InstalledAppsRepository
        private set
    lateinit var usageStatsHelper: UsageStatsHelper
        private set
    lateinit var gamificationEngine: GamificationEngine
        private set
    lateinit var overlayController: OverlayController
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        prefsRepository = UserPreferencesRepository(this)
        installedAppsRepository = InstalledAppsRepository(this)
        usageStatsHelper = UsageStatsHelper(this)
        gamificationEngine = GamificationEngine(
            restrictedAppDao = database.restrictedAppDao(),
            dailyUsageStatDao = database.dailyUsageStatDao(),
            prefsRepo = prefsRepository
        )
        overlayController = OverlayController(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val monitoringChannel = NotificationChannel(
            CHANNEL_MONITORING,
            "Focus Monitoring Service",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Persistent low-priority indicator while GD Tracker monitors active apps"
            setShowBadge(false)
        }

        val alertsChannel = NotificationChannel(
            CHANNEL_ALERTS,
            "Time & Milestone Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "50% and 90% usage alerts and focus reminders"
        }

        nm.createNotificationChannel(monitoringChannel)
        nm.createNotificationChannel(alertsChannel)
    }

    companion object {
        const val CHANNEL_MONITORING = "gd_monitoring_channel"
        const val CHANNEL_ALERTS = "gd_alerts_channel"
    }
}
