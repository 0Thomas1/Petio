package dev.thomascheng.petio.petio.data.pets

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.thomascheng.petio.petio.data.wellness.MealRepository
import dev.thomascheng.petio.petio.db.PetioDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PetRepositoryTest {

    private fun createInMemoryDb(): PetioDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PetioDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        return PetioDatabase(driver)
    }

    @Test
    fun updatePetUpdatesFieldsPreservesChildLogsAndQueuesUpdateSync() = runTest {
        val db = createInMemoryDb()
        val petRepo = PetRepository(db = db, client = null)
        val mealRepo = MealRepository(db = db, client = null)

        val created = petRepo.createPet(
            ownerId = "guest_owner",
            name = "Mochi",
            species = "dog",
            breed = "Shiba",
            targetWeight = 10.5,
            weightUnit = "kg",
            activityGoalMins = 45,
            dailyMeals = 2,
            avatarUrl = "🐕"
        )
        mealRepo.logMeal(
            petId = created.id,
            foodType = "kibble",
            portionValue = 120.0,
            portionUnit = "g",
            appetite = "good"
        )

        val updated = petRepo.updatePet(
            created.copy(
                name = "Mochi Jr",
                breed = "Shiba Inu",
                targetWeight = 11.2,
                activityGoalMins = 60,
                dailyMeals = 3,
                avatarUrl = "🐩"
            )
        )

        val pets = petRepo.observePets("guest_owner").first()
        assertEquals(1, pets.size)
        assertEquals(updated.id, pets.first().id)
        assertEquals("Mochi Jr", pets.first().name)
        assertEquals("Shiba Inu", pets.first().breed)
        assertEquals(11.2, pets.first().targetWeight)
        assertEquals(60, pets.first().activityGoalMins)
        assertEquals(3, pets.first().dailyMeals)
        assertEquals("🐩", pets.first().avatarUrl)

        val meals = mealRepo.observeMealLogs(created.id).first()
        assertEquals(1, meals.size)

        val pending = db.petioDatabaseQueries.selectPendingSync().executeAsList()
        assertTrue(pending.any { it.entity_type == "pets" && it.entity_id == created.id && it.action == "UPDATE" })
    }

    @Test
    fun deletePetSoftArchivesWithoutDeletingOtherPets() = runTest {
        val db = createInMemoryDb()
        val petRepo = PetRepository(db = db, client = null)

        val first = petRepo.createPet(ownerId = "guest_owner", name = "Mochi", species = "dog")
        val second = petRepo.createPet(ownerId = "guest_owner", name = "Luna", species = "cat")

        petRepo.deletePet(first.id)

        val activePets = petRepo.observePets("guest_owner").first()
        assertEquals(listOf(second.id), activePets.map { it.id })
    }
}
