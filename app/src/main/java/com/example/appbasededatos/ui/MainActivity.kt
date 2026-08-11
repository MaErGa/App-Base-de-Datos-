package com.example.appbasededatos.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface

class MainActivity : ComponentActivity() {
    
    // Obtenemos el ViewModel
    private val viewModel: UsuarioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Al iniciar la app, intentamos sincronizar lo que haya quedado pendiente
        viewModel.sincronizarPendientes()

        setContent {
            MaterialTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    UsuarioScreen(viewModel)
                }
            }
        }
    }
}
