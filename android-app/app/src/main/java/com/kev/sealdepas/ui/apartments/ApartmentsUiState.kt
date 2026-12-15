/**
 * ARCHIVO: ApartmentsUiState.kt (Capa: ui/apartments/)
 *
 * ¿Para qué sirve?
 * Define el estado inmutable completo de la pantalla de Departamentos ([ApartmentsUiState])
 * y el estado del formulario para crear o editar un departamento ([ApartmentFormState]).
 *
 * Patrón UDF (Unidirectional Data Flow):
 * La pantalla solo lee este objeto inmutable; nunca modifica variables directamente.
 * Cuando algo cambia, el ViewModel crea una nueva copia con `.copy(...)` y Compose redibuja
 * únicamente los componentes afectados.
 *
 * Equivalencia en Flutter:
 * Una clase de estado hecha con `freezed` usada por un `Bloc` o `Riverpod Notifier`.
 */
package com.kev.sealdepas.ui.apartments

import com.kev.sealdepas.domain.Apartment
import java.time.LocalDate

data class ApartmentsUiState(
    val apartments: List<Apartment> = emptyList(),
    val isLoading: Boolean = true,
    val formSheet: ApartmentFormState? = null,
    val snackbarMessage: String? = null,
) {
    val activeCount: Int
        get() = apartments.count { it.isActive }
}

data class ApartmentFormState(
    val editingId: Int? = null,
    val name: String = "",
    val displayOrderInput: String = "",
    val meterSerial: String = "",
    val initialReadingInput: String = "",
    val initialDate: LocalDate = LocalDate.now(),
    val isActive: Boolean = true,
    val nameError: String? = null,
    val orderError: String? = null,
    val readingError: String? = null,
    val isSaving: Boolean = false,
) {
    val isEditing: Boolean
        get() = editingId != null
}
