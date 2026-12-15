/**
 * ARCHIVO: BillingCalculator.kt (Capa: domain/)
 *
 * ¿Para qué sirve?
 * Contiene la lógica pura de negocio para repartir el recibo de luz entre los departamentos
 * de forma proporcional a su consumo en kWh. Lo que sobra (tanto en kWh como en céntimos de
 * redondeo) lo absorbe automáticamente la "casa de adelante".
 *
 * ¿Por qué vive en domain/ y no en un ViewModel?
 * - Es Kotlin puro: no importa nada de Android ni de Room.
 * - Se puede probar en milisegundos con tests unitarios (JUnit) sin abrir un emulador.
 * - En la Fase 2 se podrá copiar casi tal cual al backend en Ktor.
 *
 * Equivalencia en Flutter:
 * Un archivo puro de Dart en `lib/domain/` con clases inmutables (como `freezed`) y funciones
 * puras que no importan `package:flutter/...`.
 */
package com.kev.sealdepas.domain

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

/** Nivel de confianza con el que Gemini leyó la foto del medidor (usado en Fase 4). */
enum class ReadingConfidence {
    HIGH,
    MEDIUM,
    LOW,
}

/** Gravedad de una alerta generada durante el cálculo. */
enum class AlertSeverity {
    ERROR,
    WARNING,
    INFO,
}

/** Tipo específico de alerta para que la UI pueda mostrar íconos o acciones distintas. */
enum class AlertType {
    READING_LOWER_THAN_PREVIOUS,
    TOTAL_USAGE_EXCEEDS_BILL,
    READING_DATE_FAR_FROM_BILL,
    ABNORMAL_USAGE,
    SERIAL_MISMATCH,
    LOW_OR_MEDIUM_CONFIDENCE,
}

/**
 * Alerta detectada al calcular un periodo.
 * En Kotlin, `data class` genera automáticamente equals, hashCode, toString y copy()
 * (como `freezed` en Flutter, pero nativo del lenguaje).
 */
data class BillingAlert(
    val type: AlertType,
    val severity: AlertSeverity,
    val message: String,
    val apartmentId: Int? = null,
)

/** Datos de entrada de un departamento para calcular su consumo y monto a pagar. */
data class ApartmentReadingInput(
    val apartmentId: Int,
    val name: String,
    val previousReading: BigDecimal,
    val currentReading: BigDecimal,
    val threeMonthAverageUsage: BigDecimal? = null,
    val daysFromBillDate: Int? = null,
    val expectedSerial: String? = null,
    val scannedSerial: String? = null,
    val confidence: ReadingConfidence? = null,
)

/** Resultado calculado para un departamento individual. */
data class ApartmentBillResult(
    val apartmentId: Int,
    val name: String,
    val usageKwh: BigDecimal,
    val percentage: BigDecimal,
    val amountDue: BigDecimal,
)

/** Resultado completo del cálculo mensual: detalle por depa, casa de adelante y alertas. */
data class BillingResult(
    val billKwh: BigDecimal,
    val billTotal: BigDecimal,
    val apartments: List<ApartmentBillResult>,
    val mainHouseUsageKwh: BigDecimal,
    val mainHousePercentage: BigDecimal,
    val mainHouseAmountDue: BigDecimal,
    val alerts: List<BillingAlert>,
) {
    /** Propiedad calculada (como un getter `bool get hasErrors => ...` en Dart). */
    val hasErrors: Boolean
        get() = alerts.any { it.severity == AlertSeverity.ERROR }
}

private const val MAX_DAYS_FROM_BILL_DATE = 3
private val ABNORMAL_USAGE_MULTIPLIER = BigDecimal("2")

/**
 * Calcula el reparto proporcional del recibo usando siempre [BigDecimal] para no perder céntimos.
 *
 * Reglas clave:
 * - Cada departamento paga `billTotal * usageKwh / billKwh` redondeado a 2 decimales (HALF_UP).
 * - La casa de adelante paga `billTotal - sumaPagosDepas`, absorbiendo cualquier céntimo sobrante.
 */
