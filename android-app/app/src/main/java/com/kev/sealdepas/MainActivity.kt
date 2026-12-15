/**
 * ARCHIVO: MainActivity.kt (Capa: punto de entrada UI)
 *
 * ¿Para qué sirve?
 * Es la única Activity de la app (arquitectura Single-Activity). Aquí se monta todo el árbol
 * de pantallas de Jetpack Compose dentro de `setContent { ... }`.
 *
 * Anotaciones/funciones clave:
 * - `@AndroidEntryPoint`: habilita Hilt dentro de esta Activity y sus ViewModels.
 * - `enableEdgeToEdge()`: permite que el contenido dibuje detrás de las barras del sistema.
 * - `setContent { ... }`: equivalente a `runApp(MyApp())` en Flutter.
 */
package com.kev.sealdepas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kev.sealdepas.ui.theme.SealDepasTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SealDepasTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Greeting(
                        name = "Android",
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier,
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    SealDepasTheme {
        Greeting("Android")
    }
}
