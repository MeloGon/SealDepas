/**
 * ARCHIVO: AppRoutes.kt (Capa: ui/navigation/)
 *
 * ¿Para qué sirve?
 * Define todas las rutas (destinos) de navegación de la app usando objetos/clases anotados
 * con `@Serializable` de `kotlinx.serialization`.
 *
 * ¿Por qué así y no con Strings tipo `"apartments/123"`?
 * Es el estándar moderno de Navigation Compose (type-safe navigation): si te equivocas en el
 * nombre o tipo de un parámetro, falla al compilar en vez de crashear la app en ejecución.
 *
 * Equivalencia en Flutter:
 * Las rutas tipadas con `go_router_builder` (`@TypedGoRoute`).
 */
package com.kev.sealdepas.ui.navigation

import kotlinx.serialization.Serializable

/** Ruta de la pantalla principal de periodos mensuales y recibos. */
@Serializable
data object PeriodsRoute

/** Ruta de la pantalla de gestión de departamentos y medidores. */
@Serializable
data object ApartmentsRoute

/**
 * Ruta de la pantalla de detalle de un periodo (Lecturas + Resumen + WhatsApp).
 * Recibe `periodId` tipado como Int: Navigation Compose lo serializa y el ViewModel
 * lo recupera automáticamente con `savedStateHandle.toRoute<PeriodDetailRoute>()`.
 */
@Serializable
data class PeriodDetailRoute(val periodId: Int)
