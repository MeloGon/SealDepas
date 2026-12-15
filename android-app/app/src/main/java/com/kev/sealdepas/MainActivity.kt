/**
 * ARCHIVO: MainActivity.kt (Capa: punto de entrada UI)
 *
 * ¿Para qué sirve?
 * Es la única Activity de la app (arquitectura Single-Activity). Aquí se aplica el tema
 * [SealDepasTheme] y se monta el grafo de navegación [SealDepasNavHost].
 *
 * Anotaciones/funciones clave:
 * - `@AndroidEntryPoint`: habilita Hilt dentro de esta Activity y sus ViewModels.
 * - `enableEdgeToEdge()`: dibuja detrás de la barra de estado y navegación del sistema.
 * - `setContent { ... }`: equivalente a `runApp(MyApp())` en Flutter.
 */
package com.kev.sealdepas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kev.sealdepas.ui.navigation.SealDepasNavHost
import com.kev.sealdepas.ui.theme.SealDepasTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SealDepasTheme {
                SealDepasNavHost()
            }
        }
    }
}
