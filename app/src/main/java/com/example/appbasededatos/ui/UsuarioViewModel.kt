package com.example.appbasededatos.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.appbasededatos.data.local.AppDatabase
import com.example.appbasededatos.data.local.Usuario
import com.example.appbasededatos.data.repository.UsuarioRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class UsuarioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: UsuarioRepository
    val usuarios: Flow<List<Usuario>>
    
    private val _sqlResultMessage = MutableStateFlow<String?>(null)
    val sqlResultMessage: StateFlow<String?> = _sqlResultMessage

    private val _queryResultHeaders = MutableStateFlow<List<String>>(emptyList())
    val queryResultHeaders: StateFlow<List<String>> = _queryResultHeaders

    private val _queryResultRows = MutableStateFlow<List<List<String>>>(emptyList())
    val queryResultRows: StateFlow<List<List<String>>> = _queryResultRows

    private val _lastQueriedTable = MutableStateFlow<String>("")
    val lastQueriedTable: StateFlow<String> = _lastQueriedTable

    init {
        val dao = AppDatabase.getDatabase(application).usuarioDao()
        repository = UsuarioRepository(dao)
        usuarios = repository.todosLosUsuarios
    }

    /**
     * Guarda el usuario y dispara el proceso de backup en segundo plano.
     */
    fun guardarUsuario(nombre: String, email: String) {
        viewModelScope.launch {
            val nuevoUsuario = Usuario(nombre = nombre, email = email)
            repository.guardarLocalmente(nuevoUsuario)
            
            // Intentamos sincronizar con la nube inmediatamente después del guardado local
            repository.realizarBackup()
        }
    }

    fun eliminarUsuario(id: Int) {
        viewModelScope.launch {
            repository.eliminarUsuario(id)
            // En un caso real, aquí también deberías enviar una petición DELETE a Supabase/Backend
        }
    }

    fun actualizarUsuario(usuario: Usuario) {
        viewModelScope.launch {
            repository.actualizarUsuario(usuario.copy(sincronizado = false))
            repository.realizarBackup()
        }
    }

    /**
     * Permite forzar una sincronización en cualquier momento (ej: al abrir la app).
     */
    fun sincronizarPendientes() {
        viewModelScope.launch {
            repository.realizarBackup()
        }
    }

    fun ejecutarSQL(query: String) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val db = AppDatabase.getDatabase(getApplication()).openHelper.writableDatabase
                    
                    if (query == "CLEAR") {
                        _queryResultHeaders.value = emptyList()
                        _queryResultRows.value = emptyList()
                        _sqlResultMessage.value = null
                        return@withContext
                    }
                    
                    // Dividimos por punto y coma para ejecutar múltiples sentencias,
                    // pero ignoramos líneas vacías o comentarios
                    val statements = query.split(";")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() && !it.startsWith("--") }
                    
                    if (statements.isEmpty()) {
                        _sqlResultMessage.value = "No se detectaron comandos válidos."
                        return@withContext
                    }

                    var lastMessage = ""
                    
                    statements.forEach { stmt ->
                        val upperStmt = stmt.uppercase()
                        
                        // Intentamos extraer el nombre de la tabla de la consulta para el editor visual
                        if (upperStmt.startsWith("SELECT")) {
                            val parts = upperStmt.split("FROM")
                            if (parts.size > 1) {
                                val tableName = parts[1].trim().split(" ", "\n", ";")[0]
                                _lastQueriedTable.value = tableName.lowercase()
                            }
                        }

                        if (upperStmt.startsWith("SELECT") || upperStmt.startsWith("WITH") || upperStmt.startsWith("PRAGMA")) {
                            val cursor = db.query(stmt, emptyArray<String>())
                            
                            val columnNames = cursor.columnNames.toList()
                            _queryResultHeaders.value = columnNames
                            
                            val rows = mutableListOf<List<String>>()
                            if (cursor.moveToFirst()) {
                                do {
                                    val row = mutableListOf<String>()
                                    for (i in 0 until cursor.columnCount) {
                                        row.add(cursor.getString(i) ?: "null")
                                    }
                                    rows.add(row)
                                } while (cursor.moveToNext())
                            }
                            _queryResultRows.value = rows
                            cursor.close()
                            lastMessage = "Consulta realizada. Filas: ${rows.size}"
                        } else {
                            db.execSQL(stmt)
                            lastMessage = "Comandos ejecutados con éxito"
                            // Si se ejecutó un DDL exitoso, limpiamos resultados para evitar inconsistencias
                            _queryResultHeaders.value = emptyList()
                            _queryResultRows.value = emptyList()
                        }
                    }
                    _sqlResultMessage.value = lastMessage
                }
            } catch (e: Exception) {
                _queryResultHeaders.value = emptyList()
                _queryResultRows.value = emptyList()
                val errorMsg = "Error SQL: ${e.message}"
                _sqlResultMessage.value = errorMsg
            }
        }
    }

    fun verVersionSQLite() {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val db = AppDatabase.getDatabase(getApplication()).openHelper.writableDatabase
                    val cursor = db.query("SELECT sqlite_version()", emptyArray<String>())
                    if (cursor.moveToFirst()) {
                        val version = cursor.getString(0)
                        _sqlResultMessage.value = "Versión SQLite: $version"
                    }
                    cursor.close()
                }
            } catch (e: Exception) {
                _sqlResultMessage.value = "Error: ${e.message}"
            }
        }
    }

    fun listarTablas() {
        ejecutarSQL("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'android_%' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'room_%'")
    }

    fun verEsquema(tabla: String) {
        ejecutarSQL("PRAGMA table_info($tabla)")
    }

    fun clearSqlMessage() {
        _sqlResultMessage.value = null
    }
}
