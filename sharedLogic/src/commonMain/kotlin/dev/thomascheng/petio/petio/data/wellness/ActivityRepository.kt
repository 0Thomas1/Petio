package dev.thomascheng.petio.petio.data.wellness

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.benasher44.uuid.uuid4
import dev.thomascheng.petio.petio.data.supabase.authenticatedUserIdOrNull
import dev.thomascheng.petio.petio.data.supabase.hasAuthenticatedSession
import dev.thomascheng.petio.petio.db.PetioDatabase
import dev.thomascheng.petio.petio.domain.models.ActivityLog
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import dev.thomascheng.petio.petio.util.currentEpochMillis
import dev.thomascheng.petio.petio.util.currentIsoTimestamp

class ActivityRepository(
    private val db: PetioDatabase,
    private val client: SupabaseClient?
) {

    fun observeActivityLogs(petId: String): Flow<List<ActivityLog>> {
        return db.petioDatabaseQueries.selectActivityLogsByPet(petId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list ->
                list.map {
                    ActivityLog(
                        id = it.id,
                        petId = it.pet_id,
                        activityType = it.activity_type,
                        durationMinutes = it.duration_minutes.toInt(),
                        loggedAt = it.logged_at,
                        notes = it.notes
                    )
                }
            }
    }

    suspend fun logActivity(
        petId: String,
        activityType: String,
        durationMinutes: Int,
        notes: String? = null,
        loggedAt: String = currentIsoTimestamp()
    ): ActivityLog = withContext(Dispatchers.Default) {
        val id = uuid4().toString()
        val pendingId = uuid4().toString()
        val nowMs = currentEpochMillis()

        db.transaction {
            val ownerId = db.petioDatabaseQueries.selectPetById(petId).executeAsOneOrNull()?.owner_id ?: "legacy_unknown"
            db.petioDatabaseQueries.insertActivityLog(
                id = id,
                pet_id = petId,
                activity_type = activityType,
                duration_minutes = durationMinutes.toLong(),
                logged_at = loggedAt,
                notes = notes,
                sync_status = "PENDING"
            )
            db.petioDatabaseQueries.insertPendingSync(
                id = pendingId,
                entity_type = "activity_logs",
                entity_id = id,
                action = "INSERT",
                timestamp = nowMs,
                owner_id = ownerId
            )
        }

        val log = ActivityLog(
            id = id,
            petId = petId,
            activityType = activityType,
            durationMinutes = durationMinutes,
            loggedAt = loggedAt,
            notes = notes
        )

        if (client != null && client.hasAuthenticatedSession()) {
            runCatching {
                client.postgrest["activity_logs"].insert(log)
                db.transaction {
                    if (db.petioDatabaseQueries.countOtherPendingSyncForEntity("activity_logs", id, pendingId).executeAsOne() == 0L) {
                        db.petioDatabaseQueries.updateActivityLogSyncStatus("SYNCED", id)
                    }
                    db.petioDatabaseQueries.deletePendingSync(pendingId)
                }
            }
        }

        log
    }

    suspend fun deleteActivity(id: String) = withContext(Dispatchers.Default) {
        val pendingId = uuid4().toString()
        val nowMs = currentEpochMillis()
        var hasPriorPending = true
        var resolvedOwnerId = "legacy_unknown"
        db.transaction {
            val petId = db.petioDatabaseQueries.selectActivityLogById(id).executeAsOneOrNull()?.pet_id
            resolvedOwnerId = petId?.let { db.petioDatabaseQueries.selectPetById(it).executeAsOneOrNull()?.owner_id } ?: "legacy_unknown"
            db.petioDatabaseQueries.deleteActivityLogById(id)
            db.petioDatabaseQueries.insertPendingSync(
                id = pendingId,
                entity_type = "activity_logs",
                entity_id = id,
                action = "DELETE",
                timestamp = nowMs,
                owner_id = resolvedOwnerId
            )
            hasPriorPending = db.petioDatabaseQueries
                .countOtherPendingSyncForEntity("activity_logs", id, pendingId)
                .executeAsOne() > 0L
        }
        if (!hasPriorPending && client != null && client.authenticatedUserIdOrNull() == resolvedOwnerId) {
            runCatching {
                client.postgrest["activity_logs"].delete {
                    filter { eq("id", id) }
                }
                db.petioDatabaseQueries.deletePendingSync(pendingId)
            }
        }
    }

    suspend fun pullActivitiesFromCloud(petId: String): Result<Unit> = withContext(Dispatchers.Default) {
        val c = client ?: return@withContext Result.failure(IllegalStateException("SupabaseClient not configured"))
        runCatching {
            val remote = c.postgrest["activity_logs"].select {
                filter {
                    eq("pet_id", petId)
                }
            }.decodeList<ActivityLog>()

            remote.forEach { item ->
                val local = db.petioDatabaseQueries.selectActivityLogById(item.id).executeAsOneOrNull()
                if (local == null || local.sync_status != "PENDING") {
                    db.petioDatabaseQueries.insertActivityLog(
                        id = item.id,
                        pet_id = item.petId,
                        activity_type = item.activityType,
                        duration_minutes = item.durationMinutes.toLong(),
                        logged_at = item.loggedAt,
                        notes = item.notes,
                        sync_status = "SYNCED"
                    )
                }
            }
        }
    }
}
