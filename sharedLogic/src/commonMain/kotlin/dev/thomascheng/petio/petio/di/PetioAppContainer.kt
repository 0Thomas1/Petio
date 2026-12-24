package dev.thomascheng.petio.petio.di

import app.cash.sqldelight.db.SqlDriver
import dev.thomascheng.petio.petio.data.auth.AuthRepository
import dev.thomascheng.petio.petio.data.medical.MedicationRepository
import dev.thomascheng.petio.petio.data.medical.VaccinationRepository
import dev.thomascheng.petio.petio.data.medical.VetVisitRepository
import dev.thomascheng.petio.petio.data.medical.WeightRepository
import dev.thomascheng.petio.petio.data.pets.PetRepository
import dev.thomascheng.petio.petio.data.storage.StorageRepository
import dev.thomascheng.petio.petio.data.supabase.SupabaseConfig
import dev.thomascheng.petio.petio.data.sync.SyncEngine
import dev.thomascheng.petio.petio.data.wellness.ActivityRepository
import dev.thomascheng.petio.petio.data.wellness.BathroomRepository
import dev.thomascheng.petio.petio.data.wellness.MealRepository
import dev.thomascheng.petio.petio.data.wellness.MoodRepository
import dev.thomascheng.petio.petio.db.PetioDatabase
import dev.thomascheng.petio.petio.domain.ActivePetManager
import dev.thomascheng.petio.petio.network.NetworkMonitor
import dev.thomascheng.petio.petio.notifications.ReminderScheduler
import io.github.jan.supabase.SupabaseClient

class PetioAppContainer(
    val driver: SqlDriver,
    val client: SupabaseClient? = SupabaseConfig.client,
    val networkMonitor: NetworkMonitor? = null,
    val reminderScheduler: ReminderScheduler? = null
) {
    val db: PetioDatabase = PetioDatabase(driver)

    val authRepository: AuthRepository = AuthRepository(client)
    val petRepository: PetRepository = PetRepository(db, client, networkMonitor)
    val mealRepository: MealRepository = MealRepository(db, client)
    val activityRepository: ActivityRepository = ActivityRepository(db, client)
    val bathroomRepository: BathroomRepository = BathroomRepository(db, client)
    val moodRepository: MoodRepository = MoodRepository(db, client)
    val weightRepository: WeightRepository = WeightRepository(db, client)
    val vaccinationRepository: VaccinationRepository = VaccinationRepository(db, client)
    val vetVisitRepository: VetVisitRepository = VetVisitRepository(db, client)
    val medicationRepository: MedicationRepository = MedicationRepository(db, client)
    val storageRepository: StorageRepository = StorageRepository(client)
    val activePetManager: ActivePetManager = ActivePetManager(db)
    val syncEngine: SyncEngine = SyncEngine(db, client, networkMonitor)

    suspend fun refreshPetData(petId: String) {
        syncEngine.flushPendingSync()
        activityRepository.pullActivitiesFromCloud(petId)
        mealRepository.pullMealsFromCloud(petId)
        bathroomRepository.pullBathroomLogsFromCloud(petId)
        moodRepository.pullMoodLogsFromCloud(petId)
        weightRepository.pullWeightsFromCloud(petId)
        medicationRepository.pullMedicationsFromCloud(petId)
        vaccinationRepository.pullVaccinationsFromCloud(petId)
        vetVisitRepository.pullVetVisitsFromCloud(petId)
    }
}
