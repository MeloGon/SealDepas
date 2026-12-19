/**
 * ARCHIVO: ApartmentsViewModel.kt (Capa: ui/apartments/)
 *
 * ¿Para qué sirve?
 * Es el cerebro (ViewModel) de la pantalla de Departamentos:
 * - Recibe [ApartmentRepository] inyectado por Hilt (`@HiltViewModel` + `@Inject constructor`).
 * - Combina el `Flow` reactivo de Room con el estado local del formulario usando `combine` + `stateIn`.
 * - Valida los campos del formulario (usando `BigDecimal` para la lectura inicial) y guarda en Room.
 *
 * ¿Por qué `viewModelScope`?
 * Es un alcance de coroutines atado a la vida del ViewModel: si el usuario cierra la pantalla,
 * las coroutines se cancelan automáticamente para evitar fugas de memoria.
 *
 * Equivalencia en Flutter:
 * Un `AsyncNotifier` de Riverpod o un `Cubit`/`Bloc` que escucha un `Stream` de Drift.
 */
package com.kev.sealdepas.ui.apartments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kev.sealdepas.domain.Apartment
import com.kev.sealdepas.domain.repository.ApartmentRepository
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

@HiltViewModel
class ApartmentsViewModel @Inject constructor(
    private val apartmentRepository: ApartmentRepository,
) : ViewModel() {

    private val formSheetState = MutableStateFlow<ApartmentFormState?>(null)
    private val snackbarMessageState = MutableStateFlow<String?>(null)

    /**
     * `StateFlow` público que observa la pantalla Compose con `collectAsStateWithLifecycle()`.
     * `WhileSubscribed(5_000)` detiene la suscripción si la app pasa a segundo plano por >5 s,
     * pero sobrevive a rotaciones de pantalla sin recargar la consulta.
     */
    val uiState: StateFlow<ApartmentsUiState> = combine(
        apartmentRepository.observeAll(),
        formSheetState,
        snackbarMessageState,
    ) { apartments, formSheet, snackbarMessage ->
        ApartmentsUiState(
            apartments = apartments,
            isLoading = false,
            formSheet = formSheet,
            snackbarMessage = snackbarMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ApartmentsUiState(),
    )

    /** Abre el formulario de creación sugiriendo automáticamente el siguiente número de orden libre. */
    fun onOpenCreateSheet() {
        val nextOrder = (uiState.value.apartments.maxOfOrNull { it.displayOrder } ?: 0) + 1
        formSheetState.value = ApartmentFormState(
            displayOrderInput = nextOrder.toString(),
            initialDate = LocalDate.now(),
        )
    }

    fun onOpenEditSheet(apartment: Apartment) {
        formSheetState.value = ApartmentFormState(
            editingId = apartment.id,
            name = apartment.name,
            displayOrderInput = apartment.displayOrder.toString(),
            meterSerial = apartment.meterSerial.orEmpty(),
            initialReadingInput = apartment.initialReading.stripTrailingZeros().toPlainString(),
            initialDate = apartment.initialDate,
            isActive = apartment.isActive,
        )
    }

    fun onDismissSheet() {
        formSheetState.value = null
    }

    fun onNameChanged(value: String) {
        formSheetState.update { it?.copy(name = value, nameError = null) }
    }

    fun onOrderChanged(value: String) {
        // Solo permitimos dígitos para el orden visual.
        val filtered = value.filter { it.isDigit() }
        formSheetState.update { it?.copy(displayOrderInput = filtered, orderError = null) }
    }

    fun onMeterSerialChanged(value: String) {
        formSheetState.update { it?.copy(meterSerial = value) }
    }

    fun onInitialReadingChanged(value: String) {
        // Normalizamos coma a punto para teclados regionales y permitimos dígitos + un punto decimal.
        val normalized = value.replace(',', '.')
        if (normalized.count { it == '.' } <= 1 && normalized.all { it.isDigit() || it == '.' }) {
            formSheetState.update { it?.copy(initialReadingInput = normalized, readingError = null) }
        }
    }

    /**
     * Activa o desactiva un departamento sin borrarlo de la BD, preservando su historial de lecturas.
     */
    fun onToggleActive(apartment: Apartment) {
        viewModelScope.launch {
            val updated = apartment.copy(isActive = !apartment.isActive)
            apartmentRepository.update(updated)
            snackbarMessageState.value = if (updated.isActive) {
                "${updated.name} reactivado"
            } else {
                "${updated.name} marcado como inactivo"
            }
        }
    }

    /**
     * Valida nombre, orden y lectura inicial (siempre en `BigDecimal`) y decide si crear un
     * registro nuevo o actualizar uno existente en Room.
     */
    fun onSaveApartment() {
        val form = formSheetState.value ?: return

        val trimmedName = form.name.trim()
        val parsedOrder = form.displayOrderInput.toIntOrNull()
        val parsedReading = form.initialReadingInput.trim().toBigDecimalOrNull()

        val nameError = if (trimmedName.isEmpty()) "Ingresa un nombre (ej. Depa 1)" else null
        val orderError = if (parsedOrder == null || parsedOrder <= 0) "Usa un número mayor a 0" else null
        val readingError = when {
            parsedReading == null -> "Ingresa una lectura válida"
            parsedReading < BigDecimal.ZERO -> "La lectura no puede ser negativa"
            else -> null
        }

        if (nameError != null || orderError != null || readingError != null) {
            formSheetState.update {
                it?.copy(
                    nameError = nameError,
                    orderError = orderError,
                    readingError = readingError,
                )
            }
            return
        }

        formSheetState.update { it?.copy(isSaving = true) }

        viewModelScope.launch {
            val cleanedSerial = form.meterSerial.trim().ifEmpty { null }
            val apartment = Apartment(
                id = form.editingId ?: 0,
                name = trimmedName,
                displayOrder = parsedOrder!!,
                meterSerial = cleanedSerial,
                initialReading = parsedReading!!,
                initialDate = form.initialDate,
                isActive = form.isActive,
            )

            if (form.isEditing) {
                apartmentRepository.update(apartment)
                snackbarMessageState.value = "${apartment.name} actualizado"
            } else {
                apartmentRepository.insert(apartment)
                snackbarMessageState.value = "${apartment.name} agregado"
            }
            formSheetState.value = null
        }
    }

    fun onSnackbarShown() {
        snackbarMessageState.value = null
    }
}
