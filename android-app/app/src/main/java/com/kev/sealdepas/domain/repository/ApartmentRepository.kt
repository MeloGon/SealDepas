/**
 * ARCHIVO: ApartmentRepository.kt (Capa: domain/repository/)
 *
 * ¿Para qué sirve?
 * Es la interfaz (contrato) que define qué operaciones se pueden hacer con los departamentos,
 * sin importar de dónde vienen los datos (Room local en Fase 1, o Room + API Ktor en Fase 2).
 *
 * Conceptos clave de Kotlin aquí:
 * - `Flow<List<Apartment>>`: equivalente a `Stream<List<Apartment>>` en Dart. Emite una lista
 *   nueva automáticamente cada vez que cambia la tabla en la base de datos.
 * - `suspend fun`: equivalente a `Future<...>` + `async` en Dart (operaciones asíncronas).
 */
package com.kev.sealdepas.domain.repository

import com.kev.sealdepas.domain.Apartment
import kotlinx.coroutines.flow.Flow

interface ApartmentRepository {
    fun observeActive(): Flow<List<Apartment>>
    fun observeAll(): Flow<List<Apartment>>
    suspend fun getById(id: Int): Apartment?
    suspend fun insert(apartment: Apartment): Int
    suspend fun update(apartment: Apartment)
}
