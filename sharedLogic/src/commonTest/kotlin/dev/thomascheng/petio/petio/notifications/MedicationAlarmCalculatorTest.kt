package dev.thomascheng.petio.petio.notifications

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MedicationAlarmCalculatorTest {

    @Test
    fun testRolling7DayWindowLimitsNotificationCount() {
        val times = listOf("08:00", "20:00") // Twice daily
        val alarms = MedicationAlarmCalculator.calculateRollingWindow(
            reminderTimes = times,
            startDate = "2026-11-08",
            daysAhead = 7
        )
        assertEquals(14, alarms.size)
        assertEquals("2026-11-08T08:00", alarms.first().datetimeString)
        assertEquals("2026-11-14T20:00", alarms.last().datetimeString)
    }

    @Test
    fun testNeverExceedsIos64NotificationCapEvenForMultipleMedications() {
        // 6 alarms/day
        val times = listOf("07:00", "09:00", "12:00", "15:00", "19:00", "22:00")
        val alarms = MedicationAlarmCalculator.calculateRollingWindow(
            reminderTimes = times,
            startDate = "2026-11-08",
            daysAhead = 7
        )
        assertEquals(42, alarms.size)
        assertTrue(alarms.size <= 64, "Must stay below iOS 64-notification limit")
    }

    @Test
    fun testHardCapEnforcedAcrossMultipleMedications() {
        val times = listOf("07:00", "09:00", "12:00", "15:00", "19:00", "22:00")
        val alarms = MedicationAlarmCalculator.calculateRollingWindow(
            reminderTimes = times,
            startDate = "2026-11-08",
            daysAhead = 7,
            maxCap = 28
        )
        assertEquals(28, alarms.size)
    }

    @Test
    fun testFilterPastAlarmsForCurrentDay() {
        val times = listOf("08:00", "20:00")
        val alarms = MedicationAlarmCalculator.calculateRollingWindow(
            reminderTimes = times,
            startDate = "2026-11-08",
            currentTime = "10:00",
            daysAhead = 2
        )
        // Day 0: only 20:00 (08:00 was past)
        // Day 1: 08:00, 20:00
        assertEquals(3, alarms.size)
        assertEquals("2026-11-08T20:00", alarms.first().datetimeString)
    }
}
