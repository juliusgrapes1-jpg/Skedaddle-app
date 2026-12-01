package com.example.skedaddle

import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

object Supa {
    val client = createSupabaseClient(
        supabaseUrl = "https://ovucgvpkokcqjgjbqdvm.supabase.co",
        supabaseKey = "sb_publishable_UdTjLKLixM5OJwLmSoEFfg_NYlb5H3l"
    ) {
        install(Auth)
        install(Postgrest)
        install(Storage)
    }
}