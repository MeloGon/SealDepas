/**
 * ARCHIVO: RepositoryModule.kt (Capa: di/)
 *
 * ¿Para qué sirve?
 * Módulo de Hilt que conecta cada interfaz de repositorio (`domain/repository/`) con su
 * implementación concreta (`data/repository/`).
 *
 * ¿Por qué `@Binds` en lugar de `@Provides`?
 * Cuando la implementación es código nuestro y ya tiene `@Inject constructor`, `@Binds` es más
 * limpio y eficiente: solo declara "cuando alguien pida la interfaz X, dale la clase Y".
 *
 * Equivalencia en Flutter:
 * `getIt.registerLazySingleton<ApartmentRepository>(() => LocalApartmentRepository(getIt()))`.
 */
package com.kev.sealdepas.di

import com.kev.sealdepas.data.repository.LocalApartmentRepository
import com.kev.sealdepas.data.repository.LocalBillingPeriodRepository
import com.kev.sealdepas.domain.repository.ApartmentRepository
import com.kev.sealdepas.domain.repository.BillingPeriodRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindApartmentRepository(
        impl: LocalApartmentRepository,
    ): ApartmentRepository

    @Binds
    @Singleton
    abstract fun bindBillingPeriodRepository(
        impl: LocalBillingPeriodRepository,
    ): BillingPeriodRepository
}
