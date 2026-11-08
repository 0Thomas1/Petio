# Petio Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build Petio, a cross-platform pet care mobile application targeting iOS and Android for tracking preventative health records and daily wellness habits, using Kotlin Multiplatform, Compose Multiplatform, SQLDelight local offline persistence, and Direct Supabase cloud backend.

**Architecture:** Kotlin Multiplatform repository pattern with offline-first optimistic caching in SQLDelight SQLite. Supabase handles Auth, PostgreSQL with Row-Level Security, and Storage. Reminders operate via a rolling 7-day native local alarm engine (Android `AlarmManager` with reboot receiver and iOS `UNUserNotificationCenter`) without third-party push dependencies.

**Tech Stack:** Kotlin 2.x, Compose Multiplatform, SQLDelight 2.x, `supabase-kt` 3.x, `androidx.navigation:navigation-compose`, `androidx.lifecycle:lifecycle-viewmodel-compose`, `kotlinx-datetime`, `com.benasher44:uuid`.

**Spec:** `docs/superpowers/specs/2026-11-08-petio-design.md`

## Global Constraints

- Android targetSdk: 35, minSdk: 26.
- iOS deployment target: iOS 15.0+.
- All offline entities use client-generated Version 4 UUIDs (`com.benasher44:uuid`).
- Historical event logs use UTC ISO-8601 timestamps (`kotlinx.datetime.Instant`).
- Medication reminder schedules use local wall-clock strings (`HH:mm`) to prevent timezone shifting.
- All database queries enforce Row-Level Security (RLS) checked against `auth.uid() = owner_id`.
- Pet avatars use public bucket `pet-avatars`, while medical documents use private bucket `medical-records` with signed URLs.
- Account deactivation uses soft-deletion (`is_active = false`, `deactivated_at = now()`) with a 30-day recovery window.

## Review Focus

1. **Android Reboot Alarm Erasure:** Verify `BootReceiver` catches `android.intent.action.BOOT_COMPLETED` and reschedules active alarms from SQLDelight.
2. **iOS 64-Notification Cap:** Verify the rolling 7-day schedule window limits active iOS notifications to ≤ 28 items even with multiple daily medications.
3. **Offline Sync Queue FIFO & Resilience:** Verify pending offline writes survive app restart and flush in FIFO order upon network reconnection.
4. **Timezone Invariance for Medication Alarms:** Verify a schedule set for "08:00" fires at 8:00 AM local time regardless of UTC offset or daylight saving changes.
5. **App Store Soft Deactivation & Recovery:** Verify deactivating an account sets `is_active = false` and logging back in presents the reactivation prompt instead of data corruption.

---

### Task 1: Dependencies & Gradle Configuration

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `build.gradle.kts`
- Modify: `sharedLogic/build.gradle.kts`
- Modify: `sharedUI/build.gradle.kts`
- Test: `./gradlew :sharedLogic:assemble`

**Interfaces:**
- Consumes: Existing Gradle multiplatform project.
- Produces: Compiled dependencies for `supabase-kt`, `sqldelight`, `uuid`, `kotlinx-datetime`, and `navigation-compose`.

- [ ] **Step 1: Update `gradle/libs.versions.toml` with required dependencies**

Add library versions and declarations:
* `sqldelight = "2.0.2"`
* `supabase = "3.1.1"`
* `uuid = "0.8.4"`
* `kotlinx-datetime = "0.6.1"`
* `navigation-compose = "2.8.0-alpha10"`
* `lifecycle-compose = "2.8.4"`

- [ ] **Step 2: Configure plugins and dependencies in `sharedLogic/build.gradle.kts` and `sharedUI/build.gradle.kts`**

Apply `app.cash.sqldelight` plugin in `sharedLogic`. Add Supabase (`bom`, `gotrue-kt`, `postgrest-kt`, `storage-kt`), SQLDelight driver dependencies (`android-driver`, `native-driver`), and `kotlinx-datetime` in `commonMain.dependencies`.

- [ ] **Step 3: Run Gradle assemble to verify build passes**

