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

    private fun parseMinutes(time: String): Int? {
        val parts = time.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }

    private fun formatTime(minutes: Int): String {
        val h = (minutes / 60).toString().padStart(2, '0')
        val m = (minutes % 60).toString().padStart(2, '0')
        return "$h:$m"
    }

    fun calculateRollingWindow(
        reminderTimes: List<String>,
        startDate: String,
        currentTime: String? = null,
        daysAhead: Int = 7,
        maxCap: Int = 64,
        todayDate: String? = null,
        endDate: String? = null
    ): List<ScheduledAlarm> {
        val start = LocalDate.parse(startDate)
        val today = todayDate?.let { LocalDate.parse(it) }
        val end = endDate?.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) }
        val effectiveStart = if (today != null && today > start) today else start

        val currentMinutes = currentTime?.let { parseMinutes(it) }
        val sortedTimes = reminderTimes
            .mapNotNull { raw -> parseMinutes(raw)?.let { mins -> mins to formatTime(mins) } }
            .distinctBy { it.first }
            .sortedBy { it.first }

        val alarms = mutableListOf<ScheduledAlarm>()

        for (dayOffset in 0 until daysAhead) {
            val currentDate = effectiveStart.plus(DatePeriod(days = dayOffset))
            if (end != null && currentDate > end) {
                break
            }
            val dateStr = currentDate.toString()
            val isFilteringCurrentDay = if (today != null) {
                currentDate == today
            } else {
                dayOffset == 0
            }

            for ((mins, formattedTime) in sortedTimes) {
                if (isFilteringCurrentDay && currentMinutes != null && mins <= currentMinutes) {
                    continue
                }
                alarms.add(
                    ScheduledAlarm(
                        datetimeString = "${dateStr}T${formattedTime}",
                        date = dateStr,
                        time = formattedTime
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
