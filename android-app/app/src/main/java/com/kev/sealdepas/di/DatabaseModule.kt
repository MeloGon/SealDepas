/**
 * ARCHIVO: DatabaseModule.kt (Capa: di/)
 *
 * ¿Para qué sirve?
 * Módulo de Hilt que le enseña cómo construir objetos de librerías externas (como Room),
 * a los que NO podemos ponerles `@Inject constructor` porque no escribimos su código.
 *
 * Anotaciones clave:
 * - `@Module`: marca un archivo de configuración de dependencias para Hilt.
 * - `@InstallIn(SingletonComponent::class)`: estas dependencias viven mientras la app esté abierta.
 * - `@Provides` + `@Singleton`: crea una única instancia compartida de la BD en toda la app.
 *
 * Equivalencia en Flutter:
 * Un `@module` en `injectable` o `getIt.registerLazySingleton<AppDatabase>(() => AppDatabase())`.
 */
package com.kev.sealdepas.di

import android.content.Context
import androidx.room.Room
import com.kev.sealdepas.data.local.SealDepasDatabase
import com.kev.sealdepas.data.local.dao.ApartmentDao
import com.kev.sealdepas.data.local.dao.BillingPeriodDao
import com.kev.sealdepas.data.local.dao.MeterReadingDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): SealDepasDatabase = Room.databaseBuilder(
        context,
        SealDepasDatabase::class.java,
        "sealdepas.db",
    ).build()

    @Provides
    fun provideApartmentDao(db: SealDepasDatabase): ApartmentDao = db.apartmentDao()

    @Provides
    fun provideBillingPeriodDao(db: SealDepasDatabase): BillingPeriodDao = db.billingPeriodDao()

    @Provides
    fun provideMeterReadingDao(db: SealDepasDatabase): MeterReadingDao = db.meterReadingDao()
}
