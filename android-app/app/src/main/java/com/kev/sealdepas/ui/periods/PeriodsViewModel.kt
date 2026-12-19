/**
 * ARCHIVO: PeriodsViewModel.kt (Capa: ui/periods/)
 *
 * ¿Para qué sirve?
 * Gestiona la lógica de la pantalla de Periodos / Historial:
 * - Observa la lista reactiva de periodos y la cantidad de departamentos activos desde Room.
 * - Maneja la creación y edición de periodos en borrador (validando que `billKwh > 0`,
 *   `billTotal >= 0` con `BigDecimal` y que no se repita el mismo mes y año).
 * - Maneja la confirmación y eliminación segura de borradores (nunca permite borrar cerrados).
 *
 * Equivalencia en Flutter:
 * Un `Riverpod Notifier` o `Bloc` que combina dos `Stream` de Drift y expone un estado inmutable.
 */
package com.kev.sealdepas.ui.periods

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kev.sealdepas.domain.BillingPeriod
import com.kev.sealdepas.domain.PeriodStatus
import com.kev.sealdepas.domain.repository.ApartmentRepository
import com.kev.sealdepas.domain.repository.BillingPeriodRepository
import com.kev.sealdepas.ui.common.formatKwhDisplay
import com.kev.sealdepas.ui.common.formatPeriodTitle
import com.kev.sealdepas.ui.common.formatSolesDisplay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.YearMonth
import javax.inject.Inject

