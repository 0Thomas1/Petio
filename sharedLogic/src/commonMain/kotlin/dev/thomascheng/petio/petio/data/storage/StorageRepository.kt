package dev.thomascheng.petio.petio.data.storage

import dev.thomascheng.petio.petio.data.supabase.hasAuthenticatedSession
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.hours

class StorageRepository(
    private val client: SupabaseClient?
) {
    suspend fun uploadMedicalDocument(
        ownerId: String,
        petId: String,
        fileName: String,
        bytes: ByteArray
    ): Result<String> = withContext(Dispatchers.Default) {
        if (bytes.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Document bytes cannot be empty"))
        }
        val c = client
        if (c == null || !c.hasAuthenticatedSession()) {
            return@withContext Result.failure(IllegalStateException("Authenticated session required for cloud upload"))
        }
        val objectPath = buildMedicalRecordPath(ownerId, petId, fileName)
        runCatching {
            c.storage.from(MEDICAL_RECORDS_BUCKET).upload(objectPath, bytes) {
                upsert = true
            }
            objectPath
        }
    }

    suspend fun createSignedMedicalUrl(path: String): Result<String> = withContext(Dispatchers.Default) {
        val c = client
        if (c == null || !c.hasAuthenticatedSession()) {
            return@withContext Result.failure(IllegalStateException("Authenticated session required"))
        }
        runCatching {
            c.storage.from(MEDICAL_RECORDS_BUCKET).createSignedUrl(path, 1.hours)
        }
    }

    companion object {
        const val MEDICAL_RECORDS_BUCKET = "medical-records"

        fun buildMedicalRecordPath(ownerId: String, petId: String, fileName: String): String {
            val safeName = sanitizeFileName(fileName)
            return "$ownerId/$petId/$safeName"
        }

        internal fun sanitizeFileName(raw: String): String {
            val leaf = raw.substringAfterLast('/').substringAfterLast('\\').trim()
            val cleaned = leaf.replace(Regex("[^A-Za-z0-9._-]"), "_")
            return cleaned.ifEmpty { "document.bin" }
        }
    }
}
