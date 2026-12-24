package dev.thomascheng.petio.petio.data.storage

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StorageRepositoryTest {

    @Test
    fun buildMedicalRecordPathEnforcesOwnerPrefixAndSanitizesTraversal() {
        val path = StorageRepository.buildMedicalRecordPath(
            ownerId = "user-123",
            petId = "pet-456",
            fileName = "../../weird file (1).pdf"
        )
        assertEquals("user-123/pet-456/weird_file__1_.pdf", path)
    }

    @Test
    fun uploadMedicalDocumentFailsClosedWithoutAuthenticatedClientOrBytes() = runTest {
        val repo = StorageRepository(client = null)

        val emptyResult = repo.uploadMedicalDocument("u1", "p1", "a.pdf", ByteArray(0))
        assertTrue(emptyResult.isFailure)

        val guestResult = repo.uploadMedicalDocument("u1", "p1", "a.pdf", byteArrayOf(1, 2, 3))
        assertTrue(guestResult.isFailure)
    }
}
