/**
 * ARCHIVO: Color.kt (Capa: ui/theme/)
 *
 * ¿Para qué sirve?
 * Define la paleta de colores propia de SealDepas inspirada en hogar y energía:
 * azul petróleo profundo como color principal, ámbar eléctrico como acento energético
 * y verde esmeralda para estados confirmados/saludables, con versiones para modo claro y oscuro.
 *
 * Equivalencia en Flutter:
 * Tu archivo `lib/theme/app_colors.dart` con constantes `Color(0xFF...)`.
 */
package com.kev.sealdepas.ui.theme

import androidx.compose.ui.graphics.Color

// --- Modo claro ---
val ElectricBlue = Color(0xFF124E78)
val OnElectricBlue = Color(0xFFFFFFFF)
val ElectricBlueContainer = Color(0xFFD6E9FB)
val OnElectricBlueContainer = Color(0xFF072740)

val EnergyAmber = Color(0xFFD97706)
val OnEnergyAmber = Color(0xFFFFFFFF)
val EnergyAmberContainer = Color(0xFFFEF0C7)
val OnEnergyAmberContainer = Color(0xFF451A03)

val HealthyTeal = Color(0xFF0F766E)
val OnHealthyTeal = Color(0xFFFFFFFF)
val HealthyTealContainer = Color(0xFFCCFBF1)
val OnHealthyTealContainer = Color(0xFF042F2E)

val LightBackground = Color(0xFFF4F7FB)
val LightSurface = Color(0xFFF4F7FB)
val LightSurfaceCard = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE7EEF6)
val LightOnSurface = Color(0xFF111827)
val LightOnSurfaceVariant = Color(0xFF4B5563)
val LightOutline = Color(0xFF94A3B8)
val LightOutlineVariant = Color(0xFFDCE4EE)

// --- Modo oscuro ---
val ElectricBlueDark = Color(0xFF8ECAFF)
val OnElectricBlueDark = Color(0xFF003254)
val ElectricBlueContainerDark = Color(0xFF0B3A5C)
val OnElectricBlueContainerDark = Color(0xFFD6E9FB)

val EnergyAmberDark = Color(0xFFFBBF24)
val OnEnergyAmberDark = Color(0xFF3B2300)
val EnergyAmberContainerDark = Color(0xFF5A3700)
val OnEnergyAmberContainerDark = Color(0xFFFEF0C7)

val HealthyTealDark = Color(0xFF5EEAD4)
val OnHealthyTealDark = Color(0xFF003731)
val HealthyTealContainerDark = Color(0xFF115E59)
val OnHealthyTealContainerDark = Color(0xFFCCFBF1)

val DarkBackground = Color(0xFF0D131A)
val DarkSurface = Color(0xFF0D131A)
val DarkSurfaceCard = Color(0xFF161F2B)
val DarkSurfaceVariant = Color(0xFF1E2938)
val DarkOnSurface = Color(0xFFF1F5F9)
val DarkOnSurfaceVariant = Color(0xFF94A3B8)
val DarkOutline = Color(0xFF64748B)
val DarkOutlineVariant = Color(0xFF283546)
