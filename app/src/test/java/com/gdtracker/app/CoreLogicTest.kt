package com.gdtracker.app

import com.gdtracker.app.data.local.db.ScheduleWindowEntity
import com.gdtracker.app.overlay.FrictionChallenges
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class CoreLogicTest {

    @Test
    fun scheduleWindow_overnightWindowMatchesCorrectly() {
        val sleepWindow = ScheduleWindowEntity(
            title = "Sleep Hours",
            startTimeMinutes = 23 * 60, // 11:00 PM
            endTimeMinutes = 7 * 60,    // 7:00 AM
            daysOfWeekMask = ScheduleWindowEntity.ALL_DAYS_MASK,
            targetPackages = listOf("com.android.chrome"),
            isEnabled = true
        )

        val nightCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 30)
        }
        assertTrue(sleepWindow.isActiveForPackage("com.android.chrome", nightCal))
        assertFalse(sleepWindow.isActiveForPackage("com.other.app", nightCal))

        val earlyMorningCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 6)
            set(Calendar.MINUTE, 15)
        }
        assertTrue(sleepWindow.isActiveForPackage("com.android.chrome", earlyMorningCal))

        val afternoonCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 14)
            set(Calendar.MINUTE, 0)
        }
        assertFalse(sleepWindow.isActiveForPackage("com.android.chrome", afternoonCal))
    }

    @Test
    fun frictionChallenges_generatesValidMathAndMindfulnessStatements() {
        val problems = FrictionChallenges.generateMathProblems(3)
        assertEquals(3, problems.size)

        val statement = FrictionChallenges.pickMindfulnessStatement()
        assertTrue(FrictionChallenges.wordCount(statement) >= 24)
    }
}
