package dev.thomascheng.petio.petio.data.medical

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.benasher44.uuid.uuid4
import dev.thomascheng.petio.petio.data.supabase.hasAuthenticatedSession
import dev.thomascheng.petio.petio.db.PetioDatabase
import dev.thomascheng.petio.petio.domain.models.WeightLog
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import dev.thomascheng.petio.petio.util.currentEpochMillis
import dev.thomascheng.petio.petio.util.currentIsoTimestamp

class WeightRepository(
    private val db: PetioDatabase,
    private val client: SupabaseClient?
) {

    fun observeWeightLogs(petId: String): Flow<List<WeightLog>> {
        return db.petioDatabaseQueries.selectWeightLogsByPet(petId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list ->
                list.map {
                    WeightLog(
                        id = it.id,
                        petId = it.pet_id,
                        weight = it.weight,
                        loggedAt = it.logged_at,
                        notes = it.notes
                    )
                }
            }
    }

    suspend fun logWeight(
        petId: String,
        weight: Double,
        notes: String? = null,
        loggedAt: String = currentIsoTimestamp()
    ): WeightLog = withContext(Dispatchers.Default) {
        val id = uuid4().toString()
        val pendingId = uuid4().toString()
        val nowMs = currentEpochMillis()

        db.transaction {
            val ownerId = db.petioDatabaseQueries.selectPetById(petId).executeAsOneOrNull()?.owner_id ?: "legacy_unknown"
            db.petioDatabaseQueries.insertWeightLog(
                id = id,
                pet_id = petId,
                weight = weight,
                logged_at = loggedAt,
                notes = notes,
                sync_status = "PENDING"
            )
            db.petioDatabaseQueries.insertPendingSync(
                id = pendingId,
                entity_type = "weight_logs",
                entity_id = id,
                action = "INSERT",
                timestamp = nowMs,
                owner_id = ownerId
            )
        }

        val log = WeightLog(
            id = id,
            petId = petId,
            weight = weight,
            loggedAt = loggedAt,
            notes = notes
        )

        if (client != null && client.hasAuthenticatedSession()) {
            runCatching {
                client.postgrest["weight_logs"].insert(log)
                db.transaction {
                    if (db.petioDatabaseQueries.countOtherPendingSyncForEntity("weight_logs", id, pendingId).executeAsOne() == 0L) {
                        db.petioDatabaseQueries.updateWeightLogSyncStatus("SYNCED", id)
                    }
                    db.petioDatabaseQueries.deletePendingSync(pendingId)
                }
            }
        }

        log
    }

    suspend fun pullWeightsFromCloud(petId: String): Result<Unit> = withContext(Dispatchers.Default) {
        val c = client ?: return@withContext Result.failure(IllegalStateException("SupabaseClient not configured"))
        runCatching {
            val remote = c.postgrest["weight_logs"].select {
                filter {
                    eq("pet_id", petId)
                }
            }.decodeList<WeightLog>()

            remote.forEach { item ->
                val local = db.petioDatabaseQueries.selectWeightLogById(item.id).executeAsOneOrNull()
                if (local == null || local.sync_status != "PENDING") {
                    db.petioDatabaseQueries.insertWeightLog(
                        id = item.id,
                        pet_id = item.petId,
                        weight = item.weight,
                        logged_at = item.loggedAt,
                        notes = item.notes,
                        sync_status = "SYNCED"
                    )
                }
            }
        }
    }
}