Run: `./gradlew :sharedLogic:assemble`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add gradle/libs.versions.toml build.gradle.kts sharedLogic/build.gradle.kts sharedUI/build.gradle.kts
git commit -m "chore: configure dependencies for supabase, sqldelight, and navigation"
```

---

### Task 2: SQLDelight Schema & Local Database Layer

**Files:**
- Create: `sharedLogic/src/commonMain/sqldelight/dev/thomascheng/petio/petio/PetioDatabase.sq`
- Create: `sharedLogic/src/commonMain/kotlin/dev/thomascheng/petio/petio/data/local/DatabaseDriverFactory.kt`
- Create: `sharedLogic/src/androidMain/kotlin/dev/thomascheng/petio/petio/data/local/DatabaseDriverFactory.android.kt`
- Create: `sharedLogic/src/iosMain/kotlin/dev/thomascheng/petio/petio/data/local/DatabaseDriverFactory.ios.kt`
- Test: `sharedLogic/src/commonTest/kotlin/dev/thomascheng/petio/petio/data/local/PetioDatabaseTest.kt`

**Interfaces:**
- Consumes: `app.cash.sqldelight` runtime.
- Produces: `PetioDatabase` queries for `pets`, `weight_logs`, `vaccinations`, `medications`, `vet_visits`, `meal_logs`, `activity_logs`, `bathroom_logs`, `mood_logs`, and `pending_sync`.

- [ ] **Step 1: Write SQLDelight schema definitions in `PetioDatabase.sq`**

Define tables matching the spec with columns for `id TEXT PRIMARY KEY`, foreign keys, fields, and `sync_status TEXT NOT NULL DEFAULT 'SYNCED'`. Define CRUD queries: `insertPet`, `selectPetsByOwner`, `insertMealLog`, `selectMealLogsByPet`, `insertPendingSync`, `selectPendingSync`.

- [ ] **Step 2: Write failing unit test `PetioDatabaseTest.kt`**

```kotlin
class PetioDatabaseTest {
    @Test
    fun testInsertAndQueryPet() {
        val driver = createInMemorySqliteDriver()
        val db = PetioDatabase(driver)
        db.petioDatabaseQueries.insertPet("uuid-1", "user-1", "Max", "dog", "Golden", "2020-01-01", "male", 1L, null, null, 30.0, "kg", 1L, "SYNCED")
        val pet = db.petioDatabaseQueries.selectPetsByOwner("user-1").executeAsList().first()
        assertEquals("Max", pet.name)
    }
}
```

- [ ] **Step 3: Run test to verify it fails**

Run: `./gradlew :sharedLogic:testAndroidHostTest`
Expected: Compilation failure or FAIL (database files not generated yet).

- [ ] **Step 4: Configure `sqldelight` block in `sharedLogic/build.gradle.kts` and implement driver factory**

Configure database package `dev.thomascheng.petio.petio.db` and implement `expect/actual class DatabaseDriverFactory`.

- [ ] **Step 5: Run tests and verify they pass**

Run: `./gradlew :sharedLogic:testAndroidHostTest`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add sharedLogic/src/
git commit -m "feat: setup SQLDelight schema and local database queries"
```

---

### Task 3: Domain Models & Supabase Client Initialization

**Files:**
- Create: `sharedLogic/src/commonMain/kotlin/dev/thomascheng/petio/petio/domain/models/Pet.kt`
- Create: `sharedLogic/src/commonMain/kotlin/dev/thomascheng/petio/petio/domain/models/HealthLogs.kt`
- Create: `sharedLogic/src/commonMain/kotlin/dev/thomascheng/petio/petio/data/supabase/SupabaseConfig.kt`
- Create: `sharedLogic/src/commonMain/kotlin/dev/thomascheng/petio/petio/data/auth/AuthRepository.kt`
- Test: `sharedLogic/src/commonTest/kotlin/dev/thomascheng/petio/petio/data/auth/AuthRepositoryTest.kt`

**Interfaces:**
- Consumes: `supabase-kt` (`Auth`, `PostgREST`).
- Produces: `AuthRepository` with `signUp(email, pass)`, `signIn(email, pass)`, `signOut()`, `deactivateAccount()`, `reactivateAccount()`.

- [ ] **Step 1: Define domain data classes in `domain/models/`**

Create `Pet`, `WeightLog`, `Vaccination`, `Medication`, `VetVisit`, `MealLog`, `ActivityLog`, `BathroomLog`, `MoodLog`, `Profile` with `@Serializable`.

- [ ] **Step 2: Write failing unit test for `AuthRepository` state machine**

