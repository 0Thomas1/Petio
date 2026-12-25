package dev.thomascheng.petio.petio.data.medical

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.benasher44.uuid.uuid4
import dev.thomascheng.petio.petio.data.supabase.hasAuthenticatedSession
import dev.thomascheng.petio.petio.db.PetioDatabase
import dev.thomascheng.petio.petio.domain.models.Vaccination
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import dev.thomascheng.petio.petio.util.currentEpochMillis
import kotlin.time.Duration.Companion.hours

class VaccinationRepository(
    private val db: PetioDatabase,
    private val client: SupabaseClient?
) {

    fun observeVaccinations(petId: String): Flow<List<Vaccination>> {
        return db.petioDatabaseQueries.selectVaccinationsByPet(petId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list ->
                list.map {
                    Vaccination(
                        id = it.id,
                        petId = it.pet_id,
                        name = it.name,
                        administeredDate = it.administered_date,
                        nextDueDate = it.next_due_date,
                        clinicName = it.clinic_name,
                        documentPath = it.document_path
                    )
                }
            }
    }

    suspend fun recordVaccination(
        petId: String,
        name: String,
        administeredDate: String,
        nextDueDate: String? = null,
        clinicName: String? = null,
        documentPath: String? = null
    ): Vaccination = withContext(Dispatchers.Default) {
        val id = uuid4().toString()
        val pendingId = uuid4().toString()
        val nowMs = currentEpochMillis()

        db.transaction {
            val ownerId = db.petioDatabaseQueries.selectPetById(petId).executeAsOneOrNull()?.owner_id ?: "legacy_unknown"
            db.petioDatabaseQueries.insertVaccination(
                id = id,
                pet_id = petId,
                name = name,
                administered_date = administeredDate,
                next_due_date = nextDueDate,
                clinic_name = clinicName,
                document_path = documentPath,
                sync_status = "PENDING"
            )
            db.petioDatabaseQueries.insertPendingSync(
                id = pendingId,
                entity_type = "vaccinations",
                entity_id = id,
                action = "INSERT",
                timestamp = nowMs,
                owner_id = ownerId
            )
        }

        val record = Vaccination(
            id = id,
            petId = petId,
            name = name,
            administeredDate = administeredDate,
            nextDueDate = nextDueDate,
            clinicName = clinicName,
            documentPath = documentPath
        )

        if (client != null && client.hasAuthenticatedSession()) {
            runCatching {
                client.postgrest["vaccinations"].insert(record)
                db.transaction {
                    if (db.petioDatabaseQueries.countOtherPendingSyncForEntity("vaccinations", id, pendingId).executeAsOne() == 0L) {
                        db.petioDatabaseQueries.updateVaccinationSyncStatus("SYNCED", id)
                    }
                    db.petioDatabaseQueries.deletePendingSync(pendingId)
                }
            }
        }

        record
    }

    suspend fun pullVaccinationsFromCloud(petId: String): Result<Unit> = withContext(Dispatchers.Default) {
        val c = client ?: return@withContext Result.failure(IllegalStateException("SupabaseClient not configured"))
        runCatching {
            val remote = c.postgrest["vaccinations"].select {
                filter { eq("pet_id", petId) }
            }.decodeList<Vaccination>()

            remote.forEach { item ->
                val local = db.petioDatabaseQueries.selectVaccinationById(item.id).executeAsOneOrNull()
                if (local == null || local.sync_status != "PENDING") {
                    db.petioDatabaseQueries.insertVaccination(
                        id = item.id,
                        pet_id = item.petId,
                        name = item.name,
                        administered_date = item.administeredDate,
                        next_due_date = item.nextDueDate,
                        clinic_name = item.clinicName,
                        document_path = item.documentPath,
                        sync_status = "SYNCED"
                    )
                }
            }
        }
    }

    suspend fun getSignedDocumentUrl(documentPath: String): Result<String> = runCatching {
        val c = client ?: error("SupabaseClient not configured")
        c.storage.from("medical-records").createSignedUrl(documentPath, 1.hours)
    }
}
