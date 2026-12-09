package com.gdtracker.app.data.system

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class UsageSnapshot(
    val foregroundPackage: String?,
    val todayUsageByPackage: Map<String, Long>,
    val dateString: String
)

class UsageStatsHelper(private val context: Context) {

    private val usageStatsManager: UsageStatsManager?
        get() = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

    fun getTodayDateString(nowMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(nowMillis))
    }

    fun getMidnightMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    /**
     * Computes accurate today's foreground usage (from 00:00 local midnight to now)
     * and identifies the active foreground package using UsageEvents + queryUsageStats fallback.
     */
    fun captureTodaySnapshot(nowMillis: Long = System.currentTimeMillis()): UsageSnapshot {
        val usm = usageStatsManager
        val todayStr = getTodayDateString(nowMillis)
        if (usm == null || !PermissionHelper.hasUsageStatsPermission(context)) {
            return UsageSnapshot(
                foregroundPackage = null,
                todayUsageByPackage = emptyMap(),
                dateString = todayStr
            )
        }

        val midnightMillis = getMidnightMillis(nowMillis)
        val usageByPackage = HashMap<String, Long>()
        val activeClassesByPkg = HashMap<String, HashMap<String, Long>>()
        val pkgSessionStart = HashMap<String, Long>()
        var latestForegroundPkg: String? = null
        var latestForegroundTs = 0L

        val events = usm.queryEvents(midnightMillis, nowMillis)
        val event = UsageEvents.Event()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            val classKey = event.className ?: "_default"
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED,
                @Suppress("DEPRECATION")
                UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                    val pkgClasses = activeClassesByPkg.getOrPut(pkg) { HashMap() }
                    val wasEmpty = pkgClasses.isEmpty()
                    pkgClasses[classKey] = event.timeStamp
                    if (wasEmpty && !pkgSessionStart.containsKey(pkg)) {
                        pkgSessionStart[pkg] = event.timeStamp
                    }
                    if (event.timeStamp >= latestForegroundTs) {
                        latestForegroundTs = event.timeStamp
                        latestForegroundPkg = pkg
                    }
                }

                UsageEvents.Event.ACTIVITY_PAUSED,
                @Suppress("DEPRECATION")
                UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                    val pkgClasses = activeClassesByPkg[pkg]
                    pkgClasses?.remove(classKey)
                    if (pkgClasses == null || pkgClasses.isEmpty()) {
                        activeClassesByPkg.remove(pkg)
                        val start = pkgSessionStart.remove(pkg)
                        if (start != null && event.timeStamp > start) {
                            usageByPackage[pkg] = (usageByPackage[pkg] ?: 0L) + (event.timeStamp - start)
                        }
                        if (pkg == latestForegroundPkg && event.timeStamp >= latestForegroundTs) {
                            latestForegroundPkg = null
                            latestForegroundTs = event.timeStamp
                        }
                    }
                }

                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    // Only clean up if the exact class was somehow still marked active without PAUSED
                    val pkgClasses = activeClassesByPkg[pkg]
                    if (pkgClasses != null && pkgClasses.remove(classKey) != null && pkgClasses.isEmpty()) {
                        activeClassesByPkg.remove(pkg)
                        val start = pkgSessionStart.remove(pkg)
                        if (start != null && event.timeStamp > start) {
                            usageByPackage[pkg] = (usageByPackage[pkg] ?: 0L) + (event.timeStamp - start)
                        }
                        if (pkg == latestForegroundPkg && event.timeStamp >= latestForegroundTs) {
                            latestForegroundPkg = null
                            latestForegroundTs = event.timeStamp
                        }
                    }
                }
            }
        }

        // Add ongoing session time for any package with an active resumed activity right now
        for ((pkg, startTs) in pkgSessionStart) {
            if (nowMillis > startTs) {
                usageByPackage[pkg] = (usageByPackage[pkg] ?: 0L) + (nowMillis - startTs)
            }
            if (latestForegroundPkg == null || startTs >= latestForegroundTs) {
                latestForegroundPkg = pkg
                latestForegroundTs = startTs
            }
        }

        // Supplement with queryUsageStats for packages whose sessions began before midnight
        val statsList = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, midnightMillis, nowMillis)
        if (!statsList.isNullOrEmpty()) {
            var fallbackFgPkg: String? = null
            var fallbackLastUsed = 0L
            for (stat in statsList) {
                val pkg = stat.packageName ?: continue
                if (stat.lastTimeUsed > fallbackLastUsed) {
                    fallbackLastUsed = stat.lastTimeUsed
                    fallbackFgPkg = pkg
                }
                val totalFg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    stat.totalTimeVisible
                } else {
                    stat.totalTimeInForeground
                }
                val existing = usageByPackage[pkg] ?: 0L
                if (existing == 0L && totalFg > 0L && stat.firstTimeStamp >= midnightMillis - 60_000L) {
                    usageByPackage[pkg] = totalFg
                }
            }
            if (latestForegroundPkg == null && fallbackFgPkg != null && (nowMillis - fallbackLastUsed) < 30_000L) {
                latestForegroundPkg = fallbackFgPkg
            }
        }

        return UsageSnapshot(
            foregroundPackage = latestForegroundPkg,
            todayUsageByPackage = usageByPackage,
            dateString = todayStr
        )
    }
}
