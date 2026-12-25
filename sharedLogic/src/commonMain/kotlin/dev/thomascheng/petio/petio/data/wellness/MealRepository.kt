package dev.thomascheng.petio.petio.data.wellness

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.benasher44.uuid.uuid4
import dev.thomascheng.petio.petio.data.supabase.authenticatedUserIdOrNull
import dev.thomascheng.petio.petio.data.supabase.hasAuthenticatedSession
import dev.thomascheng.petio.petio.db.PetioDatabase
import dev.thomascheng.petio.petio.domain.models.MealLog
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import dev.thomascheng.petio.petio.util.currentEpochMillis
import dev.thomascheng.petio.petio.util.currentIsoTimestamp

class MealRepository(
    private val db: PetioDatabase,
    private val client: SupabaseClient?
) {

    fun observeMealLogs(petId: String): Flow<List<MealLog>> {
        return db.petioDatabaseQueries.selectMealLogsByPet(petId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list ->
                list.map {
                    MealLog(
                        id = it.id,
                        petId = it.pet_id,
                        foodType = it.food_type,
                        portionValue = it.portion_value,
                        portionUnit = it.portion_unit,
                        appetite = it.appetite,
                        loggedAt = it.logged_at,
                        notes = it.notes
                    )
                }
            }
    }

    suspend fun logMeal(
        petId: String,
        foodType: String,
        portionValue: Double,
        portionUnit: String,
        appetite: String,
        notes: String? = null,
        loggedAt: String = currentIsoTimestamp()
    ): MealLog = withContext(Dispatchers.Default) {
        val id = uuid4().toString()
        val pendingId = uuid4().toString()
        val nowMs = currentEpochMillis()

        db.transaction {
            val ownerId = db.petioDatabaseQueries.selectPetById(petId).executeAsOneOrNull()?.owner_id ?: "legacy_unknown"
            db.petioDatabaseQueries.insertMealLog(
                id = id,
                pet_id = petId,
                food_type = foodType,
                portion_value = portionValue,
                portion_unit = portionUnit,
                appetite = appetite,
                logged_at = loggedAt,
                notes = notes,
                sync_status = "PENDING"
            )
            db.petioDatabaseQueries.insertPendingSync(
                id = pendingId,
                entity_type = "meal_logs",
                entity_id = id,
                action = "INSERT",
                timestamp = nowMs,
                owner_id = ownerId
            )
        }

        val log = MealLog(
            id = id,
            petId = petId,
            foodType = foodType,
            portionValue = portionValue,
            portionUnit = portionUnit,
            appetite = appetite,
            loggedAt = loggedAt,
            notes = notes
        )

        if (client != null && client.hasAuthenticatedSession()) {
            runCatching {
                client.postgrest["meal_logs"].insert(log)
                db.transaction {
                    if (db.petioDatabaseQueries.countOtherPendingSyncForEntity("meal_logs", id, pendingId).executeAsOne() == 0L) {
                        db.petioDatabaseQueries.updateMealLogSyncStatus("SYNCED", id)
                    }
                    db.petioDatabaseQueries.deletePendingSync(pendingId)
                }
            }
        }

        log
    }

    suspend fun deleteMeal(id: String) = withContext(Dispatchers.Default) {
        val pendingId = uuid4().toString()
        val nowMs = currentEpochMillis()
        var hasPriorPending = true
        var resolvedOwnerId = "legacy_unknown"
        db.transaction {
            val petId = db.petioDatabaseQueries.selectMealLogById(id).executeAsOneOrNull()?.pet_id
            resolvedOwnerId = petId?.let { db.petioDatabaseQueries.selectPetById(it).executeAsOneOrNull()?.owner_id } ?: "legacy_unknown"
            db.petioDatabaseQueries.deleteMealLogById(id)
            db.petioDatabaseQueries.insertPendingSync(
                id = pendingId,
                entity_type = "meal_logs",
                entity_id = id,
                action = "DELETE",
                timestamp = nowMs,
                owner_id = resolvedOwnerId
            )
            hasPriorPending = db.petioDatabaseQueries
                .countOtherPendingSyncForEntity("meal_logs", id, pendingId)
                .executeAsOne() > 0L
        }
        if (!hasPriorPending && client != null && client.authenticatedUserIdOrNull() == resolvedOwnerId) {
            runCatching {
                client.postgrest["meal_logs"].delete {
                    filter { eq("id", id) }
                }
                db.petioDatabaseQueries.deletePendingSync(pendingId)
            }
        }
    }

    suspend fun pullMealsFromCloud(petId: String): Result<Unit> = withContext(Dispatchers.Default) {
        val c = client ?: return@withContext Result.failure(IllegalStateException("SupabaseClient not configured"))
        runCatching {
            val remote = c.postgrest["meal_logs"].select {
                filter {
                    eq("pet_id", petId)
                }
            }.decodeList<MealLog>()

            remote.forEach { item ->
                val local = db.petioDatabaseQueries.selectMealLogById(item.id).executeAsOneOrNull()
                if (local == null || local.sync_status != "PENDING") {
                    db.petioDatabaseQueries.insertMealLog(
                        id = item.id,
                        pet_id = item.petId,
                        food_type = item.foodType,
                        portion_value = item.portionValue,
                        portion_unit = item.portionUnit,
                        appetite = item.appetite,
                        logged_at = item.loggedAt,
                        notes = item.notes,
                        sync_status = "SYNCED"
                    )
                }
            }
        }
    }
}
