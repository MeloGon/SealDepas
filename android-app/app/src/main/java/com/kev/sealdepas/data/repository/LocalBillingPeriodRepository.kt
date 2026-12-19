/**
 * ARCHIVO: LocalBillingPeriodRepository.kt (Capa: data/repository/)
 *
 * ¿Para qué sirve?
 * Implementación local (usando Room) de [BillingPeriodRepository].
 * Coordina dos DAOs ([BillingPeriodDao] y [MeterReadingDao]) y aplica dos reglas clave de negocio:
 * 1. Bloquea cualquier edición de periodos o lecturas si el periodo ya está [PeriodStatus.CLOSED].
 * 2. Al buscar la lectura anterior de un depa, usa la del último periodo cerrado; si no hay o si
 *    hubo un cambio de medidor (fecha inicial más reciente), usa `apartment.initialReading`.
 */
package com.kev.sealdepas.data.repository

import com.kev.sealdepas.data.local.dao.BillingPeriodDao
import com.kev.sealdepas.data.local.dao.MeterReadingDao
import com.kev.sealdepas.data.local.toDomain
import com.kev.sealdepas.data.local.toEntity
import com.kev.sealdepas.domain.Apartment
import com.kev.sealdepas.domain.BillingPeriod
import com.kev.sealdepas.domain.MeterReading
import com.kev.sealdepas.domain.PeriodStatus
import com.kev.sealdepas.domain.repository.BillingPeriodRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.time.Instant
import javax.inject.Inject

class LocalBillingPeriodRepository @Inject constructor(
    private val billingPeriodDao: BillingPeriodDao,
    private val meterReadingDao: MeterReadingDao,
) : BillingPeriodRepository {

    override fun observeAll(): Flow<List<BillingPeriod>> =
        billingPeriodDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeById(id: Int): Flow<BillingPeriod?> =
        billingPeriodDao.observeById(id).map { it?.toDomain() }

    override fun observeReadings(periodId: Int): Flow<List<MeterReading>> =
        meterReadingDao.observeByPeriod(periodId).map { entities -> entities.map { it.toDomain() } }

    override suspend fun getById(id: Int): BillingPeriod? =
        billingPeriodDao.getById(id)?.toDomain()

    override suspend fun createPeriod(period: BillingPeriod): Int =
        billingPeriodDao.insert(period.toEntity()).toInt()

    /** Actualiza los datos del recibo de un periodo solo si aún está en estado DRAFT. */
    override suspend fun updatePeriod(period: BillingPeriod) {
        val current = billingPeriodDao.getById(period.id)
        check(current != null) { "El periodo ${period.id} no existe" }
        check(current.status != PeriodStatus.CLOSED) { "No se puede editar un periodo cerrado" }
        billingPeriodDao.update(period.toEntity())
    }

    /**
     * Crea o actualiza la lectura de un departamento dentro de un periodo borrador.
     * Si el periodo ya está CLOSED lanza error; si ya existía una lectura para ese depa,
     * conserva su `id` para hacer UPDATE en vez de borrar y reinsertar.
     */
    override suspend fun saveReading(reading: MeterReading) {
        val period = billingPeriodDao.getById(reading.periodId)
        check(period != null) { "El periodo ${reading.periodId} no existe" }
        check(period.status != PeriodStatus.CLOSED) { "No se pueden modificar lecturas de un periodo cerrado" }

        val existing = meterReadingDao.getByPeriodAndApartment(reading.periodId, reading.apartmentId)
        if (existing == null) {
            meterReadingDao.insert(reading.toEntity())
        } else {
            // Conservamos el id original para actualizar en lugar de borrar y reinsertar.
            meterReadingDao.update(reading.copy(id = existing.id).toEntity())
        }
    }

    override suspend fun closePeriod(periodId: Int) {
        billingPeriodDao.updateStatus(
            id = periodId,
            status = PeriodStatus.CLOSED,
            closedAt = Instant.now(),
        )
    }

    override suspend fun deleteDraft(periodId: Int) {
        billingPeriodDao.deleteDraft(periodId)
    }

    /**
     * Determina la lectura base ("lectura anterior") de un departamento para un mes dado:
     * - Si existe una lectura en un periodo cerrado previo y su fecha es igual o posterior a
     *   `apartment.initialDate`, usa esa lectura.
     * - Si no hay historial previo, o si el usuario cambió de medidor (actualizando `initialDate`
     *   a una fecha más reciente), usa `apartment.initialReading`.
     */
    override suspend fun getPreviousReading(
        apartment: Apartment,
        year: Int,
        month: Int,
    ): BigDecimal {
        val latestClosed = meterReadingDao.getLatestClosedReadingBefore(
            apartmentId = apartment.id,
            year = year,
            month = month,
        )
        return if (latestClosed != null && !latestClosed.readingDate.isBefore(apartment.initialDate)) {
            latestClosed.value
        } else {
            apartment.initialReading
        }
    }
}
