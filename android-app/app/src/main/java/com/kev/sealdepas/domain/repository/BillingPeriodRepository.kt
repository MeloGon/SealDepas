/**
 * ARCHIVO: BillingPeriodRepository.kt (Capa: domain/repository/)
 *
 * ¿Para qué sirve?
 * Contrato para gestionar periodos mensuales (recibos) y sus lecturas de medidores.
 * Los ViewModels dependen de esta interfaz (y no de la implementación concreta) para que
 * sea fácil hacer tests y cambiar la fuente de datos en la Fase 2.
 */
package com.kev.sealdepas.domain.repository

import com.kev.sealdepas.domain.Apartment
import com.kev.sealdepas.domain.BillingPeriod
import com.kev.sealdepas.domain.MeterReading
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal

interface BillingPeriodRepository {
    fun observeAll(): Flow<List<BillingPeriod>>
    fun observeById(id: Int): Flow<BillingPeriod?>
    fun observeReadings(periodId: Int): Flow<List<MeterReading>>
    suspend fun getById(id: Int): BillingPeriod?
    suspend fun createPeriod(period: BillingPeriod): Int
    suspend fun updatePeriod(period: BillingPeriod)
    suspend fun saveReading(reading: MeterReading)
    suspend fun closePeriod(periodId: Int)
    suspend fun deleteDraft(periodId: Int)
    suspend fun getPreviousReading(apartment: Apartment, year: Int, month: Int): BigDecimal
}
