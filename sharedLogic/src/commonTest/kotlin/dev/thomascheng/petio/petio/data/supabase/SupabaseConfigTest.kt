package dev.thomascheng.petio.petio.data.supabase

import kotlin.test.Test
import kotlin.test.assertTrue

class SupabaseConfigTest {

    @Test
    fun testSupabaseConfigReadsCredentialsFromLocalProperties() {
        val url = SupabaseConfig.URL
        val key = SupabaseConfig.KEY
        assertTrue(url.isNotEmpty(), "Supabase URL should not be empty")
        assertTrue(url.startsWith("https://"), "Supabase URL should start with https://")
        assertTrue(key.isNotEmpty(), "Supabase Key should not be empty")
    }
}
