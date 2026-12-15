/**
 * ARCHIVO: ApartmentsViewModelTest.kt (Tests unitarios de ui/apartments/)
 *
 * ¿Para qué sirve?
 * Prueba el comportamiento completo de [ApartmentsViewModel] (validaciones, creación, edición,
 * orden sugerido y activar/desactivar) sin tocar Android ni SQLite, usando un
 * `FakeApartmentRepository` en memoria y `kotlinx-coroutines-test`.
 *
 * ¿Por qué un "Fake" y no Room real aquí?
 * Porque gracias a la interfaz [ApartmentRepository] en `domain/`, podemos probar toda la lógica
 * de la pantalla en milisegundos en la JVM de tu Mac. Es el patrón estándar en equipos Android.
 *
 * Equivalencia en Flutter:
 * Un `blocTest` o test de `ProviderContainer` inyectando un `FakeApartmentRepository`.
 */
package com.kev.sealdepas.ui.apartments

import com.kev.sealdepas.domain.Apartment
import com.kev.sealdepas.domain.repository.ApartmentRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class ApartmentsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        // Reemplaza Dispatchers.Main (que no existe fuera de Android) por un dispatcher de prueba.
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `creating an apartment validates empty fields before saving`() = runTest {
        val repository = FakeApartmentRepository()
        val viewModel = ApartmentsViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }

        advanceUntilIdle()
        viewModel.onOpenCreateSheet()
        viewModel.onOrderChanged("")
        viewModel.onSaveApartment()
        advanceUntilIdle()

        val form = viewModel.uiState.value.formSheet
        assertNotNull(form)
        assertNotNull(form?.nameError)
        assertNotNull(form?.orderError)
        assertNotNull(form?.readingError)
        assertTrue(viewModel.uiState.value.apartments.isEmpty())
    }

    @Test
    fun `creating a valid apartment persists it with BigDecimal and closes sheet`() = runTest {
        val repository = FakeApartmentRepository()
        val viewModel = ApartmentsViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }

        advanceUntilIdle()
        viewModel.onOpenCreateSheet()
        advanceUntilIdle()
        assertEquals("1", viewModel.uiState.value.formSheet?.displayOrderInput)

        viewModel.onNameChanged("Depa 1")
        viewModel.onMeterSerialChanged("1707162103")
        // Probamos coma decimal para verificar la normalización a punto.
        viewModel.onInitialReadingChanged("6924,8")
        viewModel.onSaveApartment()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.formSheet)
        assertEquals(1, state.apartments.size)
        assertEquals("Depa 1", state.apartments[0].name)
        assertEquals("1707162103", state.apartments[0].meterSerial)
        assertEquals(BigDecimal("6924.8"), state.apartments[0].initialReading)
        assertEquals("Depa 1 agregado", state.snackbarMessage)
    }

    @Test
    fun `editing and toggling active status updates existing apartment`() = runTest {
        val initial = Apartment(
            id = 1,
            name = "Depa 1",
            displayOrder = 1,
            meterSerial = "ABC-1",
            initialReading = BigDecimal("1000.0"),
            initialDate = LocalDate.of(2026, 12, 1),
            isActive = true,
        )
        val repository = FakeApartmentRepository(listOf(initial))
        val viewModel = ApartmentsViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }

        advanceUntilIdle()
        viewModel.onOpenEditSheet(initial)
        viewModel.onNameChanged("Depa 1A")
        viewModel.onInitialReadingChanged("1250.5")
        viewModel.onSaveApartment()
        advanceUntilIdle()

        val updated = viewModel.uiState.value.apartments.single()
        assertEquals("Depa 1A", updated.name)
        assertEquals(BigDecimal("1250.5"), updated.initialReading)

        viewModel.onToggleActive(updated)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.apartments.single().isActive)
        assertEquals(0, viewModel.uiState.value.activeCount)
    }
}

private class FakeApartmentRepository(
    initialItems: List<Apartment> = emptyList(),
) : ApartmentRepository {

    private var nextId = (initialItems.maxOfOrNull { it.id } ?: 0) + 1
    private val items = MutableStateFlow(initialItems)

    override fun observeActive(): Flow<List<Apartment>> =
        items.map { list -> list.filter { it.isActive }.sortedBy { it.displayOrder } }

    override fun observeAll(): Flow<List<Apartment>> =
        items.map { list -> list.sortedBy { it.displayOrder } }

    override suspend fun getById(id: Int): Apartment? =
        items.value.find { it.id == id }

    override suspend fun insert(apartment: Apartment): Int {
        val assignedId = nextId++
        items.value = items.value + apartment.copy(id = assignedId)
        return assignedId
    }

    override suspend fun update(apartment: Apartment) {
        items.value = items.value.map { if (it.id == apartment.id) apartment else it }
    }
}
