package dev.thomascheng.petio.petio.data.medical

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.thomascheng.petio.petio.db.PetioDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MedicationRepositoryTest {

    private fun createInMemoryDatabase(): PetioDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PetioDatabase.Schema.create(driver)
        return PetioDatabase(driver)
    }

    private fun insertTestPet(db: PetioDatabase, petId: String = "pet-1") {
        db.petioDatabaseQueries.insertPet(
            id = petId,
            owner_id = "user-1",
            name = "Mochi",
            species = "dog",
            breed = "Corgi",
            birth_date = "2022-01-01",
            gender = "female",
            is_neutered = 1L,
            microchip_id = null,
            avatar_url = null,
            target_weight = 12.0,
            weight_unit = "kg",
            activity_goal_mins = 45L,
            daily_meals = 2L,
            is_active = 1L,
            sync_status = "SYNCED"
        )
    }

    @Test
    fun testAddAndObserveActiveMedications() = runTest {
        val db = createInMemoryDatabase()
        insertTestPet(db, "pet-1")

        val repo = MedicationRepository(db, client = null)
        val med = repo.addMedication(
            petId = "pet-1",
            name = "NexGard",
            dosage = "1 chewable",
            frequency = "Monthly",
            reminderTimes = listOf("08:00", "20:00"),
            startDate = "2026-01-01",
            endDate = null,
            instructions = "With food"
        )

        val activeList = repo.observeActiveMedications("pet-1").first()
        assertEquals(1, activeList.size)
        assertEquals(med.id, activeList[0].id)
        assertEquals("NexGard", activeList[0].name)
        assertEquals("1 chewable", activeList[0].dosage)
        assertEquals("Monthly", activeList[0].frequency)
        assertEquals(listOf("08:00", "20:00"), activeList[0].reminderTimes)
        assertEquals("2026-01-01", activeList[0].startDate)
        assertEquals("With food", activeList[0].instructions)
        assertTrue(activeList[0].isActive)

        val pending = db.petioDatabaseQueries.selectPendingSync().executeAsList()
        assertEquals(1, pending.size)
        assertEquals("medications", pending[0].entity_type)
        assertEquals(med.id, pending[0].entity_id)
        assertEquals("INSERT", pending[0].action)
    }

    @Test
    fun testDeactivateMedication() = runTest {
        val db = createInMemoryDatabase()
        insertTestPet(db, "pet-1")

        val repo = MedicationRepository(db, client = null)
        val med = repo.addMedication(
            petId = "pet-1",
            name = "Amoxicillin",
            dosage = "250mg",
            frequency = "Twice daily",
            reminderTimes = listOf("09:00", "21:00"),
            startDate = "2026-02-01",
            endDate = "2026-02-14",
            instructions = "Complete entire course"
        )

        var activeList = repo.observeActiveMedications("pet-1").first()
        assertEquals(1, activeList.size)

        repo.setMedicationActive(med.id, false)

        activeList = repo.observeActiveMedications("pet-1").first()
        assertEquals(0, activeList.size)

        val pending = db.petioDatabaseQueries.selectPendingSync().executeAsList()
        assertEquals(2, pending.size)
        assertEquals("UPDATE", pending[1].action)
        assertEquals(med.id, pending[1].entity_id)
    }
}
