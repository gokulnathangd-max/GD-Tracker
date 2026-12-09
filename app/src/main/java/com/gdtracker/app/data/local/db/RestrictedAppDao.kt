package com.gdtracker.app.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RestrictedAppDao {
    @Query("SELECT * FROM restricted_apps ORDER BY appName ASC")
    fun observeAll(): Flow<List<RestrictedAppEntity>>

    @Query("SELECT * FROM restricted_apps ORDER BY appName ASC")
    suspend fun getAll(): List<RestrictedAppEntity>

    @Query("SELECT * FROM restricted_apps WHERE packageName = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): RestrictedAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: RestrictedAppEntity)

    @Update
    suspend fun update(app: RestrictedAppEntity)

    @Query("DELETE FROM restricted_apps WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)

    @Query(
        """
        UPDATE restricted_apps
        SET todayUsageMillis = :usageMillis,
            isBlocked = :isBlocked,
            lastUpdatedDate = :date
        WHERE packageName = :packageName
        """
    )
    suspend fun updateUsageSnapshot(
        packageName: String,
        usageMillis: Long,
        isBlocked: Boolean,
        date: String
    )

    @Query(
        """
        UPDATE restricted_apps
        SET lastNotifiedMilestone = :milestone,
            lastPillIntervalBucket = :pillBucket
        WHERE packageName = :packageName
        """
    )
    suspend fun updateNotificationState(
        packageName: String,
        milestone: Int,
        pillBucket: Int
    )

    @Query(
        """
        UPDATE restricted_apps
        SET emergencyUnlockUsedDate = :date,
            emergencyUnlockExpiresAtMillis = :expiresAtMillis,
            isBlocked = 0
        WHERE packageName = :packageName
        """
    )
    suspend fun grantEmergencyUnlock(
        packageName: String,
        date: String,
        expiresAtMillis: Long
    )

    @Query(
        """
        UPDATE restricted_apps
        SET todayUsageMillis = 0,
            isBlocked = 0,
            lastNotifiedMilestone = 0,
            lastPillIntervalBucket = 0,
            emergencyUnlockExpiresAtMillis = 0,
            lastUpdatedDate = :newDate
        """
    )
    suspend fun resetForNewDay(newDate: String)
}
