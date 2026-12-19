/**
 * ARCHIVO: MeterReadingDao.kt (Capa: data/local/dao/)
 *
 * ¿Para qué sirve?
 * DAO de Room para la tabla `meter_readings`.
 * Además del CRUD básico, incluye un `INNER JOIN` con `billing_periods` para encontrar
 * rápidamente la última lectura cerrada de un departamento antes de un año/mes dado
 * (necesaria para calcular `consumo = lectura_actual - lectura_anterior`).
 */
package com.kev.sealdepas.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.kev.sealdepas.data.local.entity.MeterReadingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MeterReadingDao {

    @Query("SELECT * FROM meter_readings WHERE period_id = :periodId ORDER BY apartment_id ASC")
    fun observeByPeriod(periodId: Int): Flow<List<MeterReadingEntity>>

    @Query("SELECT * FROM meter_readings WHERE period_id = :periodId AND apartment_id = :apartmentId LIMIT 1")
    suspend fun getByPeriodAndApartment(periodId: Int, apartmentId: Int): MeterReadingEntity?

    /**
     * Busca la lectura más reciente de un departamento en un periodo ya CERRADO y cronológicamente
     * anterior a `(year, month)`. Se usa como "lectura anterior" para calcular el consumo del mes.
     */
    @Query(
        """
        SELECT r.* FROM meter_readings r
        INNER JOIN billing_periods p ON r.period_id = p.id
        WHERE r.apartment_id = :apartmentId
          AND p.status = 'CLOSED'
          AND (p.year < :year OR (p.year = :year AND p.month < :month))
        ORDER BY p.year DESC, p.month DESC
        LIMIT 1
        """,
    )
    suspend fun getLatestClosedReadingBefore(
        apartmentId: Int,
        year: Int,
        month: Int,
    ): MeterReadingEntity?

    @Insert
    suspend fun insert(entity: MeterReadingEntity): Long

    @Update
    suspend fun update(entity: MeterReadingEntity)
}
