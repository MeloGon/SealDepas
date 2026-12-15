/**
 * ARCHIVO: PeriodsViewModelTest.kt (Tests unitarios de ui/periods/)
 *
 * ¿Para qué sirve?
 * Verifica toda la lógica de [PeriodsViewModel] (creación de periodos con `BigDecimal`,
 * detección de meses duplicados, cambio de mes, edición y eliminación de borradores)
 * usando repositorios fake en memoria y `kotlinx-coroutines-test`.
 */
package com.kev.sealdepas.ui.periods

import com.kev.sealdepas.domain.Apartment
import com.kev.sealdepas.domain.BillingPeriod
import com.kev.sealdepas.domain.MeterReading
import com.kev.sealdepas.domain.PeriodStatus
import com.kev.sealdepas.domain.repository.ApartmentRepository
import com.kev.sealdepas.domain.repository.BillingPeriodRepository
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class PeriodsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `saving invalid kWh and empty total sets field errors without persisting`() = runTest {
        val periodRepo = FakeBillingPeriodRepository()
        val apartmentRepo = FakeActiveApartmentRepository()
        val viewModel = PeriodsViewModel(periodRepo, apartmentRepo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }

        advanceUntilIdle()
        viewModel.onOpenCreateSheet()
        advanceUntilIdle()

        viewModel.onBillKwhChanged("0")
        viewModel.onSavePeriod()
        advanceUntilIdle()

        val form = viewModel.uiState.value.formSheet
        assertNotNull(form?.kwhError)
        assertNotNull(form?.totalError)
        assertTrue(viewModel.uiState.value.periods.isEmpty())
    }

    @Test
    fun `creating a valid period normalizes BigDecimal total and blocks duplicate year-month`() = runTest {
        val periodRepo = FakeBillingPeriodRepository()
        val apartmentRepo = FakeActiveApartmentRepository()
        val viewModel = PeriodsViewModel(periodRepo, apartmentRepo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }

        advanceUntilIdle()
        viewModel.onOpenCreateSheet()
        advanceUntilIdle()

        val createdYear = viewModel.uiState.value.formSheet!!.year
        val createdMonth = viewModel.uiState.value.formSheet!!.month

        viewModel.onBillKwhChanged("350,5")
        viewModel.onBillTotalChanged("280,4")
        viewModel.onSavePeriod()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.formSheet)
        assertEquals(1, viewModel.uiState.value.periods.size)
        val saved = viewModel.uiState.value.periods.single()
        assertEquals(BigDecimal("350.5"), saved.billKwh)
        assertEquals(BigDecimal("280.40"), saved.billTotal)
        assertEquals(PeriodStatus.DRAFT, saved.status)

        // Al volver a abrir, sugiere el siguiente mes; si retrocedemos al mismo mes, marca duplicado.
        viewModel.onOpenCreateSheet()
        advanceUntilIdle()
        viewModel.onPreviousMonth()
        advanceUntilIdle()
        assertEquals(createdYear, viewModel.uiState.value.formSheet?.year)
        assertEquals(createdMonth, viewModel.uiState.value.formSheet?.month)

        viewModel.onBillKwhChanged("300")
        viewModel.onBillTotalChanged("240")
        viewModel.onSavePeriod()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.formSheet?.duplicateError)
        assertEquals(1, viewModel.uiState.value.periods.size)
    }

    @Test
    fun `editing and deleting a draft updates repository, while closed periods cannot be deleted`() = runTest {
        val draft = BillingPeriod(
            id = 1,
            year = 2026,
            month = 12,
            billReadingDate = LocalDate.of(2026, 12, 14),
            billKwh = BigDecimal("350"),
            billTotal = BigDecimal("280.00"),
            status = PeriodStatus.DRAFT,
        )
        val closed = BillingPeriod(
            id = 2,
            year = 2026,
            month = 11,
            billReadingDate = LocalDate.of(2026, 11, 14),
            billKwh = BigDecimal("300"),
            billTotal = BigDecimal("240.00"),
            status = PeriodStatus.CLOSED,
            closedAt = Instant.now(),
        )
        val periodRepo = FakeBillingPeriodRepository(listOf(draft, closed))
        val apartmentRepo = FakeActiveApartmentRepository()
        val viewModel = PeriodsViewModel(periodRepo, apartmentRepo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }

        advanceUntilIdle()

        // No debe abrir confirmación de borrado para un periodo cerrado.
        viewModel.onRequestDeleteDraft(closed)
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.pendingDeletePeriod)

        // Editar el borrador.
        viewModel.onOpenEditSheet(draft)
        advanceUntilIdle()
        viewModel.onBillTotalChanged("295.50")
        viewModel.onSavePeriod()
        advanceUntilIdle()

        val updatedDraft = viewModel.uiState.value.periods.first { it.id == 1 }
        assertEquals(BigDecimal("295.50"), updatedDraft.billTotal)

        // Eliminar el borrador con confirmación.
        viewModel.onRequestDeleteDraft(updatedDraft)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.pendingDeletePeriod?.id)

        viewModel.onConfirmDeleteDraft()
        advanceUntilIdle()

        assertEquals(listOf(2), viewModel.uiState.value.periods.map { it.id })
    }
}

private class FakeBillingPeriodRepository(
    initialPeriods: List<BillingPeriod> = emptyList(),
) : BillingPeriodRepository {

    private var nextId = (initialPeriods.maxOfOrNull { it.id } ?: 0) + 1
    private val periods = MutableStateFlow(initialPeriods)

    override fun observeAll(): Flow<List<BillingPeriod>> =
        periods.map { list -> list.sortedWith(compareByDescending<BillingPeriod> { it.year }.thenByDescending { it.month }) }

    override fun observeById(id: Int): Flow<BillingPeriod?> =
        periods.map { list -> list.find { it.id == id } }

    override fun observeReadings(periodId: Int): Flow<List<MeterReading>> =
        MutableStateFlow(emptyList())

    override suspend fun getById(id: Int): BillingPeriod? =
        periods.value.find { it.id == id }

    override suspend fun createPeriod(period: BillingPeriod): Int {
        val assignedId = nextId++
        periods.value = periods.value + period.copy(id = assignedId)
        return assignedId
    }

    override suspend fun updatePeriod(period: BillingPeriod) {
        periods.value = periods.value.map { if (it.id == period.id) period else it }
    }

    override suspend fun saveReading(reading: MeterReading) = Unit

    override suspend fun closePeriod(periodId: Int) {
        periods.value = periods.value.map {
            if (it.id == periodId) it.copy(status = PeriodStatus.CLOSED, closedAt = Instant.now()) else it
        }
    }

    override suspend fun deleteDraft(periodId: Int) {
        periods.value = periods.value.filterNot { it.id == periodId && it.status == PeriodStatus.DRAFT }
    }

    override suspend fun getPreviousReading(apartment: Apartment, year: Int, month: Int): BigDecimal =
        apartment.initialReading
}

private class FakeActiveApartmentRepository : ApartmentRepository {
    override fun observeActive(): Flow<List<Apartment>> = MutableStateFlow(emptyList())
    override fun observeAll(): Flow<List<Apartment>> = MutableStateFlow(emptyList())
    override suspend fun getById(id: Int): Apartment? = null
    override suspend fun insert(apartment: Apartment): Int = 1
    override suspend fun update(apartment: Apartment) = Unit
}
