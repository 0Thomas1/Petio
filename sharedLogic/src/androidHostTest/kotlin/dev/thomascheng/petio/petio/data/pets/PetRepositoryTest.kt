package dev.thomascheng.petio.petio.data.pets

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.thomascheng.petio.petio.db.PetioDatabase
import dev.thomascheng.petio.petio.domain.ActivePetManager
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PetRepositoryTest {

    private fun createInMemoryDatabase(): PetioDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PetioDatabase.Schema.create(driver)
        return PetioDatabase(driver)
    }

    @Test
    fun testCreatePetGeneratesUuidAndSavesLocally() = runTest {
        val db = createInMemoryDatabase()
        val repo = PetRepository(db, client = null)
        val pet = repo.createPet(
            ownerId = "user-1",
            name = "Luna",
            species = "cat",
            breed = "Siamese"
        )
        assertNotNull(pet.id)
        assertTrue(pet.id.isNotEmpty())
        assertEquals("Luna", pet.name)
        val localPets = db.petioDatabaseQueries.selectPetsByOwner("user-1").executeAsList()
        assertEquals(1, localPets.size)
        assertEquals("Luna", localPets.first().name)

        val pending = db.petioDatabaseQueries.selectPendingSync().executeAsList()
        assertEquals(1, pending.size)
        assertEquals("pets", pending.first().entity_type)
        assertEquals(pet.id, pending.first().entity_id)
    }

    @Test
    fun testActivePetManagerSelection() = runTest {
        val activePetManager = ActivePetManager()
        assertEquals(null, activePetManager.activePet.value)

        val db = createInMemoryDatabase()
        val repo = PetRepository(db, client = null)
        val pet = repo.createPet(
            ownerId = "user-1",
            name = "Max",
            species = "dog",
            breed = "Golden"
        )
        activePetManager.setActivePet(pet)
        assertEquals("Max", activePetManager.activePet.value?.name)
    }
}
