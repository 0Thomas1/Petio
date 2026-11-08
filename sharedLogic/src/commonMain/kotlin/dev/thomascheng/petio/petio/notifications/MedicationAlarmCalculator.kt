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
        daysAhead: Int = 7
    ): List<ScheduledAlarm> {
        val start = LocalDate.parse(startDate)
        val sortedTimes = reminderTimes.sorted()
        val alarms = mutableListOf<ScheduledAlarm>()

        for (dayOffset in 0 until daysAhead) {
            val currentDate = start.plus(DatePeriod(days = dayOffset))
            val dateStr = currentDate.toString()

            for (time in sortedTimes) {
                alarms.add(
                    ScheduledAlarm(
                        datetimeString = "${dateStr}T${time}",
                        date = dateStr,
                        time = time
                    )
                )
            }
        }

        return alarms
    }
}
