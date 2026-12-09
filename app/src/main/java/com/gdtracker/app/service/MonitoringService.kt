package com.gdtracker.app.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.gdtracker.app.GDTrackerApp
import com.gdtracker.app.MainActivity
import com.gdtracker.app.R
import com.gdtracker.app.data.local.db.DailyUsageStatEntity
import com.gdtracker.app.data.local.db.RestrictedAppEntity
import com.gdtracker.app.data.system.PermissionHelper
import com.gdtracker.app.overlay.FloatingPillPayload
import com.gdtracker.app.overlay.HardBlockPayload
import com.gdtracker.app.overlay.PillTone
import com.gdtracker.app.overlay.formatDurationShort
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

class MonitoringService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var pollingJob: Job? = null

    private var lastForegroundPkg: String? = null
    private val breathingClearedSession = HashSet<String>()
    private val lastBlockedRecordedPkg = mutableMapOf<String, Long>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        promoteToForeground("Active • Protecting your focus")
        startMonitoringLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                (application as GDTrackerApp).overlayController.dismissAll()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_REFRESH -> {
                promoteToForeground("Active • Monitoring rules updated")
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        pollingJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun promoteToForeground(statusText: String) {
        val notification = buildForegroundNotification(statusText)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID_FOREGROUND,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID_FOREGROUND, notification)
        }
    }

    private fun buildForegroundNotification(statusText: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, GDTrackerApp.CHANNEL_MONITORING)
            .setSmallIcon(R.drawable.ic_notification_gd)
            .setContentTitle("GD Tracker Focus Shield")
            .setContentText(statusText)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun startMonitoringLoop() {
        if (pollingJob?.isActive == true) return
        pollingJob = serviceScope.launch {
            while (isActive) {
                runCatching { evaluateUsageCycle() }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private suspend fun evaluateUsageCycle() {
        val app = application as GDTrackerApp
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!powerManager.isInteractive) {
            // Save battery while screen is off
            return
        }

        val prefs = app.prefsRepository.getSnapshot()
        val nowMillis = System.currentTimeMillis()
        val strictFocusActive = prefs.isStrictFocusActive(nowMillis)

        if (!prefs.isMonitoringEnabled && !strictFocusActive) {
            app.overlayController.dismissBlockingOverlay()
            return
        }

        val snapshot = app.usageStatsHelper.captureTodaySnapshot(nowMillis)
        app.gamificationEngine.evaluateDayRolloverIfNeeded(snapshot.dateString)

        val restrictedDao = app.database.restrictedAppDao()
        val scheduleDao = app.database.scheduleWindowDao()
        val statsDao = app.database.dailyUsageStatDao()

        val trackedApps = restrictedDao.getAll()
        if (trackedApps.isEmpty()) return

        val enabledSchedules = scheduleDao.getEnabled()
        val calendar = Calendar.getInstance().apply { timeInMillis = nowMillis }

        // Update all tracked apps' usage snapshot & daily stats
        for (rule in trackedApps) {
            val used = snapshot.todayUsageByPackage[rule.packageName] ?: rule.todayUsageMillis
            val graceActive = rule.isEmergencyGraceActive(nowMillis)
            val scheduleActive = enabledSchedules.any { it.isActiveForPackage(rule.packageName, calendar) }
            val overLimit = rule.dailyLimitMillis > 0L && used >= rule.dailyLimitMillis
            val shouldBlock = (overLimit || scheduleActive || strictFocusActive) && !graceActive

            restrictedDao.updateUsageSnapshot(
                packageName = rule.packageName,
                usageMillis = used,
                isBlocked = shouldBlock,
                date = snapshot.dateString
            )

            statsDao.upsert(
                DailyUsageStatEntity(
                    date = snapshot.dateString,
                    packageName = rule.packageName,
                    appName = rule.appName,
                    usedMillis = used,
                    limitMillis = rule.dailyLimitMillis,
                    reclaimedMillis = (rule.dailyLimitMillis - used).coerceAtLeast(0L)
                )
            )
        }

        val fgPkg = snapshot.foregroundPackage
        if (fgPkg == null || fgPkg == packageName) {
            lastForegroundPkg = fgPkg
            if (fgPkg == packageName) {
                app.overlayController.dismissBlockingOverlay()
            }
            return
        }

        val enteredNewPackage = fgPkg != lastForegroundPkg
        if (enteredNewPackage) {
            lastForegroundPkg?.let { prev -> breathingClearedSession.remove(prev) }
            lastForegroundPkg = fgPkg
        }

        val activeRule = trackedApps.firstOrNull { it.packageName == fgPkg } ?: run {
            // Left restricted app -> dismiss any stale blocking overlay
            if (app.overlayController.isBlockingOverlayVisible()) {
                app.overlayController.dismissBlockingOverlay()
            }
            return
        }

        val usedMillis = snapshot.todayUsageByPackage[activeRule.packageName] ?: activeRule.todayUsageMillis
        val graceActive = activeRule.isEmergencyGraceActive(nowMillis)
        val scheduleMatched = enabledSchedules.firstOrNull {
            it.isActiveForPackage(activeRule.packageName, calendar)
        }
        val limitExceeded = activeRule.dailyLimitMillis > 0L && usedMillis >= activeRule.dailyLimitMillis

        // 1. Hard Block Enforcement
        if ((limitExceeded || scheduleMatched != null || strictFocusActive) && !graceActive) {
            val reasonTitle = when {
                strictFocusActive -> "Strict Focus Active"
                scheduleMatched != null -> "${scheduleMatched.title} Window"
                else -> "Time's Up for Today"
            }

            val canEarnUnlock = activeRule.enableFrictionUnlock &&
                !strictFocusActive &&
                scheduleMatched == null &&
                !activeRule.hasUsedEmergencyUnlockToday(snapshot.dateString)

            val lastRecorded = lastBlockedRecordedPkg[activeRule.packageName] ?: 0L
            if (nowMillis - lastRecorded > 30_000L) {
                lastBlockedRecordedPkg[activeRule.packageName] = nowMillis
                statsDao.incrementBlockedCount(snapshot.dateString, activeRule.packageName)
            }

            app.overlayController.showHardBlockOverlay(
                payload = HardBlockPayload(
                    packageName = activeRule.packageName,
                    appName = activeRule.appName,
                    usedMillis = usedMillis,
                    limitMillis = activeRule.dailyLimitMillis,
                    reasonTitle = reasonTitle,
                    customMessage = activeRule.customReminderMessage,
                    canEarnEmergencyUnlock = canEarnUnlock
                ),
                onEmergencyUnlockGranted = { pkg ->
                    serviceScope.launch {
                        val expires = System.currentTimeMillis() + 5 * 60_000L
                        restrictedDao.grantEmergencyUnlock(pkg, snapshot.dateString, expires)
                    }
                }
            )
            return
        }

        // 2. Pre-launch "Pause & Breathe" Delay
        if (enteredNewPackage &&
            activeRule.enableBreathingDelay &&
            !breathingClearedSession.contains(activeRule.packageName)
        ) {
            app.overlayController.showBreathingDelayOverlay(
                packageName = activeRule.packageName,
                appName = activeRule.appName,
                onProceed = {
                    breathingClearedSession.add(activeRule.packageName)
                },
                onGoBackHome = {
                    breathingClearedSession.remove(activeRule.packageName)
                }
            )
            return
        }

        // 3. Smart "Time-to-Time" Floating Pill & Backup Milestone Notifications
        handlePeriodicReminders(activeRule, usedMillis)
    }

    private suspend fun handlePeriodicReminders(
        rule: RestrictedAppEntity,
        usedMillis: Long
    ) {
        if (rule.dailyLimitMillis <= 0L || usedMillis <= 0L) return

        val app = application as GDTrackerApp
        val usagePercent = ((usedMillis * 100L) / rule.dailyLimitMillis).toInt().coerceIn(0, 99)
        val intervalMs = (rule.reminderIntervalMinutes.coerceAtLeast(1)) * 60_000L

        // For short limits (e.g. <= 2 mins for testing), also trigger at 50% / 80% marks
        val currentBucket = if (rule.dailyLimitMillis <= 180_000L) {
            when {
                usagePercent >= 85 -> 3
                usagePercent >= 50 -> 2
                usedMillis >= 15_000L -> 1
                else -> 0
            }
        } else {
            (usedMillis / intervalMs).toInt()
        }

        var updatedMilestone = rule.lastNotifiedMilestone
        var updatedBucket = rule.lastPillIntervalBucket

        if (currentBucket > rule.lastPillIntervalBucket) {
            updatedBucket = currentBucket
            val remainingMillis = (rule.dailyLimitMillis - usedMillis).coerceAtLeast(0L)
            val usedText = formatDurationShort(usedMillis)
            val remainingText = formatDurationShort(remainingMillis)
            val usedMinutes = (usedMillis / 60_000L).toInt().coerceAtLeast(1)

            val (tone, title, subtitle) = when {
                usagePercent <= 50 -> {
                    val pages = (usedMinutes / 2).coerceAtLeast(1)
                    Triple(
                        PillTone.GENTLE,
                        "${rule.appName} • $usedText used",
                        "$usedText spent — that's ~$pages pages of a book. ${rule.customReminderMessage}"
                    )
                }
                usagePercent <= 85 -> {
                    Triple(
                        PillTone.ACCOUNTABILITY,
                        "${rule.appName} • $remainingText left",
                        "$remainingText remaining — ${rule.customReminderMessage}"
                    )
                }
                else -> {
                    Triple(
                        PillTone.URGENT,
                        "Almost out of time • ${rule.appName}",
                        "Only $remainingText left before ${rule.appName} locks!"
                    )
                }
            }

            app.overlayController.showFloatingPill(
                FloatingPillPayload(
                    appName = rule.appName,
                    title = title,
                    subtitle = subtitle,
                    tone = tone,
                    usagePercent = usagePercent
                )
            )
        }

        // Backup tray notifications at 50% and 90%
        if (usagePercent >= 50 && (updatedMilestone and RestrictedAppEntity.MILESTONE_50_PERCENT) == 0) {
            updatedMilestone = updatedMilestone or RestrictedAppEntity.MILESTONE_50_PERCENT
            sendMilestoneNotification(
                id = rule.packageName.hashCode() + 50,
                title = "50% daily limit reached on ${rule.appName}",
                body = "${formatDurationShort((rule.dailyLimitMillis - usedMillis).coerceAtLeast(0L))} remaining today. ${rule.customReminderMessage}"
            )
        }
        if (usagePercent >= 90 && (updatedMilestone and RestrictedAppEntity.MILESTONE_90_PERCENT) == 0) {
            updatedMilestone = updatedMilestone or RestrictedAppEntity.MILESTONE_90_PERCENT
            sendMilestoneNotification(
                id = rule.packageName.hashCode() + 90,
                title = "90% limit reached — ${rule.appName} locks soon!",
                body = "Only ${formatDurationShort((rule.dailyLimitMillis - usedMillis).coerceAtLeast(0L))} left before hard block."
            )
        }

        if (updatedMilestone != rule.lastNotifiedMilestone || updatedBucket != rule.lastPillIntervalBucket) {
            app.database.restrictedAppDao().updateNotificationState(
                packageName = rule.packageName,
                milestone = updatedMilestone,
                pillBucket = updatedBucket
            )
        }
    }

    private fun sendMilestoneNotification(id: Int, title: String, body: String) {
        if (!PermissionHelper.hasNotificationPermission(this)) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(this, GDTrackerApp.CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_notification_gd)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        nm.notify(id, notification)
    }

    companion object {
        private const val NOTIFICATION_ID_FOREGROUND = 1001
        private const val POLL_INTERVAL_MS = 10_000L

        const val ACTION_START = "com.gdtracker.app.action.START_MONITORING"
        const val ACTION_STOP = "com.gdtracker.app.action.STOP_MONITORING"
        const val ACTION_REFRESH = "com.gdtracker.app.action.REFRESH_MONITORING"

        fun start(context: Context) {
            val intent = Intent(context, MonitoringService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, MonitoringService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
