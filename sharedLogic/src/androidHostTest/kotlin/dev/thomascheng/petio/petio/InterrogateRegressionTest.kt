package dev.thomascheng.petio.petio

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.sun.net.httpserver.HttpServer
import dev.thomascheng.petio.petio.data.auth.AuthRepository
import dev.thomascheng.petio.petio.data.auth.AuthState
import dev.thomascheng.petio.petio.data.medical.MedicationRepository
import dev.thomascheng.petio.petio.data.pets.PetRepository
import dev.thomascheng.petio.petio.data.supabase.SupabaseConfig
import dev.thomascheng.petio.petio.data.sync.SyncEngine
import dev.thomascheng.petio.petio.data.wellness.ActivityRepository
import dev.thomascheng.petio.petio.data.wellness.BathroomRepository
import dev.thomascheng.petio.petio.data.wellness.MealRepository
import dev.thomascheng.petio.petio.data.wellness.MoodRepository
import dev.thomascheng.petio.petio.db.PetioDatabase
import dev.thomascheng.petio.petio.di.PetioAppContainer
import dev.thomascheng.petio.petio.domain.models.Medication
import dev.thomascheng.petio.petio.domain.models.Pet
import dev.thomascheng.petio.petio.network.NetworkMonitor
import dev.thomascheng.petio.petio.notifications.MedicationAlarmCalculator
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import java.net.InetSocketAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InterrogateRegressionTest {

    private class FakeNetworkMonitor(initialOnline: Boolean) : NetworkMonitor {
        val mutableOnline = MutableStateFlow(initialOnline)
        override val isOnline: StateFlow<Boolean> = mutableOnline
    }

    private fun createDbWithForeignKeys(): Pair<JdbcSqliteDriver, PetioDatabase> {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PetioDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        return driver to PetioDatabase(driver)
    }

    private suspend fun withMockHttpServer(
        handler: (method: String, path: String, query: String?, body: String) -> Pair<Int, String>,
        block: suspend (baseUrl: String) -> Unit
    ) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            val reqBody = exchange.requestBody.readBytes().decodeToString()
            val (status, respBody) = handler(
                exchange.requestMethod,
                exchange.requestURI.path,
                exchange.requestURI.rawQuery,
                reqBody
            )
            val bytes = respBody.toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            block("http://127.0.0.1:${server.address.port}")
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun testPullPetsFromCloudPreservesUnsyncedChildLogsWithForeignKeysEnabled() = runTest {
        val (_, db) = createDbWithForeignKeys()
        db.petioDatabaseQueries.insertPet(
            id = "pet-1", owner_id = "user-1", name = "Mochi", species = "dog",
            breed = null, birth_date = null, gender = null, is_neutered = 0L,
            microchip_id = null, avatar_url = null, target_weight = 10.5, weight_unit = "kg",
            activity_goal_mins = 45L, daily_meals = 2L, is_active = 1L, sync_status = "SYNCED"
        )
        db.petioDatabaseQueries.insertMealLog(
            id = "meal-1", pet_id = "pet-1", food_type = "kibble",
            portion_value = 150.0, portion_unit = "g", appetite = "all",
            logged_at = "2026-12-23T08:00:00Z", notes = null, sync_status = "PENDING"
        )

        withMockHttpServer(
            handler = { _, path, _, _ ->
                if (path == "/rest/v1/pets") {
                    200 to """[{"id":"pet-1","owner_id":"user-1","name":"Mochi Updated","species":"dog","is_active":true}]"""
                } else {
                    200 to "[]"
                }
            }
        ) { baseUrl ->
            val client = createSupabaseClient(baseUrl, "test-key") {
                defaultSerializer = KotlinXSerializer(Json { encodeDefaults = true; ignoreUnknownKeys = true })
                install(Postgrest)
            }
            val repo = PetRepository(db, client)
            val result = repo.pullPetsFromCloud("user-1")
            assertTrue(result.isSuccess)
            assertEquals("Mochi Updated", db.petioDatabaseQueries.selectPetById("pet-1").executeAsOne().name)
            assertEquals(1, db.petioDatabaseQueries.selectMealLogsByPet("pet-1").executeAsList().size)
        }
    }

    @Test
    fun testSyncEngineLostUpdateRacePreservesPendingForNewerMutation() = runTest {
        val (_, db) = createDbWithForeignKeys()
        db.petioDatabaseQueries.insertPet(
            id = "pet-1", owner_id = "user-1", name = "Mochi", species = "dog",
            breed = null, birth_date = null, gender = null, is_neutered = 0L,
            microchip_id = null, avatar_url = null, target_weight = 10.0, weight_unit = "kg",
            activity_goal_mins = 45L, daily_meals = 2L, is_active = 1L, sync_status = "SYNCED"
        )
        val medRepo = MedicationRepository(db, client = null)
        val med = medRepo.addMedication(
            petId = "pet-1",
            name = "Heartgard",
            dosage = "1 chew",
            frequency = "Monthly",
            reminderTimes = listOf("09:00"),
            startDate = "2026-12-23"
        )

        val uploadedStates = mutableListOf<Boolean>()
        val syncEngine = SyncEngine(db, client = null)
        var injectedMutation = false
        syncEngine.remoteUpsertOverride = { table, entity ->
            if (table == "medications" && entity is Medication) {
                uploadedStates.add(entity.isActive)
                if (!injectedMutation) {
                    injectedMutation = true
                    medRepo.setMedicationActive(med.id, false)
                }
            }
        }

        assertTrue(syncEngine.flushPendingSync().isSuccess)
        assertEquals("PENDING", db.petioDatabaseQueries.selectMedicationById(med.id).executeAsOne().sync_status)
        assertTrue(syncEngine.flushPendingSync().isSuccess)
        assertEquals(listOf(true, false), uploadedStates)
        assertEquals("SYNCED", db.petioDatabaseQueries.selectMedicationById(med.id).executeAsOne().sync_status)
        assertTrue(db.petioDatabaseQueries.selectPendingSync().executeAsList().isEmpty())
    }

    @Test
    fun testSyncEngineEncodesDefaultFieldsOnUpsert() = runTest {
        val (_, db) = createDbWithForeignKeys()
        db.petioDatabaseQueries.insertPet(
            id = "pet-1", owner_id = "11111111-1111-1111-1111-111111111111", name = "Mochi", species = "dog",
            breed = null, birth_date = null, gender = null, is_neutered = 0L,
            microchip_id = null, avatar_url = null, target_weight = 12.0, weight_unit = "kg",
            activity_goal_mins = 45L, daily_meals = 2L, is_active = 1L, sync_status = "PENDING"
        )
        db.petioDatabaseQueries.insertMedication(
            id = "med-1", pet_id = "pet-1", name = "Heartgard", dosage = "1 chew",
            frequency = "Monthly", reminder_times = "09:00", start_date = "2026-12-23",
            end_date = null, instructions = null, is_active = 1L, sync_status = "PENDING"
        )
        db.petioDatabaseQueries.insertPendingSync("ps-1", "pets", "pet-1", "INSERT", 100L, "11111111-1111-1111-1111-111111111111")
        db.petioDatabaseQueries.insertPendingSync("ps-2", "medications", "med-1", "UPDATE", 200L, "11111111-1111-1111-1111-111111111111")

        val bodiesByPath = mutableMapOf<String, String>()
        withMockHttpServer(
            handler = { _, path, _, body ->
                bodiesByPath[path] = body
                201 to "[]"
            }
        ) { baseUrl ->
            val client = createSupabaseClient(baseUrl, "test-key") {
                defaultSerializer = KotlinXSerializer(SupabaseConfig.defaultJson)
                install(Postgrest)
            }
            val engine = SyncEngine(db, client)
            engine.sessionProvider = { "mock-session" }
            engine.userIdProvider = { "11111111-1111-1111-1111-111111111111" }
            assertTrue(engine.flushPendingSync().isSuccess)
            val medBody = bodiesByPath["/rest/v1/medications"] ?: ""
            val petBody = bodiesByPath["/rest/v1/pets"] ?: ""
            assertTrue(medBody.contains("\"is_active\":true"), "Expected is_active=true in payload: $medBody")
            assertTrue(petBody.contains("\"activity_goal_mins\":45"), "Expected activity_goal_mins in payload: $petBody")
            assertTrue(petBody.contains("\"is_neutered\":false"), "Expected is_neutered in payload: $petBody")
        }
    }

    @Test
    fun testSyncEngineDispatchesDeleteAction() = runTest {
        val (_, db) = createDbWithForeignKeys()
        db.petioDatabaseQueries.insertPendingSync("ps-del", "meal_logs", "meal-99", "DELETE", 100L, "user-1")

        val deleted = mutableListOf<Pair<String, String>>()
        val engine = SyncEngine(db, client = null)
        engine.remoteDeleteOverride = { table, id -> deleted.add(table to id) }

        val res = engine.flushPendingSync()
        assertTrue(res.isSuccess)
        assertEquals(listOf("meal_logs" to "meal-99"), deleted)
        assertTrue(db.petioDatabaseQueries.selectPendingSync().executeAsList().isEmpty())
    }

    @Test
    fun testSyncEngineOrdersParentPetBeforeChildAndAvoidsCrossAccountHeadOfLineBlocking() = runTest {
        val (_, db) = createDbWithForeignKeys()
        db.petioDatabaseQueries.insertPet(
            id = "pet-a", owner_id = "user-a", name = "Alpha", species = "dog",
            breed = null, birth_date = null, gender = null, is_neutered = 0L,
            microchip_id = null, avatar_url = null, target_weight = null, weight_unit = "kg",
            activity_goal_mins = 45L, daily_meals = 2L, is_active = 1L, sync_status = "PENDING"
        )
        db.petioDatabaseQueries.insertPet(
            id = "pet-b", owner_id = "user-b", name = "Beta", species = "cat",
            breed = null, birth_date = null, gender = null, is_neutered = 0L,
            microchip_id = null, avatar_url = null, target_weight = null, weight_unit = "kg",
            activity_goal_mins = 30L, daily_meals = 2L, is_active = 1L, sync_status = "PENDING"
        )
        db.petioDatabaseQueries.insertMealLog(
            id = "meal-b", pet_id = "pet-b", food_type = "wet",
            portion_value = 100.0, portion_unit = "g", appetite = "all",
            logged_at = "2026-12-23T08:00:00Z", notes = null, sync_status = "PENDING"
        )
        // Intentionally insert child meal_b with earlier timestamp than pet_b
        db.petioDatabaseQueries.insertPendingSync("ps-meal-b", "meal_logs", "meal-b", "INSERT", 50L, "user-b")
        db.petioDatabaseQueries.insertPendingSync("ps-pet-a", "pets", "pet-a", "INSERT", 100L, "user-a")
        db.petioDatabaseQueries.insertPendingSync("ps-pet-b", "pets", "pet-b", "INSERT", 200L, "user-b")

        val order = mutableListOf<String>()
        val engine = SyncEngine(db, client = null)
        engine.remoteUpsertOverride = { table, entity ->
            if (table == "pets" && (entity as Pet).id == "pet-a") {
                throw RuntimeException("42501: RLS denied for user-a")
            }
            order.add(table)
        }

        val res = engine.flushPendingSync()
        assertTrue(res.isFailure)
        assertEquals(listOf("pets", "meal_logs"), order)
        assertEquals("PENDING", db.petioDatabaseQueries.selectPetById("pet-a").executeAsOne().sync_status)
        assertEquals("SYNCED", db.petioDatabaseQueries.selectPetById("pet-b").executeAsOne().sync_status)
        assertEquals("SYNCED", db.petioDatabaseQueries.selectMealLogById("meal-b").executeAsOne().sync_status)
    }

    @Test
    fun testGuestWritesStayLocalAndOfflineMigrationQueuesPendingSync() = runTest {
        val (_, db) = createDbWithForeignKeys()
        val requests = mutableListOf<String>()
        withMockHttpServer(
            handler = { method, path, _, _ ->
                requests.add("$method $path")
                201 to "[]"
            }
        ) { baseUrl ->
            val client = createSupabaseClient(baseUrl, "test-key") {
                install(Postgrest)
            }
            val net = FakeNetworkMonitor(initialOnline = false)
            val repo = PetRepository(db, client, net)
            val pet = repo.createPet(ownerId = "guest_owner", name = "Ghost", species = "cat")
            assertTrue(requests.isEmpty(), "Guest createPet should not hit remote Supabase: $requests")

            // Clear pending queue to prove migrateGuestPets explicitly enqueues migrated pets
            db.petioDatabaseQueries.selectPendingSync().executeAsList().forEach {
                db.petioDatabaseQueries.deletePendingSync(it.id)
            }

            repo.migrateGuestPets("user-123")
            assertTrue(requests.isEmpty(), "Offline migrateGuestPets should not hit remote Supabase: $requests")
            assertEquals("user-123", db.petioDatabaseQueries.selectPetById(pet.id).executeAsOne().owner_id)
            val queued = db.petioDatabaseQueries.selectPendingSync().executeAsList()
            assertEquals(1, queued.size)
            assertEquals(pet.id, queued.first().entity_id)
        }
    }

    @Test
    fun testRefreshPetDataPullsVaccinationsAndVetVisits() = runTest {
        val (driver, _) = createDbWithForeignKeys()
        val requestedPaths = mutableListOf<String>()
        withMockHttpServer(
            handler = { _, path, _, _ ->
                requestedPaths.add(path)
                when (path) {
                    "/rest/v1/vaccinations" -> 200 to """[{"id":"vac-1","pet_id":"pet-1","name":"Rabies","administered_date":"2026-01-01"}]"""
                    "/rest/v1/vet_visits" -> 200 to """[{"id":"vis-1","pet_id":"pet-1","visit_date":"2026-02-01","clinic_name":"City Vet","visit_type":"checkup"}]"""
                    else -> 200 to "[]"
                }
            }
        ) { baseUrl ->
            val client = createSupabaseClient(baseUrl, "test-key") {
                defaultSerializer = KotlinXSerializer(Json { encodeDefaults = true; ignoreUnknownKeys = true })
                install(Postgrest)
            }
            val container = PetioAppContainer(driver = driver, client = client)
            container.db.petioDatabaseQueries.insertPet(
                id = "pet-1", owner_id = "user-1", name = "Mochi", species = "dog",
                breed = null, birth_date = null, gender = null, is_neutered = 0L,
                microchip_id = null, avatar_url = null, target_weight = null, weight_unit = "kg",
                activity_goal_mins = 45L, daily_meals = 2L, is_active = 1L, sync_status = "SYNCED"
            )
            container.refreshPetData("pet-1")
            assertTrue("/rest/v1/vaccinations" in requestedPaths, "Expected vaccinations pull: $requestedPaths")
            assertTrue("/rest/v1/vet_visits" in requestedPaths, "Expected vet_visits pull: $requestedPaths")
            assertEquals(1, container.vaccinationRepository.observeVaccinations("pet-1").first().size)
            assertEquals(1, container.vetVisitRepository.observeVetVisits("pet-1").first().size)
        }
    }

    @Test
    fun testActivePetManagerPersistsAcrossContainerRestart() = runTest {
        val (driver, _) = createDbWithForeignKeys()
        val container1 = PetioAppContainer(driver = driver, client = null)
        container1.activePetManager.updateActiveOwnerId("user-42")
        container1.activePetManager.setActivePetId("pet-99")
        container1.activePetManager.setMedicationTaken("med-1", "2026-12-23", true)

        val container2 = PetioAppContainer(driver = driver, client = null)
        assertEquals("user-42", container2.activePetManager.lastActiveOwnerId)
        assertEquals("pet-99", container2.activePetManager.restoreLastActivePetId())
        assertTrue(container2.activePetManager.isMedicationTaken("med-1", "2026-12-23"))
    }

    @Test
    fun testAuthRepositoryPreservesDeactivatedAcrossCheckCurrentSession() {
        val repo = AuthRepository(client = null)
        repo.simulateSignIn("alice@example.com", isActive = false)
        assertTrue(repo.authState.value is AuthState.Deactivated)
        repo.checkCurrentSession()
        assertTrue(repo.authState.value is AuthState.Deactivated)
    }

    @Test
    fun testMedicationAlarmCalculatorRespectsTodayEndDateAndNumericTimeOrder() {
        val ongoing = MedicationAlarmCalculator.calculateRollingWindow(
            reminderTimes = listOf("20:00", "9:00"),
            startDate = "2026-01-01",
            currentTime = "10:00",
            daysAhead = 2,
            todayDate = "2026-11-08",
            endDate = "2026-11-09"
        )
        assertEquals(
            listOf("2026-11-08T20:00", "2026-11-09T09:00", "2026-11-09T20:00"),
            ongoing.map { it.datetimeString }
        )
    }

    @Test
    fun testWellnessRepositoriesSupportDeleteAndQueueDeleteAction() = runTest {
        val (_, db) = createDbWithForeignKeys()
        db.petioDatabaseQueries.insertPet(
            id = "pet-1", owner_id = "user-1", name = "Mochi", species = "dog",
            breed = null, birth_date = null, gender = null, is_neutered = 0L,
            microchip_id = null, avatar_url = null, target_weight = null, weight_unit = "kg",
            activity_goal_mins = 45L, daily_meals = 2L, is_active = 1L, sync_status = "SYNCED"
        )
        val mealRepo = MealRepository(db, null)
        val actRepo = ActivityRepository(db, null)
        val bathRepo = BathroomRepository(db, null)
        val moodRepo = MoodRepository(db, null)

        val meal = mealRepo.logMeal("pet-1", "kibble", 100.0, "g", "all")
        val act = actRepo.logActivity("pet-1", "walk", 20)
        val bath = bathRepo.logBathroom("pet-1", "urine")
        val mood = moodRepo.logMood("pet-1", "high", "happy")

        mealRepo.deleteMeal(meal.id)
        actRepo.deleteActivity(act.id)
        bathRepo.deleteBathroom(bath.id)
        moodRepo.deleteMood(mood.id)

        assertTrue(mealRepo.observeMealLogs("pet-1").first().isEmpty())
        assertTrue(actRepo.observeActivityLogs("pet-1").first().isEmpty())
        assertTrue(bathRepo.observeBathroomLogs("pet-1").first().isEmpty())
        assertTrue(moodRepo.observeMoodLogs("pet-1").first().isEmpty())
        val deleteActions = db.petioDatabaseQueries.selectPendingSync().executeAsList().filter { it.action == "DELETE" }
        assertEquals(4, deleteActions.size)
        assertFalse(deleteActions.isEmpty())
    }

    @Test
    fun testCrossAccountPendingDeleteIsPreservedWhenAnotherUserFlushes() = runTest {
        val (_, db) = createDbWithForeignKeys()
        db.petioDatabaseQueries.insertPendingSync("ps-a-del", "meal_logs", "meal-a", "DELETE", 100L, "user-a")
        db.petioDatabaseQueries.insertPendingSync("ps-b-del", "meal_logs", "meal-b", "DELETE", 200L, "user-b")

        val deleted = mutableListOf<String>()
        val engine = SyncEngine(db, client = null)
        engine.userIdProvider = { "user-b" }
        engine.remoteDeleteOverride = { _, id -> deleted.add(id) }

        assertTrue(engine.flushPendingSync().isSuccess)
        assertEquals(listOf("meal-b"), deleted)
        val remaining = db.petioDatabaseQueries.selectPendingSync().executeAsList()
        assertEquals(1, remaining.size)
        assertEquals("ps-a-del", remaining.first().id)
    }

    @Test
    fun testSqlDelightMigrationV1ToV2CreatesAppStateAndBackfillsPendingSyncOwnerId() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PetioDatabase.Schema.create(driver)
        // Recreate legacy v1 pending_sync without owner_id and drop app_state
        driver.execute(null, "DROP TABLE app_state;", 0)
        driver.execute(null, "DROP TABLE pending_sync;", 0)
        driver.execute(
            null,
            "CREATE TABLE pending_sync (id TEXT PRIMARY KEY NOT NULL, entity_type TEXT NOT NULL, entity_id TEXT NOT NULL, action TEXT NOT NULL, timestamp INTEGER NOT NULL);",
            0
        )
        driver.execute(
            null,
            "INSERT INTO pets (id, owner_id, name, species) VALUES ('pet-1', 'user-a', 'Mochi', 'dog');",
            0
        )
        driver.execute(
            null,
            "INSERT INTO pending_sync (id, entity_type, entity_id, action, timestamp) VALUES ('legacy-pet', 'pets', 'pet-1', 'INSERT', 100);",
            0
        )
        driver.execute(
            null,
            "INSERT INTO pending_sync (id, entity_type, entity_id, action, timestamp) VALUES ('legacy-orphan', 'meal_logs', 'deleted-meal', 'DELETE', 200);",
            0
        )
        assertEquals(2L, PetioDatabase.Schema.version)
        PetioDatabase.Schema.migrate(driver, 1L, 2L)

        val db = PetioDatabase(driver)
        db.petioDatabaseQueries.upsertAppState("last_active_owner_id", "user-migrated")
        assertEquals("user-migrated", db.petioDatabaseQueries.selectAppState("last_active_owner_id").executeAsOneOrNull())
        val rowsById = db.petioDatabaseQueries.selectPendingSync().executeAsList().associateBy { it.id }
        assertEquals("user-a", rowsById["legacy-pet"]?.owner_id)
        assertEquals("legacy_unknown", rowsById["legacy-orphan"]?.owner_id)
    }

    @Test
    fun testSyncEngineAbortsMidLoopWhenActiveUserChanges() = runTest {
        val (_, db) = createDbWithForeignKeys()
        db.petioDatabaseQueries.insertPendingSync("ps-1", "meal_logs", "meal-1", "DELETE", 100L, "user-a")
        db.petioDatabaseQueries.insertPendingSync("ps-2", "meal_logs", "meal-2", "DELETE", 200L, "user-a")

        val client = createSupabaseClient("http://127.0.0.1:1", "test-key") { install(Postgrest) }
        var currentUser = "user-a"
        val deleted = mutableListOf<String>()
        val engine = SyncEngine(db, client)
        engine.sessionProvider = { "mock-session" }
        engine.userIdProvider = { currentUser }
        engine.remoteDeleteOverride = { _, id ->
            deleted.add(id)
            currentUser = "user-b"
        }

        assertTrue(engine.flushPendingSync().isSuccess)
        assertEquals(listOf("meal-1"), deleted)
        val remaining = db.petioDatabaseQueries.selectPendingSync().executeAsList()
        assertEquals(listOf("ps-2"), remaining.map { it.id })
    }
}
