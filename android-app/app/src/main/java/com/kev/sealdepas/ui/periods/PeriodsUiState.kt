/**
 * ARCHIVO: PeriodsUiState.kt (Capa: ui/periods/)
 *
 * ¿Para qué sirve?
 * Define el estado inmutable completo de la pantalla de Periodos / Historial ([PeriodsUiState])
 * y el estado del formulario para crear o editar un borrador ([PeriodFormState]).
 *
 * Equivalencia en Flutter:
 * Clases de estado inmutables hechas con `freezed` consumidas por la UI.
 */
package com.kev.sealdepas.ui.periods

import com.kev.sealdepas.domain.BillingPeriod
import com.kev.sealdepas.domain.PeriodStatus
import java.time.LocalDate

data class PeriodsUiState(
    val periods: List<BillingPeriod> = emptyList(),
    val activeApartmentsCount: Int = 0,
    val isLoading: Boolean = true,
    val formSheet: PeriodFormState? = null,
    val pendingDeletePeriod: BillingPeriod? = null,
    val snackbarMessage: String? = null,
) {
    val draftCount: Int
        get() = periods.count { it.status == PeriodStatus.DRAFT }

    val closedCount: Int
        get() = periods.count { it.status == PeriodStatus.CLOSED }
}

data class PeriodFormState(
    val editingId: Int? = null,
    val year: Int = LocalDate.now().year,
    val month: Int = LocalDate.now().monthValue,
    val billKwhInput: String = "",
    val billTotalInput: String = "",
    val billReadingDate: LocalDate = LocalDate.now(),
    val duplicateError: String? = null,
    val kwhError: String? = null,
    val totalError: String? = null,
    val isSaving: Boolean = false,
) {
    val isEditing: Boolean
        get() = editingId != null
}
