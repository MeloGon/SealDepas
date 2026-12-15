/**
 * ARCHIVO: Models.kt (Capa: domain/)
 *
 * ¿Para qué sirve?
 * Define los modelos de negocio principales de la app: [Apartment], [BillingPeriod] y [MeterReading].
 *
 * ¿Por qué existen estos modelos además de las entidades de Room (`*Entity`)?
 * Para desacoplar la app de la base de datos:
 * - Las pantallas y ViewModels solo conocen estos modelos limpios.
 * - Si mañana agregamos el backend en Ktor (Fase 2), los DTOs de la API también se convierten
 *   a estos mismos modelos sin tocar la UI.
 *
 * Equivalencia en Flutter:
 * Tus clases de dominio puras en `lib/domain/models/`, separadas de los modelos de Drift o JSON.
 */
package com.kev.sealdepas.domain

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

/** Estado del ciclo de vida de un periodo mensual. Un periodo CLOSED ya no se puede editar. */
enum class PeriodStatus {
    DRAFT,
    CLOSED,
}

/** Indica si una lectura provino de una foto leída con Gemini o fue ingresada manualmente. */
enum class ReadingSource {
    PHOTO,
    MANUAL,
}

/** Representa un departamento con su medidor eléctrico propio. */
data class Apartment(
    val id: Int = 0,
    val name: String,
    val displayOrder: Int,
    val meterSerial: String? = null,
    val initialReading: BigDecimal,
    val initialDate: LocalDate,
    val isActive: Boolean = true,
)

/** Representa un recibo mensual de electricidad (un periodo de facturación). */
data class BillingPeriod(
    val id: Int = 0,
    val year: Int,
    val month: Int,
    val billReadingDate: LocalDate? = null,
    val billKwh: BigDecimal,
    val billTotal: BigDecimal,
    val status: PeriodStatus = PeriodStatus.DRAFT,
    val createdAt: Instant = Instant.now(),
    val closedAt: Instant? = null,
)

/** Representa la lectura tomada al medidor de un departamento dentro de un periodo. */
data class MeterReading(
    val id: Int = 0,
    val periodId: Int,
    val apartmentId: Int,
    val value: BigDecimal,
    val readingDate: LocalDate,
    val source: ReadingSource = ReadingSource.MANUAL,
    val scannedSerial: String? = null,
    val confidence: ReadingConfidence? = null,
)
