package dev.thomascheng.petio.petio.domain

import dev.thomascheng.petio.petio.domain.models.Pet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ActivePetManager {
    private val _activePet = MutableStateFlow<Pet?>(null)
    val activePet: StateFlow<Pet?> = _activePet.asStateFlow()

    fun setActivePet(pet: Pet?) {
        _activePet.value = pet
    }
}
