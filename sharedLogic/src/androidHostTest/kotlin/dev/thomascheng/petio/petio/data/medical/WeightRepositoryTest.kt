package dev.thomascheng.petio.petio.data.medical

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.thomascheng.petio.petio.db.PetioDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class WeightRepositoryTest {

    private fun createInMemoryDatabase(): PetioDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PetioDatabase.Schema.create(driver)
        return PetioDatabase(driver)
    }

    @Test
    fun testWeightProgressionOrdering() = runTest {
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
            target_weight = 30.0,
            weight_unit = "kg",
            activity_goal_mins = 45L,
            daily_meals = 2L,
            is_active = 1L,
            sync_status = "SYNCED"
        )

        val repo = WeightRepository(db, client = null)
        repo.logWeight("pet-1", 10.0, notes = "First weigh", loggedAt = "2026-01-01T00:00:00Z")
        repo.logWeight("pet-1", 10.5, notes = "Growing", loggedAt = "2026-02-01T00:00:00Z")

        val list = repo.observeWeightLogs("pet-1").first()
        assertEquals(2, list.size)
        assertEquals(10.0, list[0].weight)
        assertEquals(10.5, list[1].weight)
    }

    @Test
    fun testEmptyWeightsForNewPet() = runTest {
        val db = createInMemoryDatabase()
        val repo = WeightRepository(db, client = null)
        val list = repo.observeWeightLogs("pet-new").first()
        assertEquals(0, list.size)
    }
}
