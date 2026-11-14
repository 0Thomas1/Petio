package dev.thomascheng.petio.petio.data.wellness

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.benasher44.uuid.uuid4
import dev.thomascheng.petio.petio.db.PetioDatabase
import dev.thomascheng.petio.petio.domain.models.BathroomLog
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock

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
        loggedAt: String = Clock.System.now().toString()
    ): BathroomLog = withContext(Dispatchers.Default) {
        val id = uuid4().toString()
        val nowMs = Clock.System.now().toEpochMilliseconds()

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
            id = uuid4().toString(),
            entity_type = "bathroom_logs",
            entity_id = id,
            action = "INSERT",
            timestamp = nowMs
        )

        val log = BathroomLog(
            id = id,
            petId = petId,
            eliminationType = eliminationType,
            stoolScore = stoolScore,
            hasAbnormality = hasAbnormality,
            loggedAt = loggedAt,
            notes = notes
        )

        if (client != null) {
            runCatching {
                client.postgrest["bathroom_logs"].insert(log)
                db.petioDatabaseQueries.insertBathroomLog(
                    id = id,
                    pet_id = petId,
                    elimination_type = eliminationType,
                    stool_score = stoolScore,
                    has_abnormality = if (hasAbnormality) 1L else 0L,
                    logged_at = loggedAt,
                    notes = notes,
                    sync_status = "SYNCED"
                )
            }
        }

        log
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
