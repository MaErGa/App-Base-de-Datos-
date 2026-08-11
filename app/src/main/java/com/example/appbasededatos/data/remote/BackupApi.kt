package com.example.appbasededatos.data.remote

import com.example.appbasededatos.data.local.Usuario
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Definición de la interfaz para Retrofit.
 * Se encarga de enviar los datos al servidor en Render/Neon.
 */
interface BackupApi {
    @POST("/backup/usuarios")
    suspend fun respaldarUsuario(@Body usuario: Usuario): Response<Unit>
}
