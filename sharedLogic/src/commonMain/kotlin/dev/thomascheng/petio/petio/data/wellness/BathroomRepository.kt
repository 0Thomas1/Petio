package dev.thomascheng.petio.petio.data.wellness

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.benasher44.uuid.uuid4
import dev.thomascheng.petio.petio.data.supabase.authenticatedUserIdOrNull
import dev.thomascheng.petio.petio.data.supabase.hasAuthenticatedSession
import dev.thomascheng.petio.petio.db.PetioDatabase
import dev.thomascheng.petio.petio.domain.models.BathroomLog
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import dev.thomascheng.petio.petio.util.currentEpochMillis
import dev.thomascheng.petio.petio.util.currentIsoTimestamp

class BathroomRepository(
    private val db: PetioDatabase,
    private val client: SupabaseClient?
) {

    fun observeBathroomLogs(petId: String): Flow<List<BathroomLog>> {
        return db.petioDatabaseQueries.selectBathroomLogsByPet(petId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list ->
                list.map {
                    BathroomLog(
                        id = it.id,
                        petId = it.pet_id,
                        eliminationType = it.elimination_type,
                        stoolScore = it.stool_score,
                        hasAbnormality = it.has_abnormality == 1L,
                        loggedAt = it.logged_at,
                        notes = it.notes
                    )
                }
            }
    }

    suspend fun logBathroom(
        petId: String,
        eliminationType: String,
        stoolScore: String? = null,
        hasAbnormality: Boolean = false,
        notes: String? = null,
        loggedAt: String = currentIsoTimestamp()
    ): BathroomLog = withContext(Dispatchers.Default) {
        val id = uuid4().toString()
        val pendingId = uuid4().toString()
        val nowMs = currentEpochMillis()

        db.transaction {
            val ownerId = db.petioDatabaseQueries.selectPetById(petId).executeAsOneOrNull()?.owner_id ?: "legacy_unknown"
            db.petioDatabaseQueries.insertBathroomLog(
                id = id,
                pet_id = petId,
                elimination_type = eliminationType,
                stool_score = stoolScore,
                has_abnormality = if (hasAbnormality) 1L else 0L,
                logged_at = loggedAt,
                notes = notes,
                sync_status = "PENDING"
            )
            db.petioDatabaseQueries.insertPendingSync(
                id = pendingId,
                entity_type = "bathroom_logs",
                entity_id = id,
                action = "INSERT",
                timestamp = nowMs,
                owner_id = ownerId
            )
        }

        val log = BathroomLog(
            id = id,
            petId = petId,
            eliminationType = eliminationType,
            stoolScore = stoolScore,
            hasAbnormality = hasAbnormality,
            loggedAt = loggedAt,
            notes = notes
        )

        if (client != null && client.hasAuthenticatedSession()) {
            runCatching {
                client.postgrest["bathroom_logs"].insert(log)
                db.transaction {
                    if (db.petioDatabaseQueries.countOtherPendingSyncForEntity("bathroom_logs", id, pendingId).executeAsOne() == 0L) {
                        db.petioDatabaseQueries.updateBathroomLogSyncStatus("SYNCED", id)
                    }
                    db.petioDatabaseQueries.deletePendingSync(pendingId)
                }
            }
        }

        log
    }

    suspend fun deleteBathroom(id: String) = withContext(Dispatchers.Default) {
        val pendingId = uuid4().toString()
        val nowMs = currentEpochMillis()
        var hasPriorPending = true
        var resolvedOwnerId = "legacy_unknown"
        db.transaction {
            val petId = db.petioDatabaseQueries.selectBathroomLogById(id).executeAsOneOrNull()?.pet_id
            resolvedOwnerId = petId?.let { db.petioDatabaseQueries.selectPetById(it).executeAsOneOrNull()?.owner_id } ?: "legacy_unknown"
            db.petioDatabaseQueries.deleteBathroomLogById(id)
            db.petioDatabaseQueries.insertPendingSync(
                id = pendingId,
                entity_type = "bathroom_logs",
                entity_id = id,
                action = "DELETE",
                timestamp = nowMs,
                owner_id = resolvedOwnerId
            )
            hasPriorPending = db.petioDatabaseQueries
                .countOtherPendingSyncForEntity("bathroom_logs", id, pendingId)
                .executeAsOne() > 0L
        }
        if (!hasPriorPending && client != null && client.authenticatedUserIdOrNull() == resolvedOwnerId) {
            runCatching {
                client.postgrest["bathroom_logs"].delete {
                    filter { eq("id", id) }
                }
                db.petioDatabaseQueries.deletePendingSync(pendingId)
            }
        }
    }

    suspend fun pullBathroomLogsFromCloud(petId: String): Result<Unit> = withContext(Dispatchers.Default) {
        val c = client ?: return@withContext Result.failure(IllegalStateException("SupabaseClient not configured"))
        runCatching {
            val remote = c.postgrest["bathroom_logs"].select {
                filter {
                    eq("pet_id", petId)
                }
            }.decodeList<BathroomLog>()

            remote.forEach { item ->
                val local = db.petioDatabaseQueries.selectBathroomLogById(item.id).executeAsOneOrNull()
                if (local == null || local.sync_status != "PENDING") {
                    db.petioDatabaseQueries.insertBathroomLog(
                        id = item.id,
                        pet_id = item.petId,
                        elimination_type = item.eliminationType,
                        stool_score = item.stoolScore,
                        has_abnormality = if (item.hasAbnormality) 1L else 0L,
                        logged_at = item.loggedAt,
                        notes = item.notes,
                        sync_status = "SYNCED"
                    )
                }
            }
        }
    }
}
