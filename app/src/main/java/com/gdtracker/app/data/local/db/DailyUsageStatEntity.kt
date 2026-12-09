package com.gdtracker.app.data.local.db

import androidx.room.Entity

@Entity(
    tableName = "daily_usage_stats",
    primaryKeys = ["date", "packageName"]
)
data class DailyUsageStatEntity(
    val date: String,
    val packageName: String,
    val appName: String,
    val usedMillis: Long,
    val limitMillis: Long,
    val blockedCount: Int = 0,
    val reclaimedMillis: Long = 0L
)
