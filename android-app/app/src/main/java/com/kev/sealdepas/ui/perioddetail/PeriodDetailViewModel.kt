/**
 * ARCHIVO: PeriodDetailViewModel.kt (Capa: ui/perioddetail/)
 *
 * ¿Para qué sirve?
 * Orquesta toda la pantalla de Detalle del Periodo:
 * - Lee `periodId` desde `SavedStateHandle.toRoute<PeriodDetailRoute>()` (navegación tipada).
 * - Observa reactivamente el periodo, sus lecturas y los departamentos desde Room.
 * - Busca la lectura anterior de cada depa (del último periodo cerrado o su lectura inicial).
 * - Recalcula en vivo con [calculateBill] de `domain/` usando `BigDecimal` (sin disparar la
 *   alerta de ±3 días, ya que el cobro se hace siempre a fin de mes).
 * - Guarda lecturas manuales y permite cerrar el periodo para congelarlo en el historial.
 *
 * Equivalencia en Flutter:
 * Un `FamilyAsyncNotifier(periodId)` de Riverpod o un `Bloc` con parámetro `periodId`.
 */
package com.kev.sealdepas.ui.perioddetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kev.sealdepas.domain.ApartmentReadingInput
import com.kev.sealdepas.domain.MeterReading
import com.kev.sealdepas.domain.PeriodStatus
import com.kev.sealdepas.domain.ReadingSource
import com.kev.sealdepas.domain.calculateBill
import com.kev.sealdepas.domain.repository.ApartmentRepository
import com.kev.sealdepas.domain.repository.BillingPeriodRepository
import com.kev.sealdepas.ui.common.formatKwhDisplay
import com.kev.sealdepas.ui.navigation.PeriodDetailRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import javax.inject.Inject

private data class PeriodDetailLocalControls(
    val selectedTab: PeriodDetailTab = PeriodDetailTab.READINGS,
    val readingSheet: ReadingFormState? = null,
    val showCloseConfirmDialog: Boolean = false,
    val snackbarMessage: String? = null,
)

private data class PeriodRoomSnapshot(
    val period: com.kev.sealdepas.domain.BillingPeriod?,
    val readingRows: List<ApartmentReadingRow>,
    val billingResult: com.kev.sealdepas.domain.BillingResult?,
)

