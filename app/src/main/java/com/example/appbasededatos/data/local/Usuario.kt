package com.example.appbasededatos.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * La entidad Usuario representa la tabla en la base de datos local (Room).
 * El campo 'sincronizado' es clave: permite a la app saber qué datos ya están en la nube.
 */
@Entity(tableName = "usuarios")
@Serializable
data class Usuario(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nombre: String,
    val email: String,
    val sincronizado: Boolean = false // Indica si ya se respaldó en el servidor remoto
)
