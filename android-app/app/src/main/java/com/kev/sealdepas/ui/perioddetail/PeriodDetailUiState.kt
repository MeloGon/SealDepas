/**
 * ARCHIVO: PeriodDetailUiState.kt (Capa: ui/perioddetail/)
 *
 * ¿Para qué sirve?
 * Define todo el estado inmutable de la pantalla de Detalle del Periodo:
 * - La pestaña seleccionada ([PeriodDetailTab.READINGS] o [PeriodDetailTab.SUMMARY]).
 * - Cada fila de departamento con su lectura anterior, lectura actual y consumo ([ApartmentReadingRow]).
 * - El resultado del cálculo proporcional en vivo ([BillingResult]) y el texto para WhatsApp.
 * - El formulario del `ModalBottomSheet` para ingresar o corregir la lectura de un departamento.
 *
 * Equivalencia en Flutter:
 * Las clases de estado inmutable (`freezed`) que consume tu pantalla de detalle.
 */
package com.kev.sealdepas.ui.perioddetail

import com.kev.sealdepas.domain.Apartment
import com.kev.sealdepas.domain.BillingPeriod
import com.kev.sealdepas.domain.BillingResult
import com.kev.sealdepas.domain.MeterReading
import com.kev.sealdepas.domain.PeriodStatus
import com.kev.sealdepas.domain.formatWhatsAppSummary
import com.kev.sealdepas.ui.common.formatPeriodTitle
import java.math.BigDecimal

enum class PeriodDetailTab {
    READINGS,
    SUMMARY,
}

/** Combina un departamento con su lectura base anterior y la lectura registrada en este periodo. */
data class ApartmentReadingRow(
    val apartment: Apartment,
    val previousReading: BigDecimal,
    val currentReading: MeterReading?,
) {
    val usageKwh: BigDecimal?
        get() = currentReading?.let { it.value - previousReading }
}

/** Estado del formulario `ModalBottomSheet` para registrar o corregir una lectura manual. */
data class ReadingFormState(
    val apartmentId: Int,
    val apartmentName: String,
    val meterSerial: String?,
    val previousReading: BigDecimal,
    val currentReadingInput: String = "",
    val readingError: String? = null,
    val isSaving: Boolean = false,
) {
    /** Consumo estimado en tiempo real mientras el usuario escribe la lectura actual. */
    val previewUsageKwh: BigDecimal?
        get() = currentReadingInput.trim().toBigDecimalOrNull()?.let { it - previousReading }
}

data class PeriodDetailUiState(
    val period: BillingPeriod? = null,
    val isLoading: Boolean = true,
    val selectedTab: PeriodDetailTab = PeriodDetailTab.READINGS,
    val readingRows: List<ApartmentReadingRow> = emptyList(),
    val billingResult: BillingResult? = null,
    val readingSheet: ReadingFormState? = null,
    val showCloseConfirmDialog: Boolean = false,
    val snackbarMessage: String? = null,
) {
    val isClosed: Boolean
        get() = period?.status == PeriodStatus.CLOSED

    val registeredCount: Int
        get() = readingRows.count { it.currentReading != null }

    val totalCount: Int
        get() = readingRows.size

    val missingCount: Int
        get() = totalCount - registeredCount

    val canClosePeriod: Boolean
        get() = period != null &&
            !isClosed &&
            totalCount > 0 &&
            missingCount == 0 &&
            billingResult?.hasErrors == false

    val whatsAppSummary: String?
        get() {
            val currentPeriod = period ?: return null
            val currentResult = billingResult ?: return null
            return formatWhatsAppSummary(
                periodLabel = formatPeriodTitle(currentPeriod.year, currentPeriod.month),
                result = currentResult,
            )
        }
}
