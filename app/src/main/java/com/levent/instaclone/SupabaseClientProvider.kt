package com.levent.instaclone.supabase

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import io.ktor.client.engine.android.Android

object SupabaseClientProvider {
    private const val SUPABASE_KEY =""
        private const val SUPABASE_URL = ""
    val client: SupabaseClient = createSupabaseClient(
        supabaseUrl = SUPABASE_URL,
        supabaseKey = SUPABASE_KEY
    ) {
        httpEngine = Android.create()

        install(Auth)
        install(Postgrest)
        install(Storage)
        install(Realtime)

        // ❌ defaultSerializer ARTIK KULLANILMIYOR → SİLİYORUZ
    }
}
