package dev.thomascheng.petio.petio.notifications

import dev.thomascheng.petio.petio.domain.models.Medication
import dev.thomascheng.petio.petio.util.currentEpochMillis
import dev.thomascheng.petio.petio.util.currentInstantNow
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter

class IosReminderScheduler : ReminderScheduler {
    private val center: UNUserNotificationCenter
        get() = UNUserNotificationCenter.currentNotificationCenter()

    init {
        center.requestAuthorizationWithOptions(
            UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge
        ) { _, _ -> }
    }

    override fun scheduleReminder(id: String, title: String, message: String, triggerTimestampMs: Long) {
        val nowMs = currentEpochMillis()
        val delaySeconds = ((triggerTimestampMs - nowMs) / 1000.0).coerceAtLeast(1.0)
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(message)
            setSound(UNNotificationSound.defaultSound())
        }
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(
            timeInterval = delaySeconds,
            repeats = false
        )
        val request = UNNotificationRequest.requestWithIdentifier(
            identifier = id,
            content = content,
            trigger = trigger
        )
        center.addNotificationRequest(request, withCompletionHandler = null)
    }

    override fun cancelReminder(id: String) {
        center.removePendingNotificationRequestsWithIdentifiers(listOf(id))
    }

    override fun scheduleMedicationAlarms(petName: String, medication: Medication) {
        if (!medication.isActive) {
            cancelMedicationAlarms(medication)
            return
        }
        val tz = TimeZone.currentSystemDefault()
        val now = currentInstantNow().toLocalDateTime(tz)
        val todayStr = now.date.toString()
        val nowTimeStr = "${now.hour.toString().padStart(2, '0')}:${now.minute.toString().padStart(2, '0')}"
        val next = MedicationAlarmCalculator.calculateRollingWindow(
            reminderTimes = medication.reminderTimes,
            startDate = medication.startDate,
            currentTime = nowTimeStr,
            daysAhead = 7,
            maxCap = 1,
            todayDate = todayStr,
            endDate = medication.endDate
        ).firstOrNull() ?: return

        val delaySeconds = computeDelaySeconds(todayStr, nowTimeStr, next.date, next.time)
        val triggerMs = currentEpochMillis() + (delaySeconds * 1000L)
        scheduleReminder(
            id = "petio_med_${medication.id}",
            title = "Time for $petName's ${medication.name}",
            message = "${medication.dosage} · ${medication.frequency}",
            triggerTimestampMs = triggerMs
        )
    }

    override fun cancelMedicationAlarms(medication: Medication) {
        cancelReminder("petio_med_${medication.id}")
    }

    private fun computeDelaySeconds(
        nowDate: String,
        nowTime: String,
        targetDate: String,
        targetTime: String
    ): Long {
        val nowParts = nowTime.split(":")
        val targetParts = targetTime.split(":")
        val nowMins = (nowParts.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (nowParts.getOrNull(1)?.toIntOrNull() ?: 0)
        val targetMins = (targetParts.getOrNull(0)?.toIntOrNull() ?: 9) * 60 + (targetParts.getOrNull(1)?.toIntOrNull() ?: 0)
        val dayDelta = if (targetDate > nowDate) 1L else 0L
        val diffMins = dayDelta * 24L * 60L + (targetMins - nowMins).toLong()
        return (diffMins * 60L).coerceAtLeast(60L)
    }
}
