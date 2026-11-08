package dev.thomascheng.petio.petio.data.supabase

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage

object SupabaseConfig {
    val URL: String get() = SupabaseSecrets.URL
    val KEY: String get() = SupabaseSecrets.KEY

    val client: SupabaseClient by lazy {
        createClient(URL, KEY)
    }

    fun createClient(
        supabaseUrl: String = URL,
        supabaseKey: String = KEY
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
