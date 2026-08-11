package com.example.appbasededatos.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitInstance {
    // URL de ejemplo (deberás reemplazarla con tu URL de Render)
    private const val BASE_URL = "https://tu-api-en-render.com/"

    val api: BackupApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BackupApi::class.java)
    }
}
