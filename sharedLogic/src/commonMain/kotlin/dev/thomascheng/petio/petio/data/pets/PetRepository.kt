package dev.thomascheng.petio.petio.data.pets

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.benasher44.uuid.uuid4
import dev.thomascheng.petio.petio.data.supabase.hasAuthenticatedSession
import dev.thomascheng.petio.petio.db.PetioDatabase
import dev.thomascheng.petio.petio.domain.models.Pet
import dev.thomascheng.petio.petio.network.NetworkMonitor
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock

class PetRepository(
    private val db: PetioDatabase,
    private val client: SupabaseClient?,
    private val networkMonitor: NetworkMonitor? = null
) {

    fun observePets(ownerId: String): Flow<List<Pet>> {
        return db.petioDatabaseQueries.selectPetsByOwner(ownerId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list ->
                list.map { it.toDomain() }
            }
    }

    suspend fun createPet(
        ownerId: String,
        name: String,
        species: String,
        breed: String? = null,
        birthDate: String? = null,
        gender: String? = null,
        isNeutered: Boolean = false,
        microchipId: String? = null,
        avatarUrl: String? = null,
        targetWeight: Double? = null,
        weightUnit: String = "kg",
        activityGoalMins: Int = 45,
        dailyMeals: Int = 2
    ): Pet = withContext(Dispatchers.Default) {
        val id = uuid4().toString()
        val pendingId = uuid4().toString()
        val nowMs = Clock.System.now().toEpochMilliseconds()
        db.transaction {
            db.petioDatabaseQueries.insertPet(
                id = id,
                owner_id = ownerId,
                name = name,
                species = species,
                breed = breed,
                birth_date = birthDate,
                gender = gender,
                is_neutered = if (isNeutered) 1L else 0L,
                microchip_id = microchipId,
                avatar_url = avatarUrl,
                target_weight = targetWeight,
                weight_unit = weightUnit,
                activity_goal_mins = activityGoalMins.toLong(),
                daily_meals = dailyMeals.toLong(),
                is_active = 1L,
                sync_status = "PENDING"
            )
            db.petioDatabaseQueries.insertPendingSync(
                id = pendingId,
                entity_type = "pets",
                entity_id = id,
                action = "INSERT",
                timestamp = nowMs,
                owner_id = ownerId
            )
        }

        val pet = Pet(
            id = id,
            ownerId = ownerId,
            name = name,
            species = species,
            breed = breed,
            birthDate = birthDate,
            gender = gender,
            isNeutered = isNeutered,
            microchipId = microchipId,
            avatarUrl = avatarUrl,
            targetWeight = targetWeight,
            weightUnit = weightUnit,
            activityGoalMins = activityGoalMins,
            dailyMeals = dailyMeals,
            isActive = true
        )

        if (client != null && client.hasAuthenticatedSession() && networkMonitor?.isOnline?.value != false) {
            runCatching {
                client.postgrest["pets"].insert(pet)
                db.transaction {
                    if (db.petioDatabaseQueries.countOtherPendingSyncForEntity("pets", id, pendingId).executeAsOne() == 0L) {
                        db.petioDatabaseQueries.updatePetSyncStatus("SYNCED", id)
                    }
                    db.petioDatabaseQueries.deletePendingSync(pendingId)
                }
            }
        }

        pet
    }

    suspend fun updatePet(pet: Pet): Pet = withContext(Dispatchers.Default) {
        val pendingId = uuid4().toString()
        val nowMs = Clock.System.now().toEpochMilliseconds()
        var hasPriorPending = true
        db.transaction {
            db.petioDatabaseQueries.insertPet(
                id = pet.id,
                owner_id = pet.ownerId,
                name = pet.name,
                species = pet.species,
                breed = pet.breed,
                birth_date = pet.birthDate,
                gender = pet.gender,
                is_neutered = if (pet.isNeutered) 1L else 0L,
                microchip_id = pet.microchipId,
                avatar_url = pet.avatarUrl,
                target_weight = pet.targetWeight,
                weight_unit = pet.weightUnit,
                activity_goal_mins = pet.activityGoalMins.toLong(),
                daily_meals = pet.dailyMeals.toLong(),
                is_active = if (pet.isActive) 1L else 0L,
                sync_status = "PENDING"
            )
            db.petioDatabaseQueries.insertPendingSync(
                id = pendingId,
                entity_type = "pets",
                entity_id = pet.id,
                action = "UPDATE",
                timestamp = nowMs,
                owner_id = pet.ownerId
            )
            hasPriorPending = db.petioDatabaseQueries
                .countOtherPendingSyncForEntity("pets", pet.id, pendingId)
                .executeAsOne() > 0L
        }

        if (!hasPriorPending && client != null && client.hasAuthenticatedSession() && networkMonitor?.isOnline?.value != false) {
            runCatching {
                client.postgrest["pets"].upsert(pet)
                db.transaction {
                    if (db.petioDatabaseQueries.countOtherPendingSyncForEntity("pets", pet.id, pendingId).executeAsOne() == 0L) {
                        db.petioDatabaseQueries.updatePetSyncStatus("SYNCED", pet.id)
                    }
                    db.petioDatabaseQueries.deletePendingSync(pendingId)
                }
            }
        }

        pet
    }

    suspend fun deletePet(id: String) = withContext(Dispatchers.Default) {
        val pendingId = uuid4().toString()
        val nowMs = Clock.System.now().toEpochMilliseconds()
        var hasPriorPending = true
        db.transaction {
            val ownerId = db.petioDatabaseQueries.selectPetById(id).executeAsOneOrNull()?.owner_id ?: "legacy_unknown"
            db.petioDatabaseQueries.deletePetSoft(id)
            db.petioDatabaseQueries.insertPendingSync(
                id = pendingId,
                entity_type = "pets",
                entity_id = id,
                action = "UPDATE",
                timestamp = nowMs,
                owner_id = ownerId
            )
            hasPriorPending = db.petioDatabaseQueries
                .countOtherPendingSyncForEntity("pets", id, pendingId)
                .executeAsOne() > 0L
        }
        if (!hasPriorPending && client != null && client.hasAuthenticatedSession() && networkMonitor?.isOnline?.value != false) {
            runCatching {
                val updated = client.postgrest["pets"].update(mapOf("is_active" to false)) {
                    select(Columns.list("id"))
                    filter {
                        eq("id", id)
                    }
                }
                if (updated.data.contains(id)) {
                    db.transaction {
                        if (db.petioDatabaseQueries.countOtherPendingSyncForEntity("pets", id, pendingId).executeAsOne() == 0L) {
                            db.petioDatabaseQueries.updatePetSyncStatus("SYNCED", id)
                        }
                        db.petioDatabaseQueries.deletePendingSync(pendingId)
                    }
                }
            }
        }
    }

    suspend fun pullPetsFromCloud(ownerId: String): Result<Unit> = withContext(Dispatchers.Default) {
        val c = client ?: return@withContext Result.failure(IllegalStateException("SupabaseClient not configured"))
        runCatching {
            val remotePets = c.postgrest["pets"].select {
                filter {
                    eq("owner_id", ownerId)
                    eq("is_active", true)
                }
            }.decodeList<Pet>()

            remotePets.forEach { pet ->
                val localPet = db.petioDatabaseQueries.selectPetById(pet.id).executeAsOneOrNull()
                if (localPet == null || localPet.sync_status != "PENDING") {
                    db.petioDatabaseQueries.insertPet(
                        id = pet.id,
                        owner_id = pet.ownerId,
                        name = pet.name,
                        species = pet.species,
                        breed = pet.breed,
                        birth_date = pet.birthDate,
                        gender = pet.gender,
                        is_neutered = if (pet.isNeutered) 1L else 0L,
                        microchip_id = pet.microchipId,
                        avatar_url = pet.avatarUrl,
                        target_weight = pet.targetWeight,
                        weight_unit = pet.weightUnit,
                        activity_goal_mins = pet.activityGoalMins.toLong(),
                        daily_meals = pet.dailyMeals.toLong(),
                        is_active = if (pet.isActive) 1L else 0L,
                        sync_status = "SYNCED"
                    )
                }
            }
        }
    }

    suspend fun migrateGuestPets(newOwnerId: String) = withContext(Dispatchers.Default) {
        val nowMs = Clock.System.now().toEpochMilliseconds()
        var guestPetIds: List<String> = emptyList()
        var pendingByPetId: Map<String, String> = emptyMap()
        db.transaction {
            guestPetIds = db.petioDatabaseQueries.selectGuestPets().executeAsList().map { it.id }
            if (guestPetIds.isEmpty()) return@transaction
            db.petioDatabaseQueries.migrateGuestPets(newOwnerId)
            db.petioDatabaseQueries.migrateGuestPendingSyncOwner(newOwnerId)
            pendingByPetId = guestPetIds.associateWith { petId ->
                val pendingId = uuid4().toString()
                db.petioDatabaseQueries.insertPendingSync(
                    id = pendingId,
                    entity_type = "pets",
                    entity_id = petId,
                    action = "INSERT",
                    timestamp = nowMs,
                    owner_id = newOwnerId
                )
                pendingId
            }
        }
        if (guestPetIds.isEmpty()) return@withContext

        if (client != null && client.hasAuthenticatedSession() && networkMonitor?.isOnline?.value != false) {
            guestPetIds.forEach { petId ->
                val localPet = db.petioDatabaseQueries.selectPetById(petId).executeAsOneOrNull() ?: return@forEach
                val pendingId = pendingByPetId[petId] ?: return@forEach
                runCatching {
                    client.postgrest["pets"].upsert(localPet.toDomain())
                    db.transaction {
                        if (db.petioDatabaseQueries.countOtherPendingSyncForEntity("pets", petId, pendingId).executeAsOne() == 0L) {
                            db.petioDatabaseQueries.updatePetSyncStatus("SYNCED", petId)
                        }
                        db.petioDatabaseQueries.deletePendingSync(pendingId)
                    }
                }
            }
        }
    }
}

internal fun dev.thomascheng.petio.petio.db.Pets.toDomain(): Pet {
    return Pet(
        id = id,
        ownerId = owner_id,
        name = name,
        species = species,
        breed = breed,
        birthDate = birth_date,
        gender = gender,
        isNeutered = is_neutered == 1L,
        microchipId = microchip_id,
        avatarUrl = avatar_url,
        targetWeight = target_weight,
        weightUnit = weight_unit,
        activityGoalMins = activity_goal_mins.toInt(),
        dailyMeals = daily_meals.toInt(),
        isActive = is_active == 1L
    )
}

