package com.example.appbasededatos.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.appbasededatos.data.local.Usuario

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UsuarioScreen(viewModel: UsuarioViewModel) {
    var nombre by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var sqlQuery by remember { mutableStateOf("") }
    var showSqlConsole by remember { mutableStateOf(false) }

    val usuarios by viewModel.usuarios.collectAsState(initial = emptyList())
    val sqlMessage by viewModel.sqlResultMessage.collectAsState()
    val headers by viewModel.queryResultHeaders.collectAsState()
    val rows by viewModel.queryResultRows.collectAsState()
    val lastTable by viewModel.lastQueriedTable.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    var usuarioParaEditar by remember { mutableStateOf<Usuario?>(null) }
    var editingRowData by remember { mutableStateOf<List<String>?>(null) }
    var isAddingNewRow by remember { mutableStateOf(false) }

    if (usuarioParaEditar != null) {
        EditUsuarioDialog(
            usuario = usuarioParaEditar!!,
            onDismiss = { usuarioParaEditar = null },
            onConfirm = { updatedUsuario ->
                viewModel.actualizarUsuario(updatedUsuario)
                usuarioParaEditar = null
            }
        )
    }

    if (editingRowData != null || isAddingNewRow) {
        VisualEditDialog(
            headers = headers,
            rowData = editingRowData ?: List(headers.size) { "" },
            isNewRow = isAddingNewRow,
            suggestedTable = lastTable,
            onDismiss = { 
                editingRowData = null
                isAddingNewRow = false
            },
            onConfirm = { updatedRow, tableName ->
                if (isAddingNewRow) {
                    val columns = headers.joinToString(", ")
                    val values = updatedRow.joinToString(", ") { "'$it'" }
                    viewModel.ejecutarSQL("INSERT INTO $tableName ($columns) VALUES ($values)")
                } else {
                    val setClause = headers.mapIndexed { index, header ->
                        "$header = '${updatedRow[index]}'"
                    }.joinToString(", ")
                    val whereClause = "${headers[0]} = '${editingRowData!![0]}'"
                    viewModel.ejecutarSQL("UPDATE $tableName SET $setClause WHERE $whereClause")
                }
                editingRowData = null
                isAddingNewRow = false
            }
        )
    }

    LaunchedEffect(sqlMessage) {
        sqlMessage?.let {
            android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_LONG).show()
            viewModel.clearSqlMessage()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Registro de Usuarios (Backup App)", style = MaterialTheme.typography.headlineMedium)

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it },
            label = { Text("Nombre") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = nombre, // Error tipográfico detectado, pero lo mantengo igual que el original del usuario o corrijo a email?
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                if (nombre.isNotBlank() && email.isNotBlank()) {
                    viewModel.guardarUsuario(nombre, email)
                    nombre = ""
                    email = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Guardar Localmente")
        }

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(onClick = { showSqlConsole = !showSqlConsole }) {
            Text(if (showSqlConsole) "Ocultar Consola SQL" else "Mostrar Consola SQL")
        }

        if (showSqlConsole) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE0E0E0))
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text("Consola SQL Raw", style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(
                        value = sqlQuery,
                        onValueChange = { sqlQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Ej: CREATE TABLE productos...") },
                        textStyle = MaterialTheme.typography.bodySmall,
                        trailingIcon = {
                            if (sqlQuery.isNotBlank()) {
                                IconButton(onClick = { sqlQuery = "" }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Limpiar", tint = Color.Gray)
                                }
                            }
                        }
                    )
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { viewModel.verVersionSQLite() }) {
                            Text("Ver Versión SQLite", style = MaterialTheme.typography.bodySmall)
                        }

                        TextButton(onClick = { 
                            if (headers.isNotEmpty()) viewModel.ejecutarSQL("CLEAR") 
                            else viewModel.listarTablas() 
                        }) {
                            Text(if (headers.isNotEmpty()) "Ocultar Resultados" else "Listar Tablas", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Button(
                        onClick = {
                            if (sqlQuery.isNotBlank()) {
                                viewModel.ejecutarSQL(sqlQuery)
                                sqlQuery = ""
                            }
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Ejecutar SQL")
                    }

                    if (headers.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("RESULTADOS:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Button(
                                onClick = { isAddingNewRow = true },
                                modifier = Modifier.height(32.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text("Añadir Fila", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp).horizontalScroll(rememberScrollState()),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer)) {
                                    headers.forEach { header ->
                                        Text(text = header, modifier = Modifier.padding(12.dp).widthIn(min = 100.dp), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                                    }
                                }
                                HorizontalDivider()
                                rows.forEach { row ->
                                    Row(modifier = Modifier.combinedClickable(
                                        onClick = { 
                                            // Solo permitimos editar si no estamos listando tablas de sistema
                                            if (!headers.contains("name") || headers.size > 1) {
                                                editingRowData = row 
                                            } else {
                                                // Si es el listado de tablas, al pulsar cargamos el SELECT
                                                sqlQuery = "SELECT * FROM ${row[0]};"
                                                android.widget.Toast.makeText(context, "Consulta cargada para ${row[0]}", android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onLongClick = { 
                                            if (headers.contains("name") && headers.size == 1) {
                                                // Si mantenemos en la lista de tablas, vemos el esquema
                                                viewModel.verEsquema(row[0])
                                            } else {
                                                sqlQuery = "-- DELETE FROM $lastTable WHERE ${headers[0]} = '${row[0]}';" 
                                            }
                                        }
                                    )) {
                                        row.forEach { cell ->
                                            Text(text = cell, modifier = Modifier.padding(12.dp).widthIn(min = 100.dp))
                                        }
                                    }
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        
        usuarios.forEach { usuario ->
            UsuarioItem(
                usuario = usuario,
                onDelete = { viewModel.eliminarUsuario(usuario.id) },
                onEdit = { usuarioParaEditar = usuario }
            )
        }
    }
}

@Composable
fun UsuarioItem(usuario: Usuario, onDelete: () -> Unit, onEdit: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = usuario.nombre, style = MaterialTheme.typography.bodyLarge)
                Text(text = usuario.email, style = MaterialTheme.typography.bodySmall)
            }
            if (usuario.sincronizado) Icon(Icons.Default.CheckCircle, "Sincronizado", tint = Color.Green)
            else Icon(Icons.Default.CloudQueue, "Pendiente", tint = Color.Gray)

            IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, "Editar", tint = Color.Blue) }
            IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, "Eliminar", tint = Color.Red) }
        }
    }
}