@HiltViewModel
class PeriodsViewModel @Inject constructor(
    private val billingPeriodRepository: BillingPeriodRepository,
    apartmentRepository: ApartmentRepository,
) : ViewModel() {

    private val formSheetState = MutableStateFlow<PeriodFormState?>(null)
    private val pendingDeleteState = MutableStateFlow<BillingPeriod?>(null)
    private val snackbarMessageState = MutableStateFlow<String?>(null)

    /**
     * `StateFlow` derivado reactivamente: une periodos, depas activos y controles locales.
     * Equivalente a combinar dos `StreamProvider` con estado local en Riverpod.
     */
    val uiState: StateFlow<PeriodsUiState> = combine(
        billingPeriodRepository.observeAll(),
        apartmentRepository.observeActive(),
        formSheetState,
        pendingDeleteState,
        snackbarMessageState,
    ) { periods, activeApartments, formSheet, pendingDelete, snackbarMessage ->
        PeriodsUiState(
            periods = periods,
            activeApartmentsCount = activeApartments.size,
            isLoading = false,
            formSheet = formSheet,
            pendingDeletePeriod = pendingDelete,
            snackbarMessage = snackbarMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PeriodsUiState(),
    )

    /** Abre el formulario de nuevo periodo proponiendo el mes actual (o el siguiente libre). */
    fun onOpenCreateSheet() {
        val existing = uiState.value.periods.map { YearMonth.of(it.year, it.month) }.toSet()
        // Sugiere el mes actual; si ya existe, avanza al siguiente mes disponible.
        var suggested = YearMonth.now()
        while (suggested in existing) {
            suggested = suggested.plusMonths(1)
        }
        formSheetState.value = PeriodFormState(
            year = suggested.year,
            month = suggested.monthValue,
        )
    }

    fun onOpenEditSheet(period: BillingPeriod) {
        if (period.status == PeriodStatus.CLOSED) return
        formSheetState.value = PeriodFormState(
            editingId = period.id,
            year = period.year,
            month = period.month,
            billKwhInput = formatKwhDisplay(period.billKwh),
            billTotalInput = formatSolesDisplay(period.billTotal),
        )
    }

    fun onDismissSheet() {
        formSheetState.value = null
    }

    fun onPreviousMonth() {
        formSheetState.update { form ->
            form ?: return@update null
            val previous = YearMonth.of(form.year, form.month).minusMonths(1)
            form.copy(year = previous.year, month = previous.monthValue, duplicateError = null)
        }
    }

    fun onNextMonth() {
        formSheetState.update { form ->
            form ?: return@update null
            val next = YearMonth.of(form.year, form.month).plusMonths(1)
            form.copy(year = next.year, month = next.monthValue, duplicateError = null)
        }
    }

    fun onBillKwhChanged(value: String) {
        val normalized = normalizeDecimalInput(value) ?: return
        formSheetState.update { it?.copy(billKwhInput = normalized, kwhError = null) }
    }

    fun onBillTotalChanged(value: String) {
        val normalized = normalizeDecimalInput(value) ?: return
        formSheetState.update { it?.copy(billTotalInput = normalized, totalError = null) }
    }

    /**
     * Valida que `billKwh > 0`, `billTotal >= 0` y que no exista otro periodo con el mismo
     * `(year, month)` antes de guardar en Room (evitando errores de índice único en SQLite).
     */
    fun onSavePeriod() {
        val form = formSheetState.value ?: return

        val parsedKwh = form.billKwhInput.trim().toBigDecimalOrNull()
        val parsedTotal = form.billTotalInput.trim().toBigDecimalOrNull()

        val duplicateExists = uiState.value.periods.any { period ->
            period.year == form.year && period.month == form.month && period.id != form.editingId
        }
        val duplicateError = if (duplicateExists) {
            "Ya existe un periodo para ${formatPeriodTitle(form.year, form.month)}"
        } else {
            null
        }
        val kwhError = when {
            parsedKwh == null -> "Ingresa los kWh del recibo"
            parsedKwh <= BigDecimal.ZERO -> "Los kWh deben ser mayores a 0"
            else -> null
        }
        val totalError = when {
            parsedTotal == null -> "Ingresa el monto total en soles"
            parsedTotal < BigDecimal.ZERO -> "El total no puede ser negativo"
            else -> null
        }

        if (duplicateError != null || kwhError != null || totalError != null) {
            formSheetState.update {
                it?.copy(
                    duplicateError = duplicateError,
                    kwhError = kwhError,
                    totalError = totalError,
                )
            }
            return
        }

        formSheetState.update { it?.copy(isSaving = true) }

        viewModelScope.launch {
            val normalizedTotal = parsedTotal!!.setScale(2, RoundingMode.HALF_UP)
            val title = formatPeriodTitle(form.year, form.month)

            if (form.isEditing) {
                val original = billingPeriodRepository.getById(form.editingId!!)
                if (original != null && original.status == PeriodStatus.DRAFT) {
                    billingPeriodRepository.updatePeriod(
                        original.copy(
                            year = form.year,
                            month = form.month,
                            billKwh = parsedKwh!!,
                            billTotal = normalizedTotal,
                        ),
                    )
                    snackbarMessageState.value = "$title actualizado"
                }
            } else {
                billingPeriodRepository.createPeriod(
                    BillingPeriod(
                        year = form.year,
                        month = form.month,
                        billReadingDate = null,
                        billKwh = parsedKwh!!,
                        billTotal = normalizedTotal,
                        status = PeriodStatus.DRAFT,
                        createdAt = Instant.now(),
                    ),
                )
                snackbarMessageState.value = "Periodo $title creado"
            }

            formSheetState.value = null
        }
    }

    fun onRequestDeleteDraft(period: BillingPeriod) {
        if (period.status == PeriodStatus.DRAFT) {
            pendingDeleteState.value = period
        }
    }

    fun onDismissDeleteDialog() {
        pendingDeleteState.value = null
    }

    fun onConfirmDeleteDraft() {
        val target = pendingDeleteState.value ?: return
        pendingDeleteState.value = null
        viewModelScope.launch {
            billingPeriodRepository.deleteDraft(target.id)
            snackbarMessageState.value = "Borrador ${formatPeriodTitle(target.year, target.month)} eliminado"
        }
    }

    fun onSnackbarShown() {
        snackbarMessageState.value = null
    }

    /** Acepta coma o punto decimal (por teclados en español) y rechaza caracteres no numéricos. */
    private fun normalizeDecimalInput(raw: String): String? {
        val normalized = raw.replace(',', '.')
        return if (normalized.count { it == '.' } <= 1 && normalized.all { it.isDigit() || it == '.' }) {
            normalized
        } else {
            null
        }
    }
}
