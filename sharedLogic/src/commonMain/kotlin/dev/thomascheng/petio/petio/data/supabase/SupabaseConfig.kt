package dev.thomascheng.petio.petio.data.supabase

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.github.jan.supabase.storage.Storage
import kotlinx.serialization.json.Json

object SupabaseConfig {
    val URL: String get() = SupabaseSecrets.URL
    val KEY: String get() = SupabaseSecrets.KEY

    val defaultJson: Json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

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
            defaultSerializer = KotlinXSerializer(defaultJson)
            install(Auth)
            install(Postgrest)
            install(Storage)
            install(Realtime)
        }
    }
}

internal fun SupabaseClient?.hasAuthenticatedSession(): Boolean {
    return runCatching { this?.auth?.currentSessionOrNull() != null }.getOrDefault(false)
}

internal fun SupabaseClient?.authenticatedUserIdOrNull(): String? {
    return runCatching { this?.auth?.currentUserOrNull()?.id }.getOrNull()
}
