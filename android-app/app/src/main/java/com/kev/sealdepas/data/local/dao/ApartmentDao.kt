/**
 * ARCHIVO: ApartmentDao.kt (Capa: data/local/dao/)
 *
 * ¿Para qué sirve?
 * Es el DAO (Data Access Object) para consultar y modificar la tabla `apartments`.
 * Room (a través de KSP) genera automáticamente la implementación real al compilar y
 * verifica que cada consulta SQL escrita en `@Query` sea válida.
 *
 * Equivalencia en Flutter:
 * Un `@DriftAccessor` / DAO de Drift que expone métodos `.watch()` (aquí `Flow`) y `.get()` (`suspend`).
 */
package com.kev.sealdepas.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.kev.sealdepas.data.local.entity.ApartmentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ApartmentDao {

    @Query("SELECT * FROM apartments WHERE is_active = 1 ORDER BY display_order ASC, id ASC")
    fun observeActive(): Flow<List<ApartmentEntity>>

    @Query("SELECT * FROM apartments ORDER BY display_order ASC, id ASC")
    fun observeAll(): Flow<List<ApartmentEntity>>

    @Query("SELECT * FROM apartments WHERE id = :id")
    suspend fun getById(id: Int): ApartmentEntity?

    @Insert
    suspend fun insert(entity: ApartmentEntity): Long

    @Update
    suspend fun update(entity: ApartmentEntity)
}
