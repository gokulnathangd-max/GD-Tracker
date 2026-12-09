package com.gdtracker.app.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyUsageStatDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stat: DailyUsageStatEntity)

    @Query("SELECT * FROM daily_usage_stats WHERE date >= :fromDate ORDER BY date ASC")
    fun observeSince(fromDate: String): Flow<List<DailyUsageStatEntity>>

    @Query("SELECT * FROM daily_usage_stats WHERE date = :date")
    suspend fun getForDate(date: String): List<DailyUsageStatEntity>

    @Query(
        """
        UPDATE daily_usage_stats
        SET blockedCount = blockedCount + 1
        WHERE date = :date AND packageName = :packageName
        """
    )
    suspend fun incrementBlockedCount(date: String, packageName: String)
}
