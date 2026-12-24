package dev.thomascheng.petio.petio.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import dev.thomascheng.petio.petio.data.local.DatabaseDriverFactory
import dev.thomascheng.petio.petio.db.PetioDatabase
import dev.thomascheng.petio.petio.domain.models.Medication

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.QUICKBOOT_POWERON" ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            Log.d(TAG, "Boot completed event received (${intent.action}). Rescheduling active medication alarms.")
            runCatching {
                val driver = DatabaseDriverFactory(context.applicationContext).createDriver()
                try {
                    val db = PetioDatabase(driver)
                    val scheduler = AndroidReminderScheduler(context.applicationContext)
                    val activeMeds = db.petioDatabaseQueries.selectAllActiveMedications().executeAsList()
                    for (row in activeMeds) {
                        val petName = db.petioDatabaseQueries.selectPetById(row.pet_id).executeAsOneOrNull()?.name ?: "Pet"
                        val med = Medication(
                            id = row.id,
                            petId = row.pet_id,
                            name = row.name,
                            dosage = row.dosage,
                            frequency = row.frequency,
                            reminderTimes = if (row.reminder_times.isBlank()) emptyList() else row.reminder_times.split(","),
                            startDate = row.start_date,
                            endDate = row.end_date,
                            instructions = row.instructions,
                            isActive = row.is_active == 1L
                        )
                        scheduler.scheduleMedicationAlarms(petName, med)
                    }
                    Log.d(TAG, "Rescheduled alarms for ${activeMeds.size} active medication(s).")
                } finally {
                    driver.close()
                }
            }.onFailure { err ->
                Log.e(TAG, "Failed to reschedule medication alarms on boot", err)
            }
        }
    }

    companion object {
        private const val TAG = "BootReceiver"
    }
}
