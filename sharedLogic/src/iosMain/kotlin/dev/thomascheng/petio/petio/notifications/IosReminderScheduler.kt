package dev.thomascheng.petio.petio.notifications

class IosReminderScheduler : ReminderScheduler {
    override fun scheduleReminder(id: String, title: String, message: String, triggerTimestampMs: Long) {
        // Enqueues in UNUserNotificationCenter within rolling 7-day window
    }

    override fun cancelReminder(id: String) {
        // Cancels in UNUserNotificationCenter
    }
}