```kotlin
@Test
fun testInitialAuthStateIsUnauthenticated() = runTest {
    val authRepo = AuthRepository(mockSupabaseClient)
    assertEquals(AuthState.Unauthenticated, authRepo.authState.value)
}
```

- [ ] **Step 3: Run test to verify it fails**

Run: `./gradlew :sharedLogic:testAndroidHostTest`
Expected: FAIL

- [ ] **Step 4: Implement `AuthRepository` and Supabase client provider**

Implement token handling, session observation, soft-deactivation (updating `profiles.is_active = false`), and reactivation.

- [ ] **Step 5: Run tests to verify they pass**

Run: `./gradlew :sharedLogic:testAndroidHostTest`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add sharedLogic/src/
git commit -m "feat: implement domain models and Supabase AuthRepository"
```

---

### Task 4: Pet Repository & Active Pet State Management

**Files:**
- Create: `sharedLogic/src/commonMain/kotlin/dev/thomascheng/petio/petio/data/pets/PetRepository.kt`
- Create: `sharedLogic/src/commonMain/kotlin/dev/thomascheng/petio/petio/domain/ActivePetManager.kt`
- Test: `sharedLogic/src/commonTest/kotlin/dev/thomascheng/petio/petio/data/pets/PetRepositoryTest.kt`

**Interfaces:**
- Consumes: `PetioDatabase`, `SupabaseClient`.
- Produces: `PetRepository.observePets()`, `createPet()`, `updatePet()`, and `ActivePetManager.activePet: StateFlow<Pet?>`.

- [ ] **Step 1: Write failing test for `PetRepository` optimistic creation**

```kotlin
@Test
fun testCreatePetGeneratesUuidAndSavesLocally() = runTest {
    val repo = PetRepository(db, mockSupabase)
    val pet = repo.createPet(name = "Luna", species = "cat", breed = "Siamese")
    assertNotNull(pet.id)
    assertEquals("Luna", db.petioDatabaseQueries.selectPetsByOwner(currentUserId).executeAsList().first().name)
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :sharedLogic:testAndroidHostTest`
Expected: FAIL

- [ ] **Step 3: Implement `PetRepository` using client-generated v4 UUIDs and optimistic local caching**

Generate UUID v4 (`com.benasher44.uuid.uuid4().toString()`), write to SQLite with `sync_status = PENDING`, then push to Supabase PostgREST asynchronously.

- [ ] **Step 4: Implement `ActivePetManager` to hold and switch current pet**

- [ ] **Step 5: Run tests and verify they pass**

Run: `./gradlew :sharedLogic:testAndroidHostTest`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add sharedLogic/src/
git commit -m "feat: implement PetRepository and ActivePetManager"
```

---

### Task 5: Daily Wellness Repositories & Offline Sync Engine

**Files:**
- Create: `sharedLogic/src/commonMain/kotlin/dev/thomascheng/petio/petio/data/wellness/MealRepository.kt`
- Create: `sharedLogic/src/commonMain/kotlin/dev/thomascheng/petio/petio/data/wellness/ActivityRepository.kt`
- Create: `sharedLogic/src/commonMain/kotlin/dev/thomascheng/petio/petio/data/wellness/BathroomRepository.kt`
- Create: `sharedLogic/src/commonMain/kotlin/dev/thomascheng/petio/petio/data/wellness/MoodRepository.kt`
- Create: `sharedLogic/src/commonMain/kotlin/dev/thomascheng/petio/petio/data/sync/SyncEngine.kt`
- Test: `sharedLogic/src/commonTest/kotlin/dev/thomascheng/petio/petio/data/wellness/MealRepositoryTest.kt`
- Test: `sharedLogic/src/commonTest/kotlin/dev/thomascheng/petio/petio/data/sync/SyncEngineTest.kt`

**Interfaces:**
- Consumes: `PetioDatabase`, `SupabaseClient`.
- Produces: Typed logging APIs for meals, walks, bathroom, mood, and `SyncEngine.flushPendingSync()`.

- [ ] **Step 1: Write failing test for `SyncEngine` flushing pending offline writes in FIFO order**

```kotlin
@Test
fun testSyncEngineFlushesPendingItemsInFifoOrder() = runTest {
    db.petioDatabaseQueries.insertPendingSync("p-1", "meal_logs", "uuid-1", "INSERT", 100L)
    db.petioDatabaseQueries.insertPendingSync("p-2", "meal_logs", "uuid-2", "INSERT", 200L)
    val syncEngine = SyncEngine(db, mockSupabase)
    syncEngine.flushPendingSync()
    assertTrue(db.petioDatabaseQueries.selectPendingSync().executeAsList().isEmpty())
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :sharedLogic:testAndroidHostTest`
Expected: FAIL

- [ ] **Step 3: Implement discrete wellness repositories and `SyncEngine`**

Implement `logMeal`, `logActivity`, `logBathroom`, `logMood` with UTC timestamp capture. `SyncEngine` reads pending rows ordered by timestamp, executes batch upserts to Supabase, and updates local `sync_status = 'SYNCED'`.

- [ ] **Step 4: Run tests and verify they pass**

Run: `./gradlew :sharedLogic:testAndroidHostTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add sharedLogic/src/
git commit -m "feat: implement daily wellness repositories and offline SyncEngine"
```

---

### Task 6: Preventative Medical Repositories (Weight, Vaccines, Vet Visits)

**Files:**
- Create: `sharedLogic/src/commonMain/kotlin/dev/thomascheng/petio/petio/data/medical/WeightRepository.kt`
- Create: `sharedLogic/src/commonMain/kotlin/dev/thomascheng/petio/petio/data/medical/VaccinationRepository.kt`
- Create: `sharedLogic/src/commonMain/kotlin/dev/thomascheng/petio/petio/data/medical/VetVisitRepository.kt`
- Test: `sharedLogic/src/commonTest/kotlin/dev/thomascheng/petio/petio/data/medical/WeightRepositoryTest.kt`

**Interfaces:**
- Consumes: `PetioDatabase`, `SupabaseClient` (PostgREST + Storage).
- Produces: Medical records querying, signed URL generator for private `medical-records` bucket.

- [ ] **Step 1: Write failing test for `WeightRepository` trend computation**

```kotlin
@Test
fun testWeightProgressionOrdering() = runTest {
    val repo = WeightRepository(db, mockSupabase)
    repo.logWeight("pet-1", 10.0, "2026-01-01T00:00:00Z")
    repo.logWeight("pet-1", 10.5, "2026-02-01T00:00:00Z")
    val list = repo.getWeightHistory("pet-1").first()
    assertEquals(10.0, list[0].weight)
    assertEquals(10.5, list[1].weight)
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :sharedLogic:testAndroidHostTest`
Expected: FAIL

- [ ] **Step 3: Implement `WeightRepository`, `VaccinationRepository`, and `VetVisitRepository`**

Include signed URL resolution for vaccine certificates and vet invoices via `supabase.storage.from("medical-records").createSignedUrl(path, expiresIn = 3600)`.

- [ ] **Step 4: Run tests and verify they pass**

Run: `./gradlew :sharedLogic:testAndroidHostTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add sharedLogic/src/
git commit -m "feat: implement medical records repositories and signed storage URL fetching"
```

---

### Task 7: Local Notification Scheduler & Reboot Receiver

**Files:**
- Create: `sharedLogic/src/commonMain/kotlin/dev/thomascheng/petio/petio/notifications/ReminderScheduler.kt`
- Create: `sharedLogic/src/commonMain/kotlin/dev/thomascheng/petio/petio/notifications/MedicationAlarmCalculator.kt`
- Create: `sharedLogic/src/androidMain/kotlin/dev/thomascheng/petio/petio/notifications/AndroidReminderScheduler.kt`
- Create: `sharedLogic/src/androidMain/kotlin/dev/thomascheng/petio/petio/notifications/BootReceiver.kt`
- Create: `sharedLogic/src/iosMain/kotlin/dev/thomascheng/petio/petio/notifications/IosReminderScheduler.kt`
- Modify: `androidApp/src/main/AndroidManifest.xml` (add `RECEIVE_BOOT_COMPLETED` permission & receiver)
- Test: `sharedLogic/src/commonTest/kotlin/dev/thomascheng/petio/petio/notifications/MedicationAlarmCalculatorTest.kt`

**Interfaces:**
- Consumes: `kotlinx-datetime`, local database medication schedules.
- Produces: `ReminderScheduler` platform implementations; `MedicationAlarmCalculator` rolling 7-day window.

- [ ] **Step 1: Write failing test for `MedicationAlarmCalculator` rolling 7-day bounds**

```kotlin
@Test
fun testRolling7DayWindowLimitsNotificationCount() {
    val times = listOf("08:00", "20:00") // Twice daily
    val alarms = MedicationAlarmCalculator.calculateRollingWindow(times, startDate = "2026-11-08", daysAhead = 7)
    assertEquals(14, alarms.size)
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :sharedLogic:testAndroidHostTest`
Expected: FAIL

- [ ] **Step 3: Implement `MedicationAlarmCalculator` and `ReminderScheduler`**

Implement rolling window generation.
Implement `AndroidReminderScheduler` with `AlarmManager.setExactAndAllowWhileIdle()`.
Implement `BootReceiver` listening to `android.intent.action.BOOT_COMPLETED`.
Implement `IosReminderScheduler` with `UNUserNotificationCenter` and `UNCalendarNotificationTrigger`.

- [ ] **Step 4: Run tests and verify they pass**

Run: `./gradlew :sharedLogic:testAndroidHostTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add sharedLogic/src/ androidApp/src/main/AndroidManifest.xml
git commit -m "feat: implement local reminder scheduler with Android BootReceiver and iOS rolling window"
```

---

### Task 8: Navigation Shell & ViewModels in `sharedUI`

**Files:**
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/navigation/PetioNavGraph.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/components/PetioTopBar.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/components/PetioBottomBar.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/viewmodels/HomeViewModel.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/viewmodels/MedicalViewModel.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/viewmodels/AuthViewModel.kt`
- Modify: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/App.kt`

**Interfaces:**
- Consumes: Jetpack Navigation Compose, ViewModels, Repositories from `sharedLogic`.
- Produces: Composable app shell with Top Pet Selector and Bottom Nav (`Wellness`, `Medical`, `Profile`).

- [ ] **Step 1: Define navigation routes in `navigation/PetioNavGraph.kt`**

Declare typed routes: `AuthRoute`, `HomeRoute`, `MedicalRoute`, `ProfileRoute`, `AddPetRoute`.

- [ ] **Step 2: Build `PetioTopBar` with Active Pet Selector chips and Add Pet button**

- [ ] **Step 3: Build `PetioBottomBar` with icons for Wellness, Medical, and Profile**

- [ ] **Step 4: Wire `App.kt` to initialize `PetioNavGraph` with `NavHost`**

- [ ] **Step 5: Verify build compiles cleanly**

Run: `./gradlew :sharedUI:assemble`
Expected: BUILD SUCCESSFUL

- [ ] **Step 6: Commit**

```bash
git add sharedUI/src/
git commit -m "feat: create Compose Multiplatform navigation shell, top bar, and bottom bar"
```

---

### Task 9: Daily Wellness Screens & Quick-Action Logging Sheets

**Files:**
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/screens/HomeScreen.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/sheets/LogMealBottomSheet.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/sheets/LogActivityBottomSheet.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/sheets/LogBathroomBottomSheet.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/sheets/LogMoodBottomSheet.kt`

**Interfaces:**
- Consumes: `HomeViewModel`, `MealRepository`, `ActivityRepository`, `BathroomRepository`, `MoodRepository`.
- Produces: Daily timeline feed, today's summary card, and interactive logging sheets.

- [ ] **Step 1: Implement `HomeScreen` with Today's Summary card and quick-action buttons**

Add 4 action buttons: `+ Meal`, `+ Walk`, `+ Bathroom`, `+ Mood`.

- [ ] **Step 2: Implement `LogMealBottomSheet` with portion selector and appetite buttons**

- [ ] **Step 3: Implement `LogBathroomBottomSheet` with Bristol Stool score selector**

- [ ] **Step 4: Implement `LogActivityBottomSheet` with duration and activity type**

- [ ] **Step 5: Implement `LogMoodBottomSheet` with energy level and mood tags**

- [ ] **Step 6: Verify build compiles cleanly**

Run: `./gradlew :sharedUI:assemble`
Expected: BUILD SUCCESSFUL

- [ ] **Step 7: Commit**

```bash
git add sharedUI/src/
git commit -m "feat: implement Daily Wellness screen and quick-action bottom sheets"
```

---

### Task 10: Medical Records Screen & Custom Canvas Weight Curve

**Files:**
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/screens/MedicalScreen.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/components/WeightTrendCanvasChart.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/components/MedicationCard.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/components/VaccinationCard.kt`

**Interfaces:**
- Consumes: `MedicalViewModel`, `WeightRepository`, `VaccinationRepository`.
- Produces: Custom Compose Canvas line chart for weight history, medication dose checkboxes, and vaccination badges.

- [ ] **Step 1: Implement `WeightTrendCanvasChart.kt` using Compose `Canvas`**

Draw coordinate axes, smooth Bezier path connecting weight points, circle points with weight labels, and a dashed horizontal target weight line.

- [ ] **Step 2: Implement `MedicationCard.kt` with dosage, reminder time badge, and "Taken Today" toggle**

- [ ] **Step 3: Implement `VaccinationCard.kt` with status badge ("Up to Date" vs "Due Soon") and certificate viewer trigger**

- [ ] **Step 4: Assemble `MedicalScreen.kt` organizing weight, medications, vaccines, and vet visits into tabs or scrollable sections**

- [ ] **Step 5: Verify build compiles cleanly**

Run: `./gradlew :sharedUI:assemble`
Expected: BUILD SUCCESSFUL

- [ ] **Step 6: Commit**

```bash
git add sharedUI/src/
git commit -m "feat: implement Medical screen with Canvas weight chart and medication tracker"
```

---

### Task 11: Vet Summary Export & Apple Account Recovery Flow

**Files:**
- Create: `sharedLogic/src/commonMain/kotlin/dev/thomascheng/petio/petio/export/VetSummaryFormatter.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/screens/ProfileScreen.kt`
- Create: `sharedUI/src/commonMain/kotlin/dev/thomascheng/petio/petio/ui/screens/VetSummaryScreen.kt`
- Create: `sharedLogic/src/commonMain/kotlin/dev/thomascheng/petio/petio/platform/ShareSheet.kt`
- Create: `sharedLogic/src/androidMain/kotlin/dev/thomascheng/petio/petio/platform/ShareSheet.android.kt`
- Create: `sharedLogic/src/iosMain/kotlin/dev/thomascheng/petio/petio/platform/ShareSheet.ios.kt`
- Test: `sharedLogic/src/commonTest/kotlin/dev/thomascheng/petio/petio/export/VetSummaryFormatterTest.kt`

**Interfaces:**
- Consumes: Active pet data, medical records, recent habits.
- Produces: Formatted plain-text health report, native OS share sheet invocation, and soft account deactivation/reactivation dialogs.

- [ ] **Step 1: Write failing test for `VetSummaryFormatter`**

```kotlin
@Test
fun testVetSummaryIncludesPetNameAndVaccines() {
    val summary = VetSummaryFormatter.format(samplePet, sampleWeights, sampleVaccines, sampleMedications)
    assertTrue(summary.contains("PET HEALTH SUMMARY: Max"))
    assertTrue(summary.contains("Vaccinations:"))
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :sharedLogic:testAndroidHostTest`
Expected: FAIL

- [ ] **Step 3: Implement `VetSummaryFormatter` and platform `ShareSheet` bridge**

Implement `ShareSheet` on Android using `Intent.ACTION_SEND` and on iOS using `UIActivityViewController`.

- [ ] **Step 4: Build `ProfileScreen.kt` with Soft Deactivation action and `VetSummaryScreen.kt` with Share button**

Include 30-day account recovery notification when deactivated users log back in.

- [ ] **Step 5: Run tests and verify they pass**

Run: `./gradlew :sharedLogic:testAndroidHostTest`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add sharedLogic/src/ sharedUI/src/
git commit -m "feat: implement Vet Summary export and Apple Guideline account recovery flow"
```

---

### Task 12: End-to-End Build Verification

**Files:**
- Test: Android Debug APK build
- Test: iOS Shared Framework build

- [ ] **Step 1: Run full test suites on Android host**

Run: `./gradlew :sharedLogic:testAndroidHostTest :sharedUI:testAndroidHostTest`
Expected: ALL TESTS PASS

- [ ] **Step 2: Assemble Android App Debug APK**

Run: `./gradlew :androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL with generated `.apk`

- [ ] **Step 3: Compile iOS framework target**

Run: `./gradlew :sharedLogic:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Final commit and tag**

```bash
git commit --allow-empty -m "chore: verify Petio full-stack build across Android and iOS targets"
```
