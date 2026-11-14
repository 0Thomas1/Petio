package dev.thomascheng.petio.petio.domain

import dev.thomascheng.petio.petio.domain.models.Pet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ActivePetManager {
    private val _activePet = MutableStateFlow<Pet?>(null)
    val activePet: StateFlow<Pet?> = _activePet.asStateFlow()

    private val _lastActivePetId = MutableStateFlow<String?>(null)
    val lastActivePetIdFlow: StateFlow<String?> = _lastActivePetId.asStateFlow()

    var lastActivePetId: String?
        get() = _lastActivePetId.value
        set(value) {
            _lastActivePetId.value = value
        }

    private val _lastActiveOwnerId = MutableStateFlow<String>("guest_owner")
    val lastActiveOwnerIdFlow: StateFlow<String> = _lastActiveOwnerId.asStateFlow()

    var lastActiveOwnerId: String
        get() = _lastActiveOwnerId.value
        set(value) {
            if (value.isNotBlank()) {
                _lastActiveOwnerId.value = value
            }
        }

    fun updateActiveOwnerId(ownerId: String?) {
        if (!ownerId.isNullOrBlank()) {
            _lastActiveOwnerId.value = ownerId
        }
    }

    fun resetActiveOwner() {
        _lastActiveOwnerId.value = "guest_owner"
    }

    fun setActivePet(pet: Pet?) {
        _activePet.value = pet
        if (pet != null) {
            _lastActivePetId.value = pet.id
        }
    }

    fun setActivePetId(petId: String?) {
        _lastActivePetId.value = petId
    }

    fun restoreLastActivePetId(): String? = _lastActivePetId.value
}
