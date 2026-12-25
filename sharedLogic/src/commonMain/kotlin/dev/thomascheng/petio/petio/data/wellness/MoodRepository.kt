package dev.thomascheng.petio.petio.data.wellness

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.benasher44.uuid.uuid4
import dev.thomascheng.petio.petio.data.supabase.authenticatedUserIdOrNull
import dev.thomascheng.petio.petio.data.supabase.hasAuthenticatedSession
import dev.thomascheng.petio.petio.db.PetioDatabase
import dev.thomascheng.petio.petio.domain.models.MoodLog
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import dev.thomascheng.petio.petio.util.currentEpochMillis
import dev.thomascheng.petio.petio.util.currentIsoTimestamp

class MoodRepository(
    private val db: PetioDatabase,
    private val client: SupabaseClient?
) {

    fun observeMoodLogs(petId: String): Flow<List<MoodLog>> {
        return db.petioDatabaseQueries.selectMoodLogsByPet(petId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list ->
                list.map {
                    MoodLog(
                        id = it.id,
                        petId = it.pet_id,
                        energyLevel = it.energy_level,
                        mood = it.mood,
                        loggedAt = it.logged_at,
                        notes = it.notes
                    )
                }
            }
    }

    suspend fun logMood(
        petId: String,
        energyLevel: String,
        mood: String,
        notes: String? = null,
        loggedAt: String = currentIsoTimestamp()
    ): MoodLog = withContext(Dispatchers.Default) {
        val id = uuid4().toString()
        val pendingId = uuid4().toString()
        val nowMs = currentEpochMillis()

        db.transaction {
            val ownerId = db.petioDatabaseQueries.selectPetById(petId).executeAsOneOrNull()?.owner_id ?: "legacy_unknown"
            db.petioDatabaseQueries.insertMoodLog(
                id = id,
                pet_id = petId,
                energy_level = energyLevel,
                mood = mood,
                logged_at = loggedAt,
                notes = notes,
                sync_status = "PENDING"
            )
            db.petioDatabaseQueries.insertPendingSync(
                id = pendingId,
                entity_type = "mood_logs",
                entity_id = id,
                action = "INSERT",
                timestamp = nowMs,
                owner_id = ownerId
            )
        }

        val log = MoodLog(
            id = id,
            petId = petId,
            energyLevel = energyLevel,
            mood = mood,
            loggedAt = loggedAt,
            notes = notes
        )

        if (client != null && client.hasAuthenticatedSession()) {
            runCatching {
                client.postgrest["mood_logs"].insert(log)
                db.transaction {
                    if (db.petioDatabaseQueries.countOtherPendingSyncForEntity("mood_logs", id, pendingId).executeAsOne() == 0L) {
                        db.petioDatabaseQueries.updateMoodLogSyncStatus("SYNCED", id)
                    }
                    db.petioDatabaseQueries.deletePendingSync(pendingId)
                }
            }
        }

        log
    }

    suspend fun deleteMood(id: String) = withContext(Dispatchers.Default) {
        val pendingId = uuid4().toString()
        val nowMs = currentEpochMillis()
        var hasPriorPending = true
        var resolvedOwnerId = "legacy_unknown"
        db.transaction {
            val petId = db.petioDatabaseQueries.selectMoodLogById(id).executeAsOneOrNull()?.pet_id
            resolvedOwnerId = petId?.let { db.petioDatabaseQueries.selectPetById(it).executeAsOneOrNull()?.owner_id } ?: "legacy_unknown"
            db.petioDatabaseQueries.deleteMoodLogById(id)
            db.petioDatabaseQueries.insertPendingSync(
                id = pendingId,
                entity_type = "mood_logs",
                entity_id = id,
                action = "DELETE",
                timestamp = nowMs,
                owner_id = resolvedOwnerId
            )
            hasPriorPending = db.petioDatabaseQueries
                .countOtherPendingSyncForEntity("mood_logs", id, pendingId)
                .executeAsOne() > 0L
        }
        if (!hasPriorPending && client != null && client.authenticatedUserIdOrNull() == resolvedOwnerId) {
            runCatching {
                client.postgrest["mood_logs"].delete {
                    filter { eq("id", id) }
                }
                db.petioDatabaseQueries.deletePendingSync(pendingId)
            }
        }
    }

    suspend fun pullMoodLogsFromCloud(petId: String): Result<Unit> = withContext(Dispatchers.Default) {
        val c = client ?: return@withContext Result.failure(IllegalStateException("SupabaseClient not configured"))
        runCatching {
            val remote = c.postgrest["mood_logs"].select {
                filter {
                    eq("pet_id", petId)
                }
            }.decodeList<MoodLog>()

            remote.forEach { item ->
                val local = db.petioDatabaseQueries.selectMoodLogById(item.id).executeAsOneOrNull()
                if (local == null || local.sync_status != "PENDING") {
                    db.petioDatabaseQueries.insertMoodLog(
                        id = item.id,
                        pet_id = item.petId,
                        energy_level = item.energyLevel,
                        mood = item.mood,
                        logged_at = item.loggedAt,
                        notes = item.notes,
                        sync_status = "SYNCED"
                    )
                }
            }
        }
    }
}
