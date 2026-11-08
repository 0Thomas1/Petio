package dev.thomascheng.petio.petio.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.thomascheng.petio.petio.data.medical.VaccinationRepository
import dev.thomascheng.petio.petio.data.medical.VetVisitRepository
import dev.thomascheng.petio.petio.data.medical.WeightRepository
import dev.thomascheng.petio.petio.domain.ActivePetManager
import dev.thomascheng.petio.petio.domain.models.Pet
import dev.thomascheng.petio.petio.domain.models.Vaccination
import dev.thomascheng.petio.petio.domain.models.VetVisit
import dev.thomascheng.petio.petio.domain.models.WeightLog
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class MedicalUiState(
    val activePet: Pet? = null,
    val weights: List<WeightLog> = emptyList(),
    val vaccinations: List<Vaccination> = emptyList(),
    val vetVisits: List<VetVisit> = emptyList()
)

class MedicalViewModel(
    private val activePetManager: ActivePetManager,
    private val weightRepository: WeightRepository,
    private val vaccinationRepository: VaccinationRepository,
    private val vetVisitRepository: VetVisitRepository
) : ViewModel() {

    val activePet: StateFlow<Pet?> = activePetManager.activePet

    fun logWeight(petId: String, weight: Double, notes: String? = null) {
        viewModelScope.launch {
            weightRepository.logWeight(petId, weight, notes)
        }
    }

    fun recordVaccination(petId: String, name: String, date: String, nextDue: String? = null, clinic: String? = null) {
        viewModelScope.launch {
            vaccinationRepository.recordVaccination(petId, name, date, nextDue, clinic)
        }
    }

    fun recordVetVisit(petId: String, date: String, clinic: String, reason: String, notes: String? = null, cost: Double? = null) {
        viewModelScope.launch {
            vetVisitRepository.recordVetVisit(petId, date, clinic, visitType = reason, notes = notes, cost = cost)
        }
    }
}
