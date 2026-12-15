/**
 * ARCHIVO: LocalApartmentRepository.kt (Capa: data/repository/)
 *
 * ¿Para qué sirve?
 * Implementación local (usando Room) del contrato [ApartmentRepository].
 * Recibe [ApartmentDao] automáticamente gracias a `@Inject constructor(...)` de Hilt
 * y traduce las entidades de Room a modelos de dominio usando [toDomain] y [toEntity].
 *
 * Equivalencia en Flutter:
 * Una clase `LocalApartmentRepository implements ApartmentRepository` anotada con `@LazySingleton`
 * en `injectable`.
 */
package com.kev.sealdepas.data.repository

import com.kev.sealdepas.data.local.dao.ApartmentDao
import com.kev.sealdepas.data.local.toDomain
import com.kev.sealdepas.data.local.toEntity
import com.kev.sealdepas.domain.Apartment
import com.kev.sealdepas.domain.repository.ApartmentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class LocalApartmentRepository @Inject constructor(
    private val apartmentDao: ApartmentDao,
) : ApartmentRepository {

    override fun observeActive(): Flow<List<Apartment>> =
        apartmentDao.observeActive().map { entities -> entities.map { it.toDomain() } }

    override fun observeAll(): Flow<List<Apartment>> =
        apartmentDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getById(id: Int): Apartment? =
        apartmentDao.getById(id)?.toDomain()

    override suspend fun insert(apartment: Apartment): Int =
        apartmentDao.insert(apartment.toEntity()).toInt()

    override suspend fun update(apartment: Apartment) {
        apartmentDao.update(apartment.toEntity())
    }
}
