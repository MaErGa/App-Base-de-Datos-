package com.example.appbasededatos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow

@Dao
interface UsuarioDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarUsuario(usuario: Usuario)

    @Query("SELECT * FROM usuarios ORDER BY id DESC")
    fun obtenerTodosLosUsuarios(): Flow<List<Usuario>>

    // Obtiene solo los usuarios que no han sido sincronizados con la nube
    @Query("SELECT * FROM usuarios WHERE sincronizado = 0")
    suspend fun obtenerUsuariosPendientes(): List<Usuario>

    @Update
    suspend fun actualizarUsuario(usuario: Usuario)

    @Query("DELETE FROM usuarios WHERE id = :id")
    suspend fun eliminarUsuarioPorId(id: Int)

    @androidx.room.RawQuery
    suspend fun ejecutarConsultaRaw(query: SupportSQLiteQuery): Int

    @androidx.room.RawQuery(observedEntities = [Usuario::class])
    fun ejecutarConsultaSelectRaw(query: SupportSQLiteQuery): Flow<List<Usuario>>
}
