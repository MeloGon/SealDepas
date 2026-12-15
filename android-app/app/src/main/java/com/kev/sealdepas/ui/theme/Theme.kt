/**
 * ARCHIVO: Theme.kt (Capa: ui/theme/)
 *
 * ¿Para qué sirve?
 * Define [SealDepasTheme], el Composable raíz que aplica la paleta de colores y tipografía
 * de Material 3 a toda la aplicación (adaptándose automáticamente a modo claro/oscuro).
 *
 * Equivalencia en Flutter:
 * El `ThemeData` que pasas a `MaterialApp(theme: ..., darkTheme: ...)`.
 */
package com.kev.sealdepas.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = ElectricBlueDark,
    onPrimary = OnElectricBlueDark,
    primaryContainer = ElectricBlueContainerDark,
    onPrimaryContainer = OnElectricBlueContainerDark,
    secondary = EnergyAmberDark,
    onSecondary = OnEnergyAmberDark,
    secondaryContainer = EnergyAmberContainerDark,
    onSecondaryContainer = OnEnergyAmberContainerDark,
    tertiary = HealthyTealDark,
    onTertiary = OnHealthyTealDark,
    tertiaryContainer = HealthyTealContainerDark,
    onTertiaryContainer = OnHealthyTealContainerDark,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceCard,
    surfaceContainerLow = DarkSurfaceCard,
    surfaceContainer = DarkSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
)

private val LightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = OnElectricBlue,
    primaryContainer = ElectricBlueContainer,
    onPrimaryContainer = OnElectricBlueContainer,
    secondary = EnergyAmber,
    onSecondary = OnEnergyAmber,
    secondaryContainer = EnergyAmberContainer,
    onSecondaryContainer = OnEnergyAmberContainer,
    tertiary = HealthyTeal,
    onTertiary = OnHealthyTeal,
    tertiaryContainer = HealthyTealContainer,
    onTertiaryContainer = OnHealthyTealContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurfaceCard,
    surfaceContainerLow = LightSurfaceCard,
    surfaceContainer = LightSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
)

@Composable
fun SealDepasTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Mantenemos dynamicColor en false por defecto para conservar la identidad visual de SealDepas.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
