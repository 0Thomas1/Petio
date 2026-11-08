package dev.thomascheng.petio.petio.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.thomascheng.petio.petio.data.pets.PetRepository
import dev.thomascheng.petio.petio.data.wellness.ActivityRepository
import dev.thomascheng.petio.petio.data.wellness.BathroomRepository
import dev.thomascheng.petio.petio.data.wellness.MealRepository
import dev.thomascheng.petio.petio.data.wellness.MoodRepository
import dev.thomascheng.petio.petio.domain.ActivePetManager
import dev.thomascheng.petio.petio.domain.models.ActivityLog
import dev.thomascheng.petio.petio.domain.models.BathroomLog
import dev.thomascheng.petio.petio.domain.models.MealLog
import dev.thomascheng.petio.petio.domain.models.MoodLog
import dev.thomascheng.petio.petio.domain.models.Pet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val activePet: Pet? = null,
    val allPets: List<Pet> = emptyList(),
    val meals: List<MealLog> = emptyList(),
    val activities: List<ActivityLog> = emptyList(),
    val bathrooms: List<BathroomLog> = emptyList(),
    val moods: List<MoodLog> = emptyList()
)

class HomeViewModel(
    private val activePetManager: ActivePetManager,
    private val petRepository: PetRepository,
    private val mealRepository: MealRepository,
    private val activityRepository: ActivityRepository,
    private val bathroomRepository: BathroomRepository,
    private val moodRepository: MoodRepository
) : ViewModel() {

    val activePet: StateFlow<Pet?> = activePetManager.activePet

    fun selectPet(pet: Pet) {
        activePetManager.setActivePet(pet)
    }

    fun logMeal(petId: String, foodType: String, portion: Double, unit: String, appetite: String, notes: String? = null) {
        viewModelScope.launch {
            mealRepository.logMeal(petId, foodType, portion, unit, appetite, notes)
        }
    }

    fun logActivity(petId: String, type: String, minutes: Int, notes: String? = null) {
        viewModelScope.launch {
            activityRepository.logActivity(petId, type, minutes, notes)
        }
    }

    fun logBathroom(petId: String, type: String, stoolScore: String? = null, hasAbnormality: Boolean = false, notes: String? = null) {
        viewModelScope.launch {
            bathroomRepository.logBathroom(petId, type, stoolScore, hasAbnormality, notes)
        }
    }

    fun logMood(petId: String, energy: String, mood: String, notes: String? = null) {
        viewModelScope.launch {
            moodRepository.logMood(petId, energy, mood, notes)
        }
    }
}
