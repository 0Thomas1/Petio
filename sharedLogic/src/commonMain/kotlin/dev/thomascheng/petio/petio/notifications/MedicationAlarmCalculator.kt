package dev.thomascheng.petio.petio.notifications

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

data class ScheduledAlarm(
    val datetimeString: String,
    val date: String,
    val time: String
)

object MedicationAlarmCalculator {

    fun calculateRollingWindow(
        reminderTimes: List<String>,
        startDate: String,
        currentTime: String? = null,
        daysAhead: Int = 7,
        maxCap: Int = 64
    ): List<ScheduledAlarm> {
        val start = LocalDate.parse(startDate)
        val sortedTimes = reminderTimes.sorted()
        val alarms = mutableListOf<ScheduledAlarm>()

        for (dayOffset in 0 until daysAhead) {
            val currentDate = start.plus(DatePeriod(days = dayOffset))
            val dateStr = currentDate.toString()

            for (time in sortedTimes) {
                if (dayOffset == 0 && currentTime != null && time <= currentTime) {
                    continue // Skip times that have already elapsed today
                }
                alarms.add(
                    ScheduledAlarm(
                        datetimeString = "${dateStr}T${time}",
                        date = dateStr,
                        time = time
                    )
                )
                if (alarms.size >= maxCap) {
                    return alarms
                }
            }
        }

        return alarms
    }
}
