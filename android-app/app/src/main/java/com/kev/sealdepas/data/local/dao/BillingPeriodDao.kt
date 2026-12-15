/**
 * ARCHIVO: BillingPeriodDao.kt (Capa: data/local/dao/)
 *
 * ¿Para qué sirve?
 * DAO de Room para leer, crear, actualizar, cerrar y eliminar borradores en la tabla `billing_periods`.
 * Fíjate que `deleteDraft` incluye `AND status = 'DRAFT'` en el propio SQL como doble seguridad
 * para no borrar nunca un periodo ya cerrado.
 */
package com.kev.sealdepas.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.kev.sealdepas.data.local.entity.BillingPeriodEntity
import com.kev.sealdepas.domain.PeriodStatus
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface BillingPeriodDao {

    @Query("SELECT * FROM billing_periods ORDER BY year DESC, month DESC")
    fun observeAll(): Flow<List<BillingPeriodEntity>>

    @Query("SELECT * FROM billing_periods WHERE id = :id")
    fun observeById(id: Int): Flow<BillingPeriodEntity?>

    @Query("SELECT * FROM billing_periods WHERE id = :id")
    suspend fun getById(id: Int): BillingPeriodEntity?

    @Insert
    suspend fun insert(entity: BillingPeriodEntity): Long

    @Update
    suspend fun update(entity: BillingPeriodEntity)

    @Query("UPDATE billing_periods SET status = :status, closed_at = :closedAt WHERE id = :id")
    suspend fun updateStatus(id: Int, status: PeriodStatus, closedAt: Instant)

    @Query("DELETE FROM billing_periods WHERE id = :id AND status = 'DRAFT'")
    suspend fun deleteDraft(id: Int)
}
