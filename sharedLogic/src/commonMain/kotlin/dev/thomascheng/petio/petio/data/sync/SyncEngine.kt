package dev.thomascheng.petio.petio.data.sync

import dev.thomascheng.petio.petio.data.pets.toDomain
import dev.thomascheng.petio.petio.db.Pending_sync
import dev.thomascheng.petio.petio.db.PetioDatabase
import dev.thomascheng.petio.petio.domain.models.ActivityLog
import dev.thomascheng.petio.petio.domain.models.BathroomLog
import dev.thomascheng.petio.petio.domain.models.MealLog
import dev.thomascheng.petio.petio.domain.models.Medication
import dev.thomascheng.petio.petio.domain.models.MoodLog
import dev.thomascheng.petio.petio.domain.models.Vaccination
import dev.thomascheng.petio.petio.domain.models.VetVisit
import dev.thomascheng.petio.petio.domain.models.WeightLog
import dev.thomascheng.petio.petio.network.NetworkMonitor
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class SyncEngine(
    private val db: PetioDatabase,
    private val client: SupabaseClient?,
    private val networkMonitor: NetworkMonitor? = null
) {
    private val mutex = Mutex()

    internal var sessionProvider: (() -> Any?)? = null
    internal var userIdProvider: (() -> String?)? = null
    internal var remoteUpsertOverride: (suspend (String, Any) -> Unit)? = null
    internal var remoteDeleteOverride: (suspend (String, String) -> Unit)? = null

    private fun currentSessionOrNull(): Any? {
        return sessionProvider?.invoke() ?: runCatching { client?.auth?.currentSessionOrNull() }.getOrNull()
    }

    private fun currentUserIdOrNull(): String? {
        return userIdProvider?.invoke() ?: runCatching { client?.auth?.currentUserOrNull()?.id }.getOrNull()
    }

    suspend fun flushPendingSync(): Result<Int> = withContext(Dispatchers.Default) {
        mutex.withLock {
            runCatching {
                if (networkMonitor != null && !networkMonitor.isOnline.value) {
                    return@runCatching 0
                }

                if (client != null && currentSessionOrNull() == null) {
                    return@runCatching 0
                }

                val activeUserId = currentUserIdOrNull()
                if (client != null && activeUserId == null) {
                    return@runCatching 0
                }
                val pendingList = db.petioDatabaseQueries.selectPendingSync().executeAsList()
                var processed = 0
                val failedPetIds = mutableSetOf<String>()
                var firstFailure: Throwable? = null

                for (item in pendingList) {
                    val liveUserId = currentUserIdOrNull()
                    if (client != null && (liveUserId == null || liveUserId != activeUserId)) {
                        break
                    }
                    if (activeUserId != null && item.owner_id != activeUserId) {
                        // Preserve other accounts' or unmigrated guest queue entries without executing them under the wrong JWT
                        continue
                    }
                    val parentPetId = lookupParentPetId(item)
                    if (parentPetId != null && parentPetId in failedPetIds) {
                        continue
                    }
                    try {
                        processPendingItem(item)
                        processed++
                    } catch (e: Throwable) {
                        if (firstFailure == null) {
                            firstFailure = e
                        }
                        if (item.entity_type == "pets") {
                            failedPetIds.add(item.entity_id)
                        }
                    }
                }

                if (firstFailure != null) {
                    throw firstFailure
                }

                processed
            }
        }
    }

    private fun lookupParentPetId(item: Pending_sync): String? {
        if (item.action == "DELETE" || item.entity_type == "pets") return null
        return when (item.entity_type) {
            "meal_logs" -> db.petioDatabaseQueries.selectMealLogById(item.entity_id).executeAsOneOrNull()?.pet_id
            "activity_logs" -> db.petioDatabaseQueries.selectActivityLogById(item.entity_id).executeAsOneOrNull()?.pet_id
            "bathroom_logs" -> db.petioDatabaseQueries.selectBathroomLogById(item.entity_id).executeAsOneOrNull()?.pet_id
            "mood_logs" -> db.petioDatabaseQueries.selectMoodLogById(item.entity_id).executeAsOneOrNull()?.pet_id
            "weight_logs" -> db.petioDatabaseQueries.selectWeightLogById(item.entity_id).executeAsOneOrNull()?.pet_id
            "vaccinations" -> db.petioDatabaseQueries.selectVaccinationById(item.entity_id).executeAsOneOrNull()?.pet_id
            "vet_visits" -> db.petioDatabaseQueries.selectVetVisitById(item.entity_id).executeAsOneOrNull()?.pet_id
            "medications" -> db.petioDatabaseQueries.selectMedicationById(item.entity_id).executeAsOneOrNull()?.pet_id
            else -> null
        }
    }

    private fun completeUpsertAtomically(item: Pending_sync, markSynced: () -> Unit) {
        db.transaction {
            val otherPending = db.petioDatabaseQueries
                .countOtherPendingSyncForEntity(item.entity_type, item.entity_id, item.id)
                .executeAsOne()
            if (otherPending == 0L) {
                markSynced()
            }
            db.petioDatabaseQueries.deletePendingSync(item.id)
        }
    }

    private suspend fun processPendingItem(item: Pending_sync) {
        if (item.action == "DELETE") {
            if (item.entity_type in KNOWN_TABLES) {
                deleteRemote(item.entity_type, item.entity_id)
            }
            db.petioDatabaseQueries.deletePendingSync(item.id)
            return
        }

        when (item.entity_type) {
            "pets" -> {
                val local = db.petioDatabaseQueries.selectPetById(item.entity_id).executeAsOneOrNull()
                if (local == null || local.sync_status == "SYNCED") {
                    db.petioDatabaseQueries.deletePendingSync(item.id)
                    return
                }
                upsertRemote("pets", local.toDomain())
                completeUpsertAtomically(item) {
                    db.petioDatabaseQueries.updatePetSyncStatus("SYNCED", item.entity_id)
                }
            }
            "meal_logs" -> {
                val local = db.petioDatabaseQueries.selectMealLogById(item.entity_id).executeAsOneOrNull()
                if (local == null || local.sync_status == "SYNCED") {
                    db.petioDatabaseQueries.deletePendingSync(item.id)
                    return
                }
                val domain = MealLog(
                    id = local.id,
                    petId = local.pet_id,
                    foodType = local.food_type,
                    portionValue = local.portion_value,
                    portionUnit = local.portion_unit,
                    appetite = local.appetite,
                    loggedAt = local.logged_at,
                    notes = local.notes
                )
                upsertRemote("meal_logs", domain)
                completeUpsertAtomically(item) {
                    db.petioDatabaseQueries.updateMealLogSyncStatus("SYNCED", item.entity_id)
                }
            }
            "activity_logs" -> {
                val local = db.petioDatabaseQueries.selectActivityLogById(item.entity_id).executeAsOneOrNull()
                if (local == null || local.sync_status == "SYNCED") {
                    db.petioDatabaseQueries.deletePendingSync(item.id)
                    return
                }
                val domain = ActivityLog(
                    id = local.id,
                    petId = local.pet_id,
                    activityType = local.activity_type,
                    durationMinutes = local.duration_minutes.toInt(),
                    loggedAt = local.logged_at,
                    notes = local.notes
                )
                upsertRemote("activity_logs", domain)
                completeUpsertAtomically(item) {
                    db.petioDatabaseQueries.updateActivityLogSyncStatus("SYNCED", item.entity_id)
                }
            }
            "bathroom_logs" -> {
                val local = db.petioDatabaseQueries.selectBathroomLogById(item.entity_id).executeAsOneOrNull()
                if (local == null || local.sync_status == "SYNCED") {
                    db.petioDatabaseQueries.deletePendingSync(item.id)
                    return
                }
                val domain = BathroomLog(
                    id = local.id,
                    petId = local.pet_id,
                    eliminationType = local.elimination_type,
                    stoolScore = local.stool_score,
                    hasAbnormality = local.has_abnormality == 1L,
                    loggedAt = local.logged_at,
                    notes = local.notes
                )
                upsertRemote("bathroom_logs", domain)
                completeUpsertAtomically(item) {
                    db.petioDatabaseQueries.updateBathroomLogSyncStatus("SYNCED", item.entity_id)
                }
            }
            "mood_logs" -> {
                val local = db.petioDatabaseQueries.selectMoodLogById(item.entity_id).executeAsOneOrNull()
                if (local == null || local.sync_status == "SYNCED") {
                    db.petioDatabaseQueries.deletePendingSync(item.id)
                    return
                }
                val domain = MoodLog(
                    id = local.id,
                    petId = local.pet_id,
                    energyLevel = local.energy_level,
                    mood = local.mood,
                    loggedAt = local.logged_at,
                    notes = local.notes
                )
                upsertRemote("mood_logs", domain)
                completeUpsertAtomically(item) {
                    db.petioDatabaseQueries.updateMoodLogSyncStatus("SYNCED", item.entity_id)
                }
            }
            "weight_logs" -> {
                val local = db.petioDatabaseQueries.selectWeightLogById(item.entity_id).executeAsOneOrNull()
                if (local == null || local.sync_status == "SYNCED") {
                    db.petioDatabaseQueries.deletePendingSync(item.id)
                    return
                }
                val domain = WeightLog(
                    id = local.id,
                    petId = local.pet_id,
                    weight = local.weight,
                    loggedAt = local.logged_at,
                    notes = local.notes
                )
                upsertRemote("weight_logs", domain)
                completeUpsertAtomically(item) {
                    db.petioDatabaseQueries.updateWeightLogSyncStatus("SYNCED", item.entity_id)
                }
            }
            "vaccinations" -> {
                val local = db.petioDatabaseQueries.selectVaccinationById(item.entity_id).executeAsOneOrNull()
                if (local == null || local.sync_status == "SYNCED") {
                    db.petioDatabaseQueries.deletePendingSync(item.id)
                    return
                }
                val domain = Vaccination(
                    id = local.id,
                    petId = local.pet_id,
                    name = local.name,
                    administeredDate = local.administered_date,
                    nextDueDate = local.next_due_date,
                    clinicName = local.clinic_name,
                    documentPath = local.document_path
                )
                upsertRemote("vaccinations", domain)
                completeUpsertAtomically(item) {
                    db.petioDatabaseQueries.updateVaccinationSyncStatus("SYNCED", item.entity_id)
                }
            }
            "vet_visits" -> {
                val local = db.petioDatabaseQueries.selectVetVisitById(item.entity_id).executeAsOneOrNull()
                if (local == null || local.sync_status == "SYNCED") {
                    db.petioDatabaseQueries.deletePendingSync(item.id)
                    return
                }
                val domain = VetVisit(
                    id = local.id,
                    petId = local.pet_id,
                    visitDate = local.visit_date,
                    clinicName = local.clinic_name,
                    veterinarian = local.veterinarian,
                    visitType = local.visit_type,
                    diagnosis = local.diagnosis,
                    notes = local.notes,
                    cost = local.cost,
                    invoicePath = local.invoice_path,
                    documentPath = local.document_path
                )
                upsertRemote("vet_visits", domain)
                completeUpsertAtomically(item) {
                    db.petioDatabaseQueries.updateVetVisitSyncStatus("SYNCED", item.entity_id)
                }
            }
            "medications" -> {
                val local = db.petioDatabaseQueries.selectMedicationById(item.entity_id).executeAsOneOrNull()
                if (local == null || local.sync_status == "SYNCED") {
                    db.petioDatabaseQueries.deletePendingSync(item.id)
                    return
                }
                val domain = Medication(
                    id = local.id,
                    petId = local.pet_id,
                    name = local.name,
                    dosage = local.dosage,
                    frequency = local.frequency,
                    reminderTimes = if (local.reminder_times.isBlank()) emptyList() else local.reminder_times.split(","),
                    startDate = local.start_date,
                    endDate = local.end_date,
                    instructions = local.instructions,
                    isActive = local.is_active == 1L
                )
                upsertRemote("medications", domain)
                completeUpsertAtomically(item) {
                    db.petioDatabaseQueries.updateMedicationSyncStatus("SYNCED", item.entity_id)
                }
            }
            else -> {
                db.petioDatabaseQueries.deletePendingSync(item.id)
            }
        }
    }

    private suspend inline fun <reified T : Any> upsertRemote(table: String, entity: T) {
        val override = remoteUpsertOverride
        if (override != null) {
            override.invoke(table, entity)
            return
        }
        val c = client ?: return
        c.postgrest[table].upsert(entity)
    }

    private suspend fun deleteRemote(table: String, entityId: String) {
        val override = remoteDeleteOverride
        if (override != null) {
            override.invoke(table, entityId)
            return
        }
        val c = client ?: return
        c.postgrest[table].delete {
            filter { eq("id", entityId) }
        }
    }

    companion object {
        private val KNOWN_TABLES = setOf(
            "pets",
            "meal_logs",
            "activity_logs",
            "bathroom_logs",
            "mood_logs",
            "weight_logs",
            "vaccinations",
            "vet_visits",
            "medications"
        )
    }
}
