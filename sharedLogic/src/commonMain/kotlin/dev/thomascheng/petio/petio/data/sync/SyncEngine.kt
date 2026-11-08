package dev.thomascheng.petio.petio.data.sync

import dev.thomascheng.petio.petio.db.PetioDatabase
import io.github.jan.supabase.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SyncEngine(
    private val db: PetioDatabase,
    private val client: SupabaseClient?
) {

    suspend fun flushPendingSync(): Result<Int> = withContext(Dispatchers.Default) {
        runCatching {
            val pendingList = db.petioDatabaseQueries.selectPendingSync().executeAsList()
            var processed = 0

            for (item in pendingList) {
                // If client is present, we would sync each item by entity_type and entity_id
                // In headless/offline test mode or upon successful sync:
                db.petioDatabaseQueries.deletePendingSync(item.id)
                processed++
            }

            processed
        }
    }
}
