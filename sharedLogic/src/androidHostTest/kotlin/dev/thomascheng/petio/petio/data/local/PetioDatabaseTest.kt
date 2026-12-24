package dev.thomascheng.petio.petio.data.local

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.thomascheng.petio.petio.db.PetioDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class PetioDatabaseTest {

    private fun createInMemoryDatabase(): PetioDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PetioDatabase.Schema.create(driver)
        return PetioDatabase(driver)
    }

    @Test
    fun testInsertAndQueryPet() {
        val db = createInMemoryDatabase()
        db.petioDatabaseQueries.insertPet(
            id = "uuid-1",
            owner_id = "user-1",
            name = "Max",
            species = "dog",
            breed = "Golden Retriever",
            birth_date = "2020-01-01",
            gender = "male",
            is_neutered = 1L,
            microchip_id = "CHIP123",
            avatar_url = "https://example.com/avatar.jpg",
            target_weight = 30.5,
            weight_unit = "kg",
            activity_goal_mins = 45L,
            daily_meals = 2L,
            is_active = 1L,
            sync_status = "SYNCED"
        )

        val pets = db.petioDatabaseQueries.selectPetsByOwner("user-1").executeAsList()
        assertEquals(1, pets.size)
        val pet = pets.first()
        assertEquals("Max", pet.name)
        assertEquals("Golden Retriever", pet.breed)
        assertEquals(30.5, pet.target_weight)
    }

    @Test
    fun testInsertAndQueryMealLog() {
        val db = createInMemoryDatabase()
        db.petioDatabaseQueries.insertPet(
            id = "uuid-1",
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

        db.petioDatabaseQueries.insertMealLog(
            id = "meal-1",
            pet_id = "uuid-1",
            food_type = "dry",
            portion_value = 150.0,
            portion_unit = "grams",
            appetite = "all",
            logged_at = "2026-11-08T08:00:00Z",
            notes = "Ate happily",
            sync_status = "SYNCED"
        )

        val meals = db.petioDatabaseQueries.selectMealLogsByPet("uuid-1").executeAsList()
        assertEquals(1, meals.size)
        assertEquals("dry", meals.first().food_type)
        assertEquals(150.0, meals.first().portion_value)
    }

    @Test
    fun testPendingSyncLifecycle() {
        val db = createInMemoryDatabase()
        db.petioDatabaseQueries.insertPendingSync(
            id = "sync-1",
            entity_type = "meal_logs",
            entity_id = "meal-1",
            action = "INSERT",
            timestamp = 1700000000L,
            owner_id = "user-1"
        )

        val pending = db.petioDatabaseQueries.selectPendingSync().executeAsList()
        assertEquals(1, pending.size)
        assertEquals("meal_logs", pending.first().entity_type)

        db.petioDatabaseQueries.deletePendingSync("sync-1")
        val afterDelete = db.petioDatabaseQueries.selectPendingSync().executeAsList()
        assertEquals(0, afterDelete.size)
    }
}
