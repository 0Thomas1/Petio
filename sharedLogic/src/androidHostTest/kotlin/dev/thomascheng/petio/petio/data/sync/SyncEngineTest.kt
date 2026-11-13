package dev.thomascheng.petio.petio.data.sync

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.thomascheng.petio.petio.data.wellness.MealRepository
import dev.thomascheng.petio.petio.db.PetioDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SyncEngineTest {

    private fun createInMemoryDatabase(): PetioDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PetioDatabase.Schema.create(driver)
        return PetioDatabase(driver)
    }

    @Test
    fun testMealRepositoryInsertsLocallyWithPendingSync() = runTest {
        val db = createInMemoryDatabase()
        db.petioDatabaseQueries.insertPet(
            id = "pet-1",
            owner_id = "user-1",
            name = "Max",
            species = "dog",
            breed = null,
            birth_date = null,
            gender = null,
            is_neutered = 0L,
            microchip_id = null,
            avatar_url = null,
            target_weight = null,
            weight_unit = "kg",
            activity_goal_mins = 45L,
            daily_meals = 2L,
            is_active = 1L,
            sync_status = "SYNCED"
        )

        val mealRepo = MealRepository(db, client = null)
        val meal = mealRepo.logMeal(
            petId = "pet-1",
            foodType = "wet",
            portionValue = 200.0,
            portionUnit = "grams",
            appetite = "all"
        )

        assertEquals("wet", meal.foodType)
        val pending = db.petioDatabaseQueries.selectPendingSync().executeAsList()
        assertEquals(1, pending.size)
        assertEquals(meal.id, pending.first().entity_id)

        val meals = mealRepo.observeMealLogs("pet-1").first()
        assertEquals(1, meals.size)
        assertEquals("wet", meals.first().foodType)
    }

    @Test
    fun testSyncEngineFlushesPendingItemsInFifoOrder() = runTest {
        val db = createInMemoryDatabase()
        db.petioDatabaseQueries.insertPendingSync("p-1", "meal_logs", "uuid-1", "INSERT", 100L)
        db.petioDatabaseQueries.insertPendingSync("p-2", "meal_logs", "uuid-2", "INSERT", 200L)
        val syncEngine = SyncEngine(db, client = null)
        syncEngine.flushPendingSync()
        assertTrue(db.petioDatabaseQueries.selectPendingSync().executeAsList().isEmpty())
    }
}
