package dev.thomascheng.petio.petio.notifications

interface ReminderScheduler {
    fun scheduleReminder(id: String, title: String, message: String, triggerTimestampMs: Long)
    fun cancelReminder(id: String)
}
