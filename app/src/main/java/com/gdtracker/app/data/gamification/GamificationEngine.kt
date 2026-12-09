package com.gdtracker.app.data.gamification

import com.gdtracker.app.data.local.datastore.UserPreferencesRepository
import com.gdtracker.app.data.local.db.DailyUsageStatDao
import com.gdtracker.app.data.local.db.DailyUsageStatEntity
import com.gdtracker.app.data.local.db.RestrictedAppDao
import java.util.Calendar

class GamificationEngine(
    private val restrictedAppDao: RestrictedAppDao,
    private val dailyUsageStatDao: DailyUsageStatDao,
    private val prefsRepo: UserPreferencesRepository
) {

    /**
     * Checks if the calendar date has rolled over since the last evaluation.
     * Evaluates yesterday's compliance for Daily Streak & Rollover Minutes Bank (25% of unused limit),
     * and resets daily counters for tracked apps.
     */
    suspend fun evaluateDayRolloverIfNeeded(todayDate: String) {
        val prefs = prefsRepo.getSnapshot()
        val lastDate = prefs.lastStreakEvaluatedDate

        if (lastDate.isBlank()) {
            prefsRepo.setLastEvaluatedDateIfEmpty(todayDate)
            return
        }

        if (lastDate == todayDate) return

        val apps = restrictedAppDao.getAll()
        if (apps.isNotEmpty()) {
            var anyBreached = false
            var totalUnusedMillis = 0L
            var totalReclaimedMillis = 0L

            for (app in apps) {
                val used = app.todayUsageMillis
                val limit = app.dailyLimitMillis
                if (used >= limit && limit > 0L) {
                    anyBreached = true
                } else if (limit > used) {
                    val unused = limit - used
                    totalUnusedMillis += unused
                    totalReclaimedMillis += unused
                }

                // Persist final snapshot for lastDate if not already saved
                dailyUsageStatDao.upsert(
                    DailyUsageStatEntity(
                        date = lastDate,
                        packageName = app.packageName,
                        appName = app.appName,
                        usedMillis = used,
                        limitMillis = limit,
                        reclaimedMillis = (limit - used).coerceAtLeast(0L)
                    )
                )
            }

            val newStreak = if (anyBreached) 0 else prefs.currentStreakDays + 1
            val unusedMinutes = (totalUnusedMillis / 60_000L).toInt()
            val addedRollover = (unusedMinutes * 0.25f).toInt().coerceAtLeast(0)

            prefsRepo.updateStreakAndRollover(
                newStreakDays = newStreak,
                evaluatedDate = todayDate,
                breached = anyBreached,
                addedRolloverMinutes = addedRollover,
                addedSavedMillis = totalReclaimedMillis
            )
        } else {
            prefsRepo.updateStreakAndRollover(
                newStreakDays = prefs.currentStreakDays,
                evaluatedDate = todayDate,
                breached = false,
                addedRolloverMinutes = 0,
                addedSavedMillis = 0L
            )
        }

        restrictedAppDao.resetForNewDay(todayDate)
    }

    fun isWeekend(calendar: Calendar = Calendar.getInstance()): Boolean {
        val day = calendar.get(Calendar.DAY_OF_WEEK)
        return day == Calendar.SATURDAY || day == Calendar.SUNDAY
    }
}
