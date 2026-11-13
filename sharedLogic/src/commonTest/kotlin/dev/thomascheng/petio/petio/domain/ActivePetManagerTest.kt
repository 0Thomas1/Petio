package dev.thomascheng.petio.petio.domain

import dev.thomascheng.petio.petio.domain.models.Pet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ActivePetManagerTest {

    @Test
    fun testInitialStateIsNull() {
        val manager = ActivePetManager()
        assertNull(manager.activePet.value)
        assertNull(manager.lastActivePetId)
        assertNull(manager.restoreLastActivePetId())
    }

    @Test
    fun testSetActivePetStoresPetAndId() {
        val manager = ActivePetManager()
        val pet = Pet(
            id = "pet-123",
            ownerId = "owner-1",
            name = "Mochi",
            species = "cat"
        )
        manager.setActivePet(pet)
        assertEquals("pet-123", manager.activePet.value?.id)
        assertEquals("Mochi", manager.activePet.value?.name)
        assertEquals("pet-123", manager.lastActivePetId)
        assertEquals("pet-123", manager.restoreLastActivePetId())
    }

    @Test
    fun testSetActivePetIdAndRestore() {
        val manager = ActivePetManager()
        manager.setActivePetId("pet-456")
        assertEquals("pet-456", manager.lastActivePetId)
        assertEquals("pet-456", manager.restoreLastActivePetId())
        assertEquals("pet-456", manager.lastActivePetIdFlow.value)
    }

    @Test
    fun testSetLastActivePetIdProperty() {
        val manager = ActivePetManager()
        manager.lastActivePetId = "pet-789"
        assertEquals("pet-789", manager.lastActivePetId)
        assertEquals("pet-789", manager.restoreLastActivePetId())
    }
}
