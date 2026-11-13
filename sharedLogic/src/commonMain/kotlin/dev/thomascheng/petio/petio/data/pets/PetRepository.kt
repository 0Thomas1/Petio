package dev.thomascheng.petio.petio.data.pets

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.benasher44.uuid.uuid4
import dev.thomascheng.petio.petio.db.PetioDatabase
import dev.thomascheng.petio.petio.domain.models.Pet
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock

class PetRepository(
    private val db: PetioDatabase,
    private val client: SupabaseClient?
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
            id = uuid4().toString(),
            entity_type = "pets",
            entity_id = id,
            action = "INSERT",
            timestamp = Clock.System.now().toEpochMilliseconds()
        )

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

        if (client != null) {
            runCatching {
                client.postgrest["pets"].insert(pet)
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
                    sync_status = "SYNCED"
                )
            }
        }

        pet
    }

    suspend fun deletePet(id: String) = withContext(Dispatchers.Default) {
        db.petioDatabaseQueries.deletePetSoft(id)
        db.petioDatabaseQueries.insertPendingSync(
            id = uuid4().toString(),
            entity_type = "pets",
            entity_id = id,
            action = "UPDATE",
            timestamp = Clock.System.now().toEpochMilliseconds()
        )
        if (client != null) {
            runCatching {
                client.postgrest["pets"].update(mapOf("is_active" to false)) {
                    filter {
                        eq("id", id)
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
        db.petioDatabaseQueries.migrateGuestPets(newOwnerId)
        if (client != null) {
            val migrated = db.petioDatabaseQueries.selectPetsByOwner(newOwnerId).executeAsList()
            migrated.forEach { pet ->
                runCatching {
                    client.postgrest["pets"].upsert(pet.toDomain())
                }
            }
        }
    }

    private fun dev.thomascheng.petio.petio.db.Pets.toDomain(): Pet {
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
}
