package dev.thomascheng.petio.petio.data.medical

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.benasher44.uuid.uuid4
import dev.thomascheng.petio.petio.data.supabase.hasAuthenticatedSession
import dev.thomascheng.petio.petio.db.PetioDatabase
import dev.thomascheng.petio.petio.domain.models.VetVisit
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import dev.thomascheng.petio.petio.util.currentEpochMillis
import kotlin.time.Duration.Companion.hours

class VetVisitRepository(
    private val db: PetioDatabase,
    private val client: SupabaseClient?
) {

    fun observeVetVisits(petId: String): Flow<List<VetVisit>> {
        return db.petioDatabaseQueries.selectVetVisitsByPet(petId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list ->
                list.map {
                    VetVisit(
                        id = it.id,
                        petId = it.pet_id,
                        visitDate = it.visit_date,
                        clinicName = it.clinic_name,
                        veterinarian = it.veterinarian,
                        visitType = it.visit_type,
                        diagnosis = it.diagnosis,
                        notes = it.notes,
                        cost = it.cost,
                        invoicePath = it.invoice_path,
                        documentPath = it.document_path
                    )
                }
            }
    }

    suspend fun recordVetVisit(
        petId: String,
        visitDate: String,
        clinicName: String,
        veterinarian: String? = null,
        visitType: String,
        diagnosis: String? = null,
        notes: String? = null,
        cost: Double? = null,
        invoicePath: String? = null,
        documentPath: String? = null
    ): VetVisit = withContext(Dispatchers.Default) {
        val id = uuid4().toString()
        val pendingId = uuid4().toString()
        val nowMs = currentEpochMillis()

        db.transaction {
            val ownerId = db.petioDatabaseQueries.selectPetById(petId).executeAsOneOrNull()?.owner_id ?: "legacy_unknown"
            db.petioDatabaseQueries.insertVetVisit(
                id = id,
                pet_id = petId,
                visit_date = visitDate,
                clinic_name = clinicName,
                veterinarian = veterinarian,
                visit_type = visitType,
                diagnosis = diagnosis,
                notes = notes,
                cost = cost,
                invoice_path = invoicePath,
                document_path = documentPath,
                sync_status = "PENDING"
            )
            db.petioDatabaseQueries.insertPendingSync(
                id = pendingId,
                entity_type = "vet_visits",
                entity_id = id,
                action = "INSERT",
                timestamp = nowMs,
                owner_id = ownerId
            )
        }

        val visit = VetVisit(
            id = id,
            petId = petId,
            visitDate = visitDate,
            clinicName = clinicName,
            veterinarian = veterinarian,
            visitType = visitType,
            diagnosis = diagnosis,
            notes = notes,
            cost = cost,
            invoicePath = invoicePath,
            documentPath = documentPath
        )

        if (client != null && client.hasAuthenticatedSession()) {
            runCatching {
                client.postgrest["vet_visits"].insert(visit)
                db.transaction {
                    if (db.petioDatabaseQueries.countOtherPendingSyncForEntity("vet_visits", id, pendingId).executeAsOne() == 0L) {
                        db.petioDatabaseQueries.updateVetVisitSyncStatus("SYNCED", id)
                    }
                    db.petioDatabaseQueries.deletePendingSync(pendingId)
                }
            }
        }

        visit
    }

    suspend fun pullVetVisitsFromCloud(petId: String): Result<Unit> = withContext(Dispatchers.Default) {
        val c = client ?: return@withContext Result.failure(IllegalStateException("SupabaseClient not configured"))
        runCatching {
            val remote = c.postgrest["vet_visits"].select {
                filter { eq("pet_id", petId) }
            }.decodeList<VetVisit>()

            remote.forEach { item ->
                val local = db.petioDatabaseQueries.selectVetVisitById(item.id).executeAsOneOrNull()
                if (local == null || local.sync_status != "PENDING") {
                    db.petioDatabaseQueries.insertVetVisit(
                        id = item.id,
                        pet_id = item.petId,
                        visit_date = item.visitDate,
                        clinic_name = item.clinicName,
                        veterinarian = item.veterinarian,
                        visit_type = item.visitType,
                        diagnosis = item.diagnosis,
                        notes = item.notes,
                        cost = item.cost,
                        invoice_path = item.invoicePath,
                        document_path = item.documentPath,
                        sync_status = "SYNCED"
                    )
                }
            }
        }
    }

    suspend fun getSignedInvoiceUrl(invoicePath: String): Result<String> = runCatching {
        val c = client ?: error("SupabaseClient not configured")
        c.storage.from("medical-records").createSignedUrl(invoicePath, 1.hours)
    }
}