@HiltViewModel
class PeriodDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val billingPeriodRepository: BillingPeriodRepository,
    apartmentRepository: ApartmentRepository,
) : ViewModel() {

    // Navigation Compose guarda la propiedad `periodId` de PeriodDetailRoute bajo esa misma clave.
    // Leer primero del mapa permite correr tests unitarios puros en JVM sin Robolectric.
    private val periodId: Int = savedStateHandle.get<Int>("periodId")
        ?: savedStateHandle.toRoute<PeriodDetailRoute>().periodId
    private val localControls = MutableStateFlow(PeriodDetailLocalControls())

    // Flujo separado para consultas a Room: solo se recalcula cuando cambian los datos en BD,
    // nunca cuando el usuario escribe en un TextField o cambia de pestaña.
    private val roomSnapshotFlow = combine(
        billingPeriodRepository.observeById(periodId),
        billingPeriodRepository.observeReadings(periodId),
        apartmentRepository.observeAll(),
    ) { period, readings, allApartments ->
        if (period == null) {
            return@combine PeriodRoomSnapshot(
                period = null,
                readingRows = emptyList(),
                billingResult = null,
            )
        }

        val readingsByApartmentId = readings.associateBy { it.apartmentId }

        // En borrador mostramos todos los depas activos (y cualquiera que ya tenga lectura aquí).
        // En cerrado mostramos solo los depas que participaron en ese periodo.
        val visibleApartments = if (period.status == PeriodStatus.CLOSED) {
            allApartments.filter { it.id in readingsByApartmentId }
        } else {
            allApartments.filter { it.isActive || it.id in readingsByApartmentId }
        }

        val readingRows = visibleApartments.map { apartment ->
            val previousReading = billingPeriodRepository.getPreviousReading(
                apartment = apartment,
                year = period.year,
                month = period.month,
            )
            ApartmentReadingRow(
                apartment = apartment,
                previousReading = previousReading,
                currentReading = readingsByApartmentId[apartment.id],
            )
        }

        // Calculamos el reparto con las lecturas ya ingresadas (sin alerta de desfase de días).
        val calculationInputs = readingRows.mapNotNull { row ->
            val reading = row.currentReading ?: return@mapNotNull null
            ApartmentReadingInput(
                apartmentId = row.apartment.id,
                name = row.apartment.name,
                previousReading = row.previousReading,
                currentReading = reading.value,
                expectedSerial = row.apartment.meterSerial,
                scannedSerial = reading.scannedSerial,
                confidence = reading.confidence,
            )
        }

        val billingResult = calculateBill(
            billKwh = period.billKwh,
            billTotal = period.billTotal,
            readings = calculationInputs,
        )

        PeriodRoomSnapshot(
            period = period,
            readingRows = readingRows,
            billingResult = billingResult,
        )
    }

    val uiState: StateFlow<PeriodDetailUiState> = combine(
        roomSnapshotFlow,
        localControls,
    ) { snapshot, controls ->
        PeriodDetailUiState(
            period = snapshot.period,
            isLoading = false,
            selectedTab = controls.selectedTab,
            readingRows = snapshot.readingRows,
            billingResult = snapshot.billingResult,
            readingSheet = controls.readingSheet,
            showCloseConfirmDialog = controls.showCloseConfirmDialog,
            snackbarMessage = controls.snackbarMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PeriodDetailUiState(),
    )

    fun onSelectTab(tab: PeriodDetailTab) {
        localControls.update { it.copy(selectedTab = tab) }
    }

    fun onOpenReadingSheet(row: ApartmentReadingRow) {
        if (uiState.value.isClosed) return
        localControls.update {
            it.copy(
                readingSheet = ReadingFormState(
                    apartmentId = row.apartment.id,
                    apartmentName = row.apartment.name,
                    meterSerial = row.apartment.meterSerial,
                    previousReading = row.previousReading,
                    currentReadingInput = row.currentReading?.let { reading ->
                        formatKwhDisplay(reading.value)
                    }.orEmpty(),
                ),
            )
        }
    }

    fun onDismissReadingSheet() {
        localControls.update { it.copy(readingSheet = null) }
    }

    fun onReadingInputChanged(value: String) {
        val normalized = value.replace(',', '.')
        if (normalized.count { it == '.' } <= 1 && normalized.all { it.isDigit() || it == '.' }) {
            localControls.update { controls ->
                controls.copy(
                    readingSheet = controls.readingSheet?.copy(
                        currentReadingInput = normalized,
                        readingError = null,
                    ),
                )
            }
        }
    }

    /**
     * Valida la lectura ingresada con `BigDecimal` y la guarda en Room como lectura manual.
     * Permite guardar incluso si es menor a la anterior para que el usuario vea la alerta en Resumen.
     */
    fun onSaveReading() {
        val form = localControls.value.readingSheet ?: return
        if (uiState.value.isClosed) return

        val parsedValue = form.currentReadingInput.trim().toBigDecimalOrNull()
        val error = when {
            parsedValue == null -> "Ingresa un número válido de lectura"
            parsedValue < BigDecimal.ZERO -> "La lectura no puede ser negativa"
            else -> null
        }

        if (error != null) {
            localControls.update { controls ->
                controls.copy(readingSheet = controls.readingSheet?.copy(readingError = error))
            }
            return
        }

        localControls.update { controls ->
            controls.copy(readingSheet = controls.readingSheet?.copy(isSaving = true))
        }

        viewModelScope.launch {
            billingPeriodRepository.saveReading(
                MeterReading(
                    periodId = periodId,
                    apartmentId = form.apartmentId,
                    value = parsedValue!!,
                    readingDate = LocalDate.now(),
                    source = ReadingSource.MANUAL,
                ),
            )
            localControls.update { controls ->
                controls.copy(
                    readingSheet = null,
                    snackbarMessage = "Lectura de ${form.apartmentName} guardada",
                )
            }
        }
    }

    fun onRequestClosePeriod() {
        if (uiState.value.canClosePeriod) {
            localControls.update { it.copy(showCloseConfirmDialog = true) }
        }
    }

    fun onDismissCloseDialog() {
        localControls.update { it.copy(showCloseConfirmDialog = false) }
    }

    /**
     * Congela el periodo como CLOSED en Room y cambia a la pestaña Resumen.
     * A partir de aquí sus lecturas quedan inmutables y sirven como base para el siguiente mes.
     */
    fun onConfirmClosePeriod() {
        if (!uiState.value.canClosePeriod) return
        localControls.update { it.copy(showCloseConfirmDialog = false) }
        viewModelScope.launch {
            billingPeriodRepository.closePeriod(periodId)
            localControls.update {
                it.copy(
                    selectedTab = PeriodDetailTab.SUMMARY,
                    snackbarMessage = "Periodo cerrado y guardado en el historial",
                )
            }
        }
    }

    fun onSnackbarShown() {
        localControls.update { it.copy(snackbarMessage = null) }
    }
}
