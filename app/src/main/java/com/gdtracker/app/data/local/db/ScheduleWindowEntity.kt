package com.gdtracker.app.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Calendar

@Entity(tableName = "schedule_windows")
data class ScheduleWindowEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val startTimeMinutes: Int,
    val endTimeMinutes: Int,
    val daysOfWeekMask: Int = ALL_DAYS_MASK,
    val targetPackages: List<String> = emptyList(),
    val isEnabled: Boolean = true
) {
    fun isActiveForPackage(packageName: String, calendar: Calendar): Boolean {
        if (!isEnabled) return false
        if (targetPackages.isNotEmpty() && packageName !in targetPackages) return false

        val nowMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val todayBit = calendarDayToBit(calendar.get(Calendar.DAY_OF_WEEK))

        return if (startTimeMinutes <= endTimeMinutes) {
            val dayMatches = (daysOfWeekMask and todayBit) != 0
            dayMatches && nowMinutes in startTimeMinutes until endTimeMinutes
        } else {
            // Overnight schedule (e.g. 23:00 -> 07:00)
            if (nowMinutes >= startTimeMinutes) {
                (daysOfWeekMask and todayBit) != 0
            } else if (nowMinutes < endTimeMinutes) {
                val yesterdayCal = (calendar.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, -1)
                }
                val yesterdayBit = calendarDayToBit(yesterdayCal.get(Calendar.DAY_OF_WEEK))
                (daysOfWeekMask and yesterdayBit) != 0
            } else {
                false
            }
        }
    }

    companion object {
        const val ALL_DAYS_MASK = 0b1111111

        /**
         * Maps Calendar.DAY_OF_WEEK to bit 0 (Mon) .. bit 6 (Sun).
         */
        fun calendarDayToBit(dayOfWeek: Int): Int {
            val index = when (dayOfWeek) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                Calendar.SUNDAY -> 6
                else -> 0
            }
            return 1 shl index
        }
    }
}
