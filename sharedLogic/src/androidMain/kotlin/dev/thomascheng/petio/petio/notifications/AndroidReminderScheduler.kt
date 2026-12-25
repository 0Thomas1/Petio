package dev.thomascheng.petio.petio.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import dev.thomascheng.petio.petio.domain.models.Medication
import dev.thomascheng.petio.petio.util.currentInstantNow
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone as JavaTimeZone

class AndroidReminderScheduler(private val context: Context) : ReminderScheduler {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    override fun scheduleReminder(id: String, title: String, message: String, triggerTimestampMs: Long) {
        val intent = Intent().apply {
            component = ComponentName(context.packageName, ALARM_RECEIVER_CLASS)
            putExtra("med_id", id)
            putExtra("med_name", title)
            putExtra("instructions", message)
            putExtra("EXTRA_ID", id)
            putExtra("EXTRA_TITLE", title)
            putExtra("EXTRA_MESSAGE", message)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleAlarm(triggerTimestampMs, pendingIntent)
    }

    override fun cancelReminder(id: String) {
        val intent = Intent().apply {
            component = ComponentName(context.packageName, ALARM_RECEIVER_CLASS)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
        }
    }

    override fun scheduleMedicationAlarms(petName: String, medication: Medication) {
        if (!medication.isActive || medication.reminderTimes.isEmpty()) return

        val nowLocal = currentInstantNow().toLocalDateTime(TimeZone.currentSystemDefault())
        val todayStr = nowLocal.date.toString()
        val currentTimeStr = "${nowLocal.hour.toString().padStart(2, '0')}:${nowLocal.minute.toString().padStart(2, '0')}"

        val alarms = MedicationAlarmCalculator.calculateRollingWindow(
            reminderTimes = medication.reminderTimes,
            startDate = medication.startDate,
            currentTime = currentTimeStr,
            daysAhead = 7,
            todayDate = todayStr,
            endDate = medication.endDate
        )

        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US).apply {
            isLenient = false
            timeZone = JavaTimeZone.getDefault()
        }

        for (alarm in alarms) {
            val triggerAtMillis = runCatching { parser.parse(alarm.datetimeString)?.time }.getOrNull() ?: continue
            val intent = Intent().apply {
                component = ComponentName(context.packageName, ALARM_RECEIVER_CLASS)
                putExtra("pet_name", petName)
                putExtra("med_name", medication.name)
                putExtra("dosage", medication.dosage)
                putExtra("instructions", medication.instructions)
                putExtra("med_id", medication.id)
                putExtra("alarm_time", alarm.datetimeString)
            }
            val requestCode = "${medication.id}_${alarm.datetimeString}".hashCode()
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            scheduleAlarm(triggerAtMillis, pendingIntent)
        }
    }

    override fun cancelMedicationAlarms(medication: Medication) {
        val nowLocal = currentInstantNow().toLocalDateTime(TimeZone.currentSystemDefault())
        val alarms = MedicationAlarmCalculator.calculateRollingWindow(
            reminderTimes = medication.reminderTimes,
            startDate = medication.startDate,
            daysAhead = 7,
            todayDate = nowLocal.date.toString(),
            endDate = medication.endDate
        )
        for (alarm in alarms) {
            val intent = Intent().apply {
                component = ComponentName(context.packageName, ALARM_RECEIVER_CLASS)
            }
            val requestCode = "${medication.id}_${alarm.datetimeString}".hashCode()
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
            }
        }
    }

    private fun scheduleAlarm(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } catch (_: SecurityException) {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    companion object {
        private const val ALARM_RECEIVER_CLASS = "dev.thomascheng.petio.petio.notifications.AlarmReceiver"
    }
}
