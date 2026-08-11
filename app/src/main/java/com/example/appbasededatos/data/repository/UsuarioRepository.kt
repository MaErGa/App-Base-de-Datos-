package com.example.appbasededatos.data.repository

import android.util.Log
import androidx.sqlite.db.SimpleSQLiteQuery
import com.example.appbasededatos.data.local.Usuario
import com.example.appbasededatos.data.local.UsuarioDao
import com.example.appbasededatos.data.remote.RetrofitInstance
import com.example.appbasededatos.data.remote.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.Flow

class UsuarioRepository(private val usuarioDao: UsuarioDao) {

    val todosLosUsuarios: Flow<List<Usuario>> = usuarioDao.obtenerTodosLosUsuarios()

    suspend fun guardarLocalmente(usuario: Usuario) {
        usuarioDao.insertarUsuario(usuario)
    }

    // Big Data: Función para insertar en la nube (PostgreSQL escalable)
    suspend fun guardarEnLaNube(usuario: Usuario) {
        try {
            SupabaseClient.client.postgrest["usuarios"].insert(usuario)
        } catch (e: Exception) {
            Log.e("Supabase", "Error al insertar en la nube: ${e.message}")
        }
    }

    suspend fun ejecutarSQL(sql: String) {
        usuarioDao.ejecutarConsultaRaw(SimpleSQLiteQuery(sql))
    }

    suspend fun eliminarUsuario(id: Int) {
        usuarioDao.eliminarUsuarioPorId(id)
    }

    suspend fun actualizarUsuario(usuario: Usuario) {
        usuarioDao.actualizarUsuario(usuario)
    }

    suspend fun realizarBackup() {
        val pendientes = usuarioDao.obtenerUsuariosPendientes()
        
        for (usuario in pendientes) {
            try {
                // Ahora usamos el cliente de Supabase para el backup (Big Data)
                SupabaseClient.client.postgrest["usuarios"].insert(usuario)
                usuarioDao.actualizarUsuario(usuario.copy(sincronizado = true))
                Log.d("Backup", "Usuario ${usuario.nombre} respaldado en Supabase")
            } catch (e: Exception) {
                Log.e("Backup", "Error en backup Supabase: ${e.message}")
            }
        }
    }
}
