package com.example.appbasededatos.data.remote

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime

object SupabaseClient {
    // Configuración para Big Data (Escalabilidad en la nube)
    private const val SUPABASE_URL = "https://tu-proyecto.supabase.co"
    private const val SUPABASE_KEY = "tu-clave-anonima"

    val client = createSupabaseClient(
        supabaseUrl = SUPABASE_URL,
        supabaseKey = SUPABASE_KEY
    ) {
        install(Postgrest)
        install(Auth)
        install(Realtime)
    }
}