fun calculateBill(
    billKwh: BigDecimal,
    billTotal: BigDecimal,
    readings: List<ApartmentReadingInput>,
): BillingResult {
    // `require` valida precondiciones y lanza IllegalArgumentException si fallan (incluso en release).
    require(billKwh > BigDecimal.ZERO) { "Los kWh del recibo deben ser mayores a 0" }
    require(billTotal >= BigDecimal.ZERO) { "El total del recibo no puede ser negativo" }

    val normalizedTotal = billTotal.setScale(2, RoundingMode.HALF_UP)
    val alerts = mutableListOf<BillingAlert>()

    val apartmentResults = readings.map { reading ->
        val usageKwh = reading.currentReading - reading.previousReading

        if (usageKwh < BigDecimal.ZERO) {
            alerts += BillingAlert(
                type = AlertType.READING_LOWER_THAN_PREVIOUS,
                severity = AlertSeverity.ERROR,
                message = "${reading.name}: lectura actual (${formatKwh(reading.currentReading)}) menor a la anterior (${formatKwh(reading.previousReading)}). Revisa si hubo cambio de medidor.",
                apartmentId = reading.apartmentId,
            )
        }

        if (reading.daysFromBillDate != null && abs(reading.daysFromBillDate) > MAX_DAYS_FROM_BILL_DATE) {
            alerts += BillingAlert(
                type = AlertType.READING_DATE_FAR_FROM_BILL,
                severity = AlertSeverity.INFO,
                message = "${reading.name}: lectura tomada a ${abs(reading.daysFromBillDate)} días de la fecha del recibo.",
                apartmentId = reading.apartmentId,
            )
        }

        if (
            reading.threeMonthAverageUsage != null &&
            reading.threeMonthAverageUsage > BigDecimal.ZERO &&
            usageKwh > reading.threeMonthAverageUsage * ABNORMAL_USAGE_MULTIPLIER
        ) {
            alerts += BillingAlert(
                type = AlertType.ABNORMAL_USAGE,
                severity = AlertSeverity.INFO,
                message = "${reading.name}: consumo (${formatKwh(usageKwh)} kWh) supera el doble del promedio (${formatKwh(reading.threeMonthAverageUsage)} kWh).",
                apartmentId = reading.apartmentId,
            )
        }

        val expectedSerial = reading.expectedSerial?.trim().orEmpty()
        val scannedSerial = reading.scannedSerial?.trim().orEmpty()
        if (
            expectedSerial.isNotEmpty() &&
            scannedSerial.isNotEmpty() &&
            !expectedSerial.equals(scannedSerial, ignoreCase = true)
        ) {
            alerts += BillingAlert(
                type = AlertType.SERIAL_MISMATCH,
                severity = AlertSeverity.WARNING,
                message = "${reading.name}: la serie leída ($scannedSerial) no coincide con el medidor registrado ($expectedSerial).",
                apartmentId = reading.apartmentId,
            )
        }

        if (reading.confidence == ReadingConfidence.MEDIUM || reading.confidence == ReadingConfidence.LOW) {
            val confidenceLabel = if (reading.confidence == ReadingConfidence.MEDIUM) "media" else "baja"
            alerts += BillingAlert(
                type = AlertType.LOW_OR_MEDIUM_CONFIDENCE,
                severity = AlertSeverity.INFO,
                message = "${reading.name}: confianza $confidenceLabel al leer la foto; confirma mirando el medidor.",
                apartmentId = reading.apartmentId,
            )
        }

        val percentage = usageKwh.divide(billKwh, 6, RoundingMode.HALF_UP)
        val amountDue = (normalizedTotal * usageKwh).divide(billKwh, 2, RoundingMode.HALF_UP)

        ApartmentBillResult(
            apartmentId = reading.apartmentId,
            name = reading.name,
            usageKwh = usageKwh,
            percentage = percentage,
            amountDue = amountDue,
        )
    }

    // `fold` es equivalente a `.fold(initial, (acc, item) => ...)` en Dart.
    val totalApartmentsUsage = apartmentResults.fold(BigDecimal.ZERO) { acc, item -> acc + item.usageKwh }
    if (totalApartmentsUsage > billKwh) {
        alerts += BillingAlert(
            type = AlertType.TOTAL_USAGE_EXCEEDS_BILL,
            severity = AlertSeverity.WARNING,
            message = "La suma de consumos (${formatKwh(totalApartmentsUsage)} kWh) supera los kWh del recibo (${formatKwh(billKwh)} kWh).",
        )
    }

    val mainHouseUsageKwh = billKwh - totalApartmentsUsage
    val mainHousePercentage = mainHouseUsageKwh.divide(billKwh, 6, RoundingMode.HALF_UP)
    val totalApartmentsAmount = apartmentResults.fold(BigDecimal.ZERO) { acc, item -> acc + item.amountDue }
    val mainHouseAmountDue = (normalizedTotal - totalApartmentsAmount).setScale(2, RoundingMode.HALF_UP)

    return BillingResult(
        billKwh = billKwh,
        billTotal = normalizedTotal,
        apartments = apartmentResults,
        mainHouseUsageKwh = mainHouseUsageKwh,
        mainHousePercentage = mainHousePercentage,
        mainHouseAmountDue = mainHouseAmountDue,
        alerts = alerts,
    )
}

/** Construye el mensaje listo para compartir por WhatsApp en español. */
fun formatWhatsAppSummary(
    periodLabel: String,
    result: BillingResult,
): String = buildString {
    appendLine("⚡ Luz — $periodLabel")
    appendLine("Recibo: ${formatKwh(result.billKwh)} kWh · S/ ${formatCurrency(result.billTotal)}")
    appendLine()
    result.apartments.forEach { apartment ->
        appendLine("${apartment.name}: ${formatKwh(apartment.usageKwh)} kWh → S/ ${formatCurrency(apartment.amountDue)}")
    }
    append("Casa adelante: ${formatKwh(result.mainHouseUsageKwh)} kWh → S/ ${formatCurrency(result.mainHouseAmountDue)}")
}

/** Formatea kWh eliminando ceros decimales innecesarios (ej. 120.00 -> "120", 25.50 -> "25.5"). */
internal fun formatKwh(value: BigDecimal): String =
    if (value.compareTo(BigDecimal.ZERO) == 0) {
        "0"
    } else {
        value.stripTrailingZeros().toPlainString()
    }

/** Formatea montos en soles siempre con exactamente 2 decimales (ej. 96 -> "96.00"). */
internal fun formatCurrency(value: BigDecimal): String =
    value.setScale(2, RoundingMode.HALF_UP).toPlainString()
