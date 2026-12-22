package com.dermaiz.app.network

import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

object Supabase {
    internal const val SUPABASE_URL = "https://ldxlzcernkpptttvjnnt.supabase.co"
    internal const val SUPABASE_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImxkeGx6Y2VybmtwcHR0dHZqbm50Iiwicm9sZSI6InNlcnZpY2Vfcm9sZSIsImlhdCI6MTc5NDA1OTQyNiwiZXhwIjoyMTA5NjM1NDI2fQ.susPs9le1TZqg3RMLcq2takO2nVyK55Geu2gEJvxbRo"

    val client = createSupabaseClient(
        supabaseUrl = SUPABASE_URL,
        supabaseKey = SUPABASE_KEY
    ) {
        install(Auth) {
            scheme = "com.dermaiz.app"
            host = "login-callback"
            alwaysAutoRefresh = true
        }
        install(Postgrest)
        install(Storage)
    }
}
