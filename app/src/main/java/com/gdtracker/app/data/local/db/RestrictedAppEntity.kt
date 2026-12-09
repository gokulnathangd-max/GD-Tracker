package com.gdtracker.app.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "restricted_apps")
data class RestrictedAppEntity(
    @PrimaryKey
    val packageName: String,
    val appName: String,
    val dailyLimitMillis: Long,
    val reminderIntervalMinutes: Int = 15,
    val customReminderMessage: String = "Stay focused — protect your time",
    val enableBreathingDelay: Boolean = false,
    val enableFrictionUnlock: Boolean = true,
    val isBlocked: Boolean = false,
    val lastNotifiedMilestone: Int = 0,
    val lastPillIntervalBucket: Int = 0,
    val todayUsageMillis: Long = 0L,
    val lastUpdatedDate: String = "",
    val emergencyUnlockUsedDate: String? = null,
    val emergencyUnlockExpiresAtMillis: Long = 0L
) {
    companion object {
        const val MILESTONE_50_PERCENT = 1
        const val MILESTONE_90_PERCENT = 2
    }

    fun isEmergencyGraceActive(nowMillis: Long): Boolean =
        emergencyUnlockExpiresAtMillis > nowMillis

    fun hasUsedEmergencyUnlockToday(todayDate: String): Boolean =
        emergencyUnlockUsedDate == todayDate
}
