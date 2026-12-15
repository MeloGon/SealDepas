/**
 * ARCHIVO: SealDepasApp.kt (Raíz del paquete)
 *
 * ¿Para qué sirve?
 * Clase `Application` personalizada de Android (registrada en `AndroidManifest.xml`).
 * Es el primer código que se ejecuta al abrir la app.
 *
 * La anotación `@HiltAndroidApp` enciende el contenedor de inyección de dependencias de Hilt
 * para toda la aplicación.
 *
 * Equivalencia en Flutter:
 * El arranque en `main()` donde llamas `configureDependencies()` antes de `runApp(...)`.
 */
package com.kev.sealdepas

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class SealDepasApp : Application()
