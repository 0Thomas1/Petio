package dev.thomascheng.petio.petio.data.sync

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.thomascheng.petio.petio.data.wellness.MealRepository
import dev.thomascheng.petio.petio.db.PetioDatabase
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi

@OptIn(ExperimentalCoroutinesApi::class)
class SyncEngineTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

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
        db.petioDatabaseQueries.insertPendingSync("p-1", "meal_logs", "uuid-1", "INSERT", 100L, "owner-1")
        db.petioDatabaseQueries.insertPendingSync("p-2", "meal_logs", "uuid-2", "INSERT", 200L, "owner-1")
        val syncEngine = SyncEngine(db, client = null)
        syncEngine.flushPendingSync()
        assertTrue(db.petioDatabaseQueries.selectPendingSync().executeAsList().isEmpty())
    }

    @Test
    fun testSyncEngineFlushesAll8EntityTypesInFifoOrder() = runTest {
        val db = createInMemoryDatabase()
        // 1. Pet
        db.petioDatabaseQueries.insertPet(
            id = "pet-1", owner_id = "owner-1", name = "Max", species = "dog",
            breed = "Retriever", birth_date = "2020-01-01", gender = "male",
            is_neutered = 1L, microchip_id = "chip-1", avatar_url = null,
            target_weight = 30.0, weight_unit = "kg", activity_goal_mins = 45L,
            daily_meals = 2L, is_active = 1L, sync_status = "PENDING"
        )
        // 2. MealLog
        db.petioDatabaseQueries.insertMealLog(
            id = "meal-1", pet_id = "pet-1", food_type = "kibble",
            portion_value = 250.0, portion_unit = "grams", appetite = "good",
            logged_at = "2026-11-12T08:00:00Z", notes = "Morning meal", sync_status = "PENDING"
        )
        // 3. ActivityLog
        db.petioDatabaseQueries.insertActivityLog(
            id = "act-1", pet_id = "pet-1", activity_type = "walk",
            duration_minutes = 30L, logged_at = "2026-11-12T09:00:00Z", notes = null, sync_status = "PENDING"
        )
        // 4. BathroomLog
        db.petioDatabaseQueries.insertBathroomLog(
            id = "bath-1", pet_id = "pet-1", elimination_type = "both",
            stool_score = "normal", has_abnormality = 0L, logged_at = "2026-11-12T09:30:00Z",
            notes = null, sync_status = "PENDING"
        )
        // 5. MoodLog
        db.petioDatabaseQueries.insertMoodLog(
            id = "mood-1", pet_id = "pet-1", energy_level = "high",
            mood = "happy", logged_at = "2026-11-12T10:00:00Z", notes = null, sync_status = "PENDING"
        )
        // 6. WeightLog
        db.petioDatabaseQueries.insertWeightLog(
            id = "weight-1", pet_id = "pet-1", weight = 29.5,
            logged_at = "2026-11-12T10:30:00Z", notes = "Checkup weight", sync_status = "PENDING"
        )
        // 7. Vaccination
        db.petioDatabaseQueries.insertVaccination(
            id = "vac-1", pet_id = "pet-1", name = "Rabies",
            administered_date = "2026-11-10", next_due_date = "2027-11-10",
            clinic_name = "City Vet", document_path = null, sync_status = "PENDING"
        )
        // 8. VetVisit
        db.petioDatabaseQueries.insertVetVisit(
            id = "visit-1", pet_id = "pet-1", visit_date = "2026-11-10",
            clinic_name = "City Vet", veterinarian = "Dr. Smith", visit_type = "checkup",
            diagnosis = "Healthy", notes = "All clear", cost = 120.0,
            invoice_path = null, document_path = null, sync_status = "PENDING"
        )
        // 9. Medication
        db.petioDatabaseQueries.insertMedication(
            id = "med-1", pet_id = "pet-1", name = "Heartgard",
            dosage = "1 chewable", frequency = "Monthly", reminder_times = "09:00",
            start_date = "2026-11-01", end_date = null, instructions = null,
            is_active = 1L, sync_status = "PENDING"
        )

        // Queue in FIFO order with ascending timestamps
        db.petioDatabaseQueries.insertPendingSync("ps-1", "pets", "pet-1", "INSERT", 100L, "owner-1")
        db.petioDatabaseQueries.insertPendingSync("ps-2", "meal_logs", "meal-1", "INSERT", 200L, "owner-1")
        db.petioDatabaseQueries.insertPendingSync("ps-3", "activity_logs", "act-1", "INSERT", 300L, "owner-1")
        db.petioDatabaseQueries.insertPendingSync("ps-4", "bathroom_logs", "bath-1", "INSERT", 400L, "owner-1")
        db.petioDatabaseQueries.insertPendingSync("ps-5", "mood_logs", "mood-1", "INSERT", 500L, "owner-1")
        db.petioDatabaseQueries.insertPendingSync("ps-6", "weight_logs", "weight-1", "INSERT", 600L, "owner-1")
        db.petioDatabaseQueries.insertPendingSync("ps-7", "vaccinations", "vac-1", "INSERT", 700L, "owner-1")
        db.petioDatabaseQueries.insertPendingSync("ps-8", "vet_visits", "visit-1", "INSERT", 800L, "owner-1")
        db.petioDatabaseQueries.insertPendingSync("ps-9", "medications", "med-1", "INSERT", 900L, "owner-1")

        val syncEngine = SyncEngine(db, client = null)
        val result = syncEngine.flushPendingSync()

        assertTrue(result.isSuccess)
        assertEquals(9, result.getOrNull())
        assertTrue(db.petioDatabaseQueries.selectPendingSync().executeAsList().isEmpty())
        assertEquals("SYNCED", db.petioDatabaseQueries.selectPetById("pet-1").executeAsOne().sync_status)
        assertEquals("SYNCED", db.petioDatabaseQueries.selectMedicationById("med-1").executeAsOne().sync_status)
    }

    @Test
    fun testGuestModePreservesQueueWithoutRemoteCalls() = runTest {
        val db = createInMemoryDatabase()
        db.petioDatabaseQueries.insertPendingSync("p-1", "pets", "pet-1", "INSERT", 100L, "guest_owner")
        db.petioDatabaseQueries.insertPendingSync("p-2", "meal_logs", "meal-1", "INSERT", 200L, "guest_owner")

        val dummyClient = createSupabaseClient("https://dummy.supabase.co", "dummy-anon-key") {
            install(Postgrest)
        }

        val syncEngine = SyncEngine(db, client = dummyClient)
        syncEngine.sessionProvider = { null }
        val result = syncEngine.flushPendingSync()

        assertTrue(result.isSuccess)
        assertEquals(0, result.getOrNull())
        val pending = db.petioDatabaseQueries.selectPendingSync().executeAsList()
        assertEquals(2, pending.size)
        assertEquals("p-1", pending[0].id)
        assertEquals("p-2", pending[1].id)
    }

    @Test
    fun testAlreadySyncedPreCheckCleansQueueWithoutNetworkCall() = runTest {
        val db = createInMemoryDatabase()
        db.petioDatabaseQueries.insertPet(
            id = "pet-synced", owner_id = "owner-1", name = "Bella", species = "cat",
            breed = null, birth_date = null, gender = null, is_neutered = 0L,
            microchip_id = null, avatar_url = null, target_weight = null, weight_unit = "kg",
            activity_goal_mins = 30L, daily_meals = 2L, is_active = 1L, sync_status = "SYNCED"
        )
        // Pending sync entry for already-synced pet
        db.petioDatabaseQueries.insertPendingSync("p-synced", "pets", "pet-synced", "INSERT", 100L, "owner-1")

        val syncEngine = SyncEngine(db, client = null)
        val result = syncEngine.flushPendingSync()

        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull())
        assertTrue(db.petioDatabaseQueries.selectPendingSync().executeAsList().isEmpty())
    }

    @Test
    fun testRemoteFailureAbortsLoopPreservingFifoOrder() = runTest {
        val db = createInMemoryDatabase()
        db.petioDatabaseQueries.insertPet(
            id = "pet-1", owner_id = "owner-1", name = "Bella", species = "cat",
            breed = null, birth_date = null, gender = null, is_neutered = 0L,
            microchip_id = null, avatar_url = null, target_weight = null, weight_unit = "kg",
            activity_goal_mins = 30L, daily_meals = 2L, is_active = 1L, sync_status = "PENDING"
        )
        db.petioDatabaseQueries.insertPet(
            id = "pet-2", owner_id = "owner-1", name = "Charlie", species = "dog",
            breed = null, birth_date = null, gender = null, is_neutered = 0L,
            microchip_id = null, avatar_url = null, target_weight = null, weight_unit = "kg",
            activity_goal_mins = 45L, daily_meals = 2L, is_active = 1L, sync_status = "PENDING"
        )
        db.petioDatabaseQueries.insertPendingSync("p-1", "pets", "pet-1", "INSERT", 100L, "owner-1")
        db.petioDatabaseQueries.insertPendingSync("p-2", "pets", "pet-2", "INSERT", 200L, "owner-1")

        val syncEngine = SyncEngine(db, client = null)
        syncEngine.remoteUpsertOverride = { _, _ ->
            throw RuntimeException("Simulated remote network failure")
        }
        val result = syncEngine.flushPendingSync()

        assertTrue(result.isFailure)
        val pending = db.petioDatabaseQueries.selectPendingSync().executeAsList()
        assertEquals(2, pending.size)
        assertEquals("p-1", pending[0].id)
        assertEquals("p-2", pending[1].id)
    }

    @Test
    fun testOrphanedEntityIsPurgedFromQueue() = runTest {
        val db = createInMemoryDatabase()
        // Entity "orphan-1" does not exist in any table
        db.petioDatabaseQueries.insertPendingSync("p-orphan", "pets", "orphan-1", "INSERT", 100L, "owner-1")

        val syncEngine = SyncEngine(db, client = null)
        val result = syncEngine.flushPendingSync()

        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull())
        assertTrue(db.petioDatabaseQueries.selectPendingSync().executeAsList().isEmpty())
    }
}