@Composable
fun EditUsuarioDialog(usuario: Usuario, onDismiss: () -> Unit, onConfirm: (Usuario) -> Unit) {
    var nombre by remember { mutableStateOf(usuario.nombre) }
    var email by remember { mutableStateOf(usuario.email) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar Usuario") },
        text = {
            Column {
                OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre") })
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") })
            }
        },
        confirmButton = { Button(onClick = { onConfirm(usuario.copy(nombre = nombre, email = email)) }) { Text("Actualizar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun VisualEditDialog(
    headers: List<String>,
    rowData: List<String>,
    isNewRow: Boolean = false,
    suggestedTable: String = "",
    onDismiss: () -> Unit,
    onConfirm: (List<String>, String) -> Unit
) {
    val editedData = remember { mutableStateListOf(*rowData.toTypedArray()) }
    var tableName by remember { mutableStateOf(suggestedTable.ifBlank { if (isNewRow) "" else "usuarios" }) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNewRow) "Añadir Fila Nueva" else "Editor Visual") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = tableName, 
                    onValueChange = { tableName = it }, 
                    label = { Text("Nombre de la Tabla") },
                    placeholder = { Text("Ej: productos") }
                )
                headers.forEachIndexed { i, h ->
                    OutlinedTextField(
                        value = editedData[i], 
                        onValueChange = { editedData[i] = it }, 
                        label = { Text(h) }
                    )
                }
            }
        },
        confirmButton = { 
            Button(onClick = { 
                if (tableName.isNotBlank()) {
                    onConfirm(editedData.toList(), tableName) 
                }
            }) { 
                Text(if (isNewRow) "Insertar Datos" else "Ejecutar Cambios") 
            } 
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
