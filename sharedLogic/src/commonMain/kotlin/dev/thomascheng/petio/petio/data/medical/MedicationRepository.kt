package dev.thomascheng.petio.petio.data.medical

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.benasher44.uuid.uuid4
import dev.thomascheng.petio.petio.data.supabase.hasAuthenticatedSession
import dev.thomascheng.petio.petio.db.PetioDatabase
import dev.thomascheng.petio.petio.domain.models.Medication
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock

class MedicationRepository(
    private val db: PetioDatabase,
    private val client: SupabaseClient?
) {

    fun observeActiveMedications(petId: String): Flow<List<Medication>> {
        return db.petioDatabaseQueries.selectActiveMedicationsByPet(petId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list ->
                list.map {
                    Medication(
                        id = it.id,
                        petId = it.pet_id,
                        name = it.name,
                        dosage = it.dosage,
                        frequency = it.frequency,
                        reminderTimes = if (it.reminder_times.isBlank()) emptyList() else it.reminder_times.split(","),
                        startDate = it.start_date,
                        endDate = it.end_date,
                        instructions = it.instructions,
                        isActive = it.is_active == 1L
                    )
                }
            }
    }

    suspend fun addMedication(
        petId: String,
        name: String,
        dosage: String,
        frequency: String,
        reminderTimes: List<String>,
        startDate: String,
        endDate: String? = null,
        instructions: String? = null
    ): Medication = withContext(Dispatchers.Default) {
        val id = uuid4().toString()
        val pendingId = uuid4().toString()
        val nowMs = Clock.System.now().toEpochMilliseconds()

        db.transaction {
            val ownerId = db.petioDatabaseQueries.selectPetById(petId).executeAsOneOrNull()?.owner_id ?: "legacy_unknown"
            db.petioDatabaseQueries.insertMedication(
                id = id,
                pet_id = petId,
                name = name,
                dosage = dosage,
                frequency = frequency,
                reminder_times = reminderTimes.joinToString(","),
                start_date = startDate,
                end_date = endDate,
                instructions = instructions,
                is_active = 1L,
                sync_status = "PENDING"
            )
            db.petioDatabaseQueries.insertPendingSync(
                id = pendingId,
                entity_type = "medications",
                entity_id = id,
                action = "INSERT",
                timestamp = nowMs,
                owner_id = ownerId
            )
        }

        val medication = Medication(
            id = id,
            petId = petId,
            name = name,
            dosage = dosage,
            frequency = frequency,
            reminderTimes = reminderTimes,
            startDate = startDate,
            endDate = endDate,
            instructions = instructions,
            isActive = true
        )

        if (client != null && client.hasAuthenticatedSession()) {
            runCatching {
                client.postgrest["medications"].insert(medication)
                db.transaction {
                    if (db.petioDatabaseQueries.countOtherPendingSyncForEntity("medications", id, pendingId).executeAsOne() == 0L) {
                        db.petioDatabaseQueries.updateMedicationSyncStatus(
                            sync_status = "SYNCED",
                            id = id
                        )
                    }
                    db.petioDatabaseQueries.deletePendingSync(pendingId)
                }
            }
        }

        medication
    }

    suspend fun setMedicationActive(id: String, isActive: Boolean) = withContext(Dispatchers.Default) {
        val nowMs = Clock.System.now().toEpochMilliseconds()
        val pendingId = uuid4().toString()
        var hasPriorPending = true

        db.transaction {
            val existingPetId = db.petioDatabaseQueries.selectMedicationById(id).executeAsOneOrNull()?.pet_id
            val ownerId = existingPetId?.let { db.petioDatabaseQueries.selectPetById(it).executeAsOneOrNull()?.owner_id } ?: "legacy_unknown"
            db.petioDatabaseQueries.updateMedicationActiveStatus(
                is_active = if (isActive) 1L else 0L,
                sync_status = "PENDING",
                id = id
            )
            db.petioDatabaseQueries.insertPendingSync(
                id = pendingId,
                entity_type = "medications",
                entity_id = id,
                action = "UPDATE",
                timestamp = nowMs,
                owner_id = ownerId
            )
            hasPriorPending = db.petioDatabaseQueries
                .countOtherPendingSyncForEntity("medications", id, pendingId)
                .executeAsOne() > 0L
        }

        if (!hasPriorPending && client != null && client.hasAuthenticatedSession()) {
            runCatching {
                val updated = client.postgrest["medications"].update(mapOf("is_active" to isActive)) {
                    select(Columns.list("id"))
                    filter {
                        eq("id", id)
                    }
                }
                if (updated.data.contains(id)) {
                    db.transaction {
                        if (db.petioDatabaseQueries.countOtherPendingSyncForEntity("medications", id, pendingId).executeAsOne() == 0L) {
                            db.petioDatabaseQueries.updateMedicationSyncStatus(
                                sync_status = "SYNCED",
                                id = id
                            )
                        }
                        db.petioDatabaseQueries.deletePendingSync(pendingId)
                    }
                }
            }
        }
    }

    suspend fun pullMedicationsFromCloud(petId: String): Result<Unit> = withContext(Dispatchers.Default) {
        val c = client ?: return@withContext Result.failure(IllegalStateException("SupabaseClient not configured"))
        runCatching {
            val remote = c.postgrest["medications"].select {
                filter {
                    eq("pet_id", petId)
                }
            }.decodeList<Medication>()

            remote.forEach { item ->
                val local = db.petioDatabaseQueries.selectMedicationById(item.id).executeAsOneOrNull()
                if (local == null || local.sync_status != "PENDING") {
                    db.petioDatabaseQueries.insertMedication(
                        id = item.id,
                        pet_id = item.petId,
                        name = item.name,
                        dosage = item.dosage,
                        frequency = item.frequency,
                        reminder_times = item.reminderTimes.joinToString(","),
                        start_date = item.startDate,
                        end_date = item.endDate,
                        instructions = item.instructions,
                        is_active = if (item.isActive) 1L else 0L,
                        sync_status = "SYNCED"
                    )
                }
            }
        }
    }
}
