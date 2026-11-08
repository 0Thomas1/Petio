package dev.thomascheng.petio.petio.data.supabase

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage

object SupabaseConfig {
    const val DEFAULT_URL = "https://your-project-id.supabase.co"
    const val DEFAULT_KEY = "your-anon-key"

    fun createClient(
        supabaseUrl: String = DEFAULT_URL,
        supabaseKey: String = DEFAULT_KEY
    ): SupabaseClient {
        return createSupabaseClient(
            supabaseUrl = supabaseUrl,
            supabaseKey = supabaseKey
        ) {
            install(Auth)
            install(Postgrest)
            install(Storage)
            install(Realtime)
        }
    }
}
