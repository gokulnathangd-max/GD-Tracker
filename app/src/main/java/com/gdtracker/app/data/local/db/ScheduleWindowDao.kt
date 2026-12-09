package com.gdtracker.app.data.local.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleWindowDao {
    @Query("SELECT * FROM schedule_windows ORDER BY startTimeMinutes ASC")
    fun observeAll(): Flow<List<ScheduleWindowEntity>>

    @Query("SELECT * FROM schedule_windows WHERE isEnabled = 1")
    suspend fun getEnabled(): List<ScheduleWindowEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(window: ScheduleWindowEntity): Long

    @Update
    suspend fun update(window: ScheduleWindowEntity)

    @Delete
    suspend fun delete(window: ScheduleWindowEntity)

    @Query("UPDATE schedule_windows SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)
}
