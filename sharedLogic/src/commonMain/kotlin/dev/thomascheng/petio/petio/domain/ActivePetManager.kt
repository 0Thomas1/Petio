package dev.thomascheng.petio.petio.domain

import dev.thomascheng.petio.petio.db.PetioDatabase
import dev.thomascheng.petio.petio.domain.models.Pet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ActivePetManager(private val db: PetioDatabase? = null) {
    private val _activePet = MutableStateFlow<Pet?>(null)
    val activePet: StateFlow<Pet?> = _activePet.asStateFlow()

    private val _lastActivePetId = MutableStateFlow<String?>(readPersisted(KEY_ACTIVE_PET_ID))
    val lastActivePetIdFlow: StateFlow<String?> = _lastActivePetId.asStateFlow()

    var lastActivePetId: String?
        get() = _lastActivePetId.value
        set(value) {
            _lastActivePetId.value = value
            persist(KEY_ACTIVE_PET_ID, value)
        }

    private val _lastActiveOwnerId = MutableStateFlow<String>(
        readPersisted(KEY_ACTIVE_OWNER_ID)?.takeIf { it.isNotBlank() } ?: DEFAULT_OWNER_ID
    )
    val lastActiveOwnerIdFlow: StateFlow<String> = _lastActiveOwnerId.asStateFlow()

    var lastActiveOwnerId: String
        get() = _lastActiveOwnerId.value
        set(value) {
            if (value.isNotBlank()) {
                _lastActiveOwnerId.value = value
                persist(KEY_ACTIVE_OWNER_ID, value)
            }
        }

    fun updateActiveOwnerId(ownerId: String?) {
        if (!ownerId.isNullOrBlank()) {
            _lastActiveOwnerId.value = ownerId
            persist(KEY_ACTIVE_OWNER_ID, ownerId)
        }
    }

    fun resetActiveOwner() {
        _lastActiveOwnerId.value = DEFAULT_OWNER_ID
        persist(KEY_ACTIVE_OWNER_ID, DEFAULT_OWNER_ID)
    }

    fun setActivePet(pet: Pet?) {
        _activePet.value = pet
        if (pet != null) {
            _lastActivePetId.value = pet.id
            persist(KEY_ACTIVE_PET_ID, pet.id)
        }
    }

    fun setActivePetId(petId: String?) {
        _lastActivePetId.value = petId
        persist(KEY_ACTIVE_PET_ID, petId)
    }

    fun restoreLastActivePetId(): String? = _lastActivePetId.value

    fun isMedicationTaken(medId: String, date: String): Boolean {
        return readPersisted(medTakenKey(medId, date)) == "1"
    }

    fun setMedicationTaken(medId: String, date: String, taken: Boolean) {
        persist(medTakenKey(medId, date), if (taken) "1" else null)
    }

    private fun readPersisted(key: String): String? {
        return runCatching {
            db?.petioDatabaseQueries?.selectAppState(key)?.executeAsOneOrNull()
        }.getOrNull()
    }

    private fun persist(key: String, value: String?) {
        runCatching {
            val queries = db?.petioDatabaseQueries ?: return
            if (value == null) {
                queries.deleteAppState(key)
            } else {
                queries.upsertAppState(key, value)
            }
        }
    }

    companion object {
        private const val DEFAULT_OWNER_ID = "guest_owner"
        private const val KEY_ACTIVE_PET_ID = "last_active_pet_id"
        private const val KEY_ACTIVE_OWNER_ID = "last_active_owner_id"

        private fun medTakenKey(medId: String, date: String): String = "med_taken:$medId:$date"
    }
}
