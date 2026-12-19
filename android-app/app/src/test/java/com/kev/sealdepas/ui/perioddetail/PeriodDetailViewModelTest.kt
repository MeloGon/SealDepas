/**
 * ARCHIVO: PeriodDetailViewModelTest.kt (Tests unitarios de ui/perioddetail/)
 *
 * ¿Para qué sirve?
 * Verifica el flujo completo de [PeriodDetailViewModel]:
 * - Lee `periodId` desde `SavedStateHandle` (igual que Navigation Compose).
 * - Registra lecturas con `BigDecimal` (normalizando coma decimal) y recalcula el reparto
 *   proporcional en tiempo real.
 * - Impide cerrar el periodo mientras falten lecturas o haya errores (lectura menor a la anterior).
 * - Cierra el periodo al completar todas las lecturas válidas y bloquea ediciones posteriores.
 */
package com.kev.sealdepas.ui.perioddetail

import androidx.lifecycle.SavedStateHandle
import com.kev.sealdepas.domain.AlertType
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class PeriodDetailViewModelTest {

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
    fun `saving readings calculates proportional bill and enables closing period`() = runTest {
        val depa1 = Apartment(1, "Fio", 1, "S1", BigDecimal("1000"), LocalDate.of(2026, 12, 1))
        val depa2 = Apartment(2, "Karen", 2, "S2", BigDecimal("2000"), LocalDate.of(2026, 12, 1))
        val period = BillingPeriod(
            id = 10,
            year = 2026,
            month = 12,
            billKwh = BigDecimal("300"),
            billTotal = BigDecimal("240.00"),
            status = PeriodStatus.DRAFT,
        )

        val periodRepo = FakeDetailPeriodRepository(period)
        val apartmentRepo = FakeDetailApartmentRepository(listOf(depa1, depa2))
        val viewModel = PeriodDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf("periodId" to 10)),
            billingPeriodRepository = periodRepo,
            apartmentRepository = apartmentRepo,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }

        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.totalCount)
        assertEquals(0, viewModel.uiState.value.registeredCount)
        assertFalse(viewModel.uiState.value.canClosePeriod)

        // Registrar lectura para Fio (+100 kWh -> S/ 80.00)
        viewModel.onOpenReadingSheet(viewModel.uiState.value.readingRows[0])
        advanceUntilIdle()
        viewModel.onReadingInputChanged("1100")
        viewModel.onSaveReading()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.registeredCount)
        assertFalse(viewModel.uiState.value.canClosePeriod)

        // Registrar lectura para Karen (+150 kWh -> S/ 120.00)
        viewModel.onOpenReadingSheet(viewModel.uiState.value.readingRows[1])
        advanceUntilIdle()
        viewModel.onReadingInputChanged("2150,0")
        viewModel.onSaveReading()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.registeredCount)
        assertTrue(state.canClosePeriod)

        val result = state.billingResult!!
        assertEquals(BigDecimal("80.00"), result.apartments[0].amountDue)
        assertEquals(BigDecimal("120.00"), result.apartments[1].amountDue)
        assertEquals(0, BigDecimal("50").compareTo(result.mainHouseUsageKwh))
        assertEquals(BigDecimal("40.00"), result.mainHouseAmountDue)
        assertTrue(state.whatsAppSummary!!.contains("Diciembre 2026"))
        assertTrue(state.whatsAppSummary!!.contains("Fio: 100 kWh → S/ 80.00"))

        // Cerrar periodo
        viewModel.onRequestClosePeriod()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showCloseConfirmDialog)

        viewModel.onConfirmClosePeriod()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isClosed)
        assertEquals(PeriodDetailTab.SUMMARY, viewModel.uiState.value.selectedTab)

        // Ya cerrado no debe permitir abrir el sheet para editar lecturas.
        viewModel.onOpenReadingSheet(viewModel.uiState.value.readingRows[0])
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.readingSheet)
    }

    @Test
    fun `negative reading triggers error alert and prevents closing period`() = runTest {
        val depa1 = Apartment(1, "Fio", 1, "S1", BigDecimal("1000"), LocalDate.of(2026, 12, 1))
        val period = BillingPeriod(
            id = 5,
            year = 2026,
            month = 12,
            billKwh = BigDecimal("200"),
            billTotal = BigDecimal("160.00"),
            status = PeriodStatus.DRAFT,
        )

        val periodRepo = FakeDetailPeriodRepository(period)
        val apartmentRepo = FakeDetailApartmentRepository(listOf(depa1))
        val viewModel = PeriodDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf("periodId" to 5)),
            billingPeriodRepository = periodRepo,
            apartmentRepository = apartmentRepo,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }

        advanceUntilIdle()
        viewModel.onOpenReadingSheet(viewModel.uiState.value.readingRows.single())
        advanceUntilIdle()
        viewModel.onReadingInputChanged("950")
        viewModel.onSaveReading()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        val result = state.billingResult
        assertNotNull(result)
        assertTrue(result!!.hasErrors)
        assertEquals(AlertType.READING_LOWER_THAN_PREVIOUS, result.alerts.single().type)
        assertFalse(state.canClosePeriod)
    }
}

private class FakeDetailPeriodRepository(
    initialPeriod: BillingPeriod,
) : BillingPeriodRepository {

    private val periodFlow = MutableStateFlow<BillingPeriod?>(initialPeriod)
    private val readingsFlow = MutableStateFlow<List<MeterReading>>(emptyList())

    override fun observeAll(): Flow<List<BillingPeriod>> =
        periodFlow.map { listOfNotNull(it) }

    override fun observeById(id: Int): Flow<BillingPeriod?> =
        periodFlow.map { if (it?.id == id) it else null }

    override fun observeReadings(periodId: Int): Flow<List<MeterReading>> =
        readingsFlow.map { list -> list.filter { it.periodId == periodId } }

    override suspend fun getById(id: Int): BillingPeriod? =
        periodFlow.value?.takeIf { it.id == id }

    override suspend fun createPeriod(period: BillingPeriod): Int = period.id

    override suspend fun updatePeriod(period: BillingPeriod) {
        periodFlow.value = period
    }

    override suspend fun saveReading(reading: MeterReading) {
        val current = readingsFlow.value.filterNot {
            it.periodId == reading.periodId && it.apartmentId == reading.apartmentId
        }
        readingsFlow.value = current + reading.copy(id = current.size + 1)
    }

    override suspend fun closePeriod(periodId: Int) {
        periodFlow.value = periodFlow.value?.copy(
            status = PeriodStatus.CLOSED,
            closedAt = Instant.now(),
        )
    }

    override suspend fun deleteDraft(periodId: Int) = Unit

    override suspend fun getPreviousReading(apartment: Apartment, year: Int, month: Int): BigDecimal =
        apartment.initialReading
}

private class FakeDetailApartmentRepository(
    initialItems: List<Apartment>,
) : ApartmentRepository {

    private val items = MutableStateFlow(initialItems)

    override fun observeActive(): Flow<List<Apartment>> =
        items.map { list -> list.filter { it.isActive } }

    override fun observeAll(): Flow<List<Apartment>> = items

    override suspend fun getById(id: Int): Apartment? = items.value.find { it.id == id }

    override suspend fun insert(apartment: Apartment): Int = apartment.id

    override suspend fun update(apartment: Apartment) = Unit
}
