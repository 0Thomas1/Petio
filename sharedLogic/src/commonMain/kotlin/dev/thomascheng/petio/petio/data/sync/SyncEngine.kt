package dev.thomascheng.petio.petio.data.sync

import dev.thomascheng.petio.petio.data.pets.toDomain
import dev.thomascheng.petio.petio.db.Pending_sync
import dev.thomascheng.petio.petio.db.PetioDatabase
import dev.thomascheng.petio.petio.domain.models.ActivityLog
import dev.thomascheng.petio.petio.domain.models.BathroomLog
import dev.thomascheng.petio.petio.domain.models.MealLog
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
    internal var remoteUpsertOverride: (suspend (String, Any) -> Unit)? = null

    private fun currentSessionOrNull(): Any? {
        return sessionProvider?.invoke() ?: runCatching { client?.auth?.currentSessionOrNull() }.getOrNull()
    }

    suspend fun flushPendingSync(): Result<Int> = withContext(Dispatchers.Default) {
        mutex.withLock {
            runCatching {
                if (networkMonitor != null && !networkMonitor.isOnline.value) {
                    return@runCatching 0
                }

                if (client != null && currentSessionOrNull() == null) {
                    // Guest mode: preserve queue without remote calls
                    return@runCatching 0
                }

                val pendingList = db.petioDatabaseQueries.selectPendingSync().executeAsList()
                var processed = 0

                for (item in pendingList) {
                    processPendingItem(item)
                    processed++
                }

                processed
            }
        }
    }

    private suspend fun processPendingItem(item: Pending_sync) {
        when (item.entity_type) {
            "pets" -> {
                val local = db.petioDatabaseQueries.selectPetById(item.entity_id).executeAsOneOrNull()
                if (local == null) {
                    // Orphaned entity: purge from queue
                    db.petioDatabaseQueries.deletePendingSync(item.id)
                    return
                }
                if (local.sync_status == "SYNCED") {
                    // Pre-check: already synced, clean from queue without remote call
                    db.petioDatabaseQueries.deletePendingSync(item.id)
                    return
                }
                val domain = local.toDomain()
                upsertRemote("pets", domain)
                db.petioDatabaseQueries.updatePetSyncStatus("SYNCED", item.entity_id)
                db.petioDatabaseQueries.deletePendingSync(item.id)
            }
            "meal_logs" -> {
                val local = db.petioDatabaseQueries.selectMealLogById(item.entity_id).executeAsOneOrNull()
                if (local == null) {
                    db.petioDatabaseQueries.deletePendingSync(item.id)
                    return
                }
                if (local.sync_status == "SYNCED") {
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
                db.petioDatabaseQueries.updateMealLogSyncStatus("SYNCED", item.entity_id)
                db.petioDatabaseQueries.deletePendingSync(item.id)
            }
            "activity_logs" -> {
                val local = db.petioDatabaseQueries.selectActivityLogById(item.entity_id).executeAsOneOrNull()
                if (local == null) {
                    db.petioDatabaseQueries.deletePendingSync(item.id)
                    return
                }
                if (local.sync_status == "SYNCED") {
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
                db.petioDatabaseQueries.updateActivityLogSyncStatus("SYNCED", item.entity_id)
                db.petioDatabaseQueries.deletePendingSync(item.id)
            }
            "bathroom_logs" -> {
                val local = db.petioDatabaseQueries.selectBathroomLogById(item.entity_id).executeAsOneOrNull()
                if (local == null) {
                    db.petioDatabaseQueries.deletePendingSync(item.id)
                    return
                }
                if (local.sync_status == "SYNCED") {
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
                db.petioDatabaseQueries.updateBathroomLogSyncStatus("SYNCED", item.entity_id)
                db.petioDatabaseQueries.deletePendingSync(item.id)
            }
            "mood_logs" -> {
                val local = db.petioDatabaseQueries.selectMoodLogById(item.entity_id).executeAsOneOrNull()
                if (local == null) {
                    db.petioDatabaseQueries.deletePendingSync(item.id)
                    return
                }
                if (local.sync_status == "SYNCED") {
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
                db.petioDatabaseQueries.updateMoodLogSyncStatus("SYNCED", item.entity_id)
                db.petioDatabaseQueries.deletePendingSync(item.id)
            }
            "weight_logs" -> {
                val local = db.petioDatabaseQueries.selectWeightLogById(item.entity_id).executeAsOneOrNull()
                if (local == null) {
                    db.petioDatabaseQueries.deletePendingSync(item.id)
                    return
                }
                if (local.sync_status == "SYNCED") {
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
                db.petioDatabaseQueries.updateWeightLogSyncStatus("SYNCED", item.entity_id)
                db.petioDatabaseQueries.deletePendingSync(item.id)
            }
            "vaccinations" -> {
                val local = db.petioDatabaseQueries.selectVaccinationById(item.entity_id).executeAsOneOrNull()
                if (local == null) {
                    db.petioDatabaseQueries.deletePendingSync(item.id)
                    return
                }
                if (local.sync_status == "SYNCED") {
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
                db.petioDatabaseQueries.updateVaccinationSyncStatus("SYNCED", item.entity_id)
                db.petioDatabaseQueries.deletePendingSync(item.id)
            }
            "vet_visits" -> {
                val local = db.petioDatabaseQueries.selectVetVisitById(item.entity_id).executeAsOneOrNull()
                if (local == null) {
                    db.petioDatabaseQueries.deletePendingSync(item.id)
                    return
                }
                if (local.sync_status == "SYNCED") {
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
                db.petioDatabaseQueries.updateVetVisitSyncStatus("SYNCED", item.entity_id)
                db.petioDatabaseQueries.deletePendingSync(item.id)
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
}
