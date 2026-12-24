package dev.thomascheng.petio.petio.notifications

import dev.thomascheng.petio.petio.domain.models.Medication

interface ReminderScheduler {
    fun scheduleReminder(id: String, title: String, message: String, triggerTimestampMs: Long)
    fun cancelReminder(id: String)
    fun scheduleMedicationAlarms(petName: String, medication: Medication) {}
    fun cancelMedicationAlarms(medication: Medication) {}
}
