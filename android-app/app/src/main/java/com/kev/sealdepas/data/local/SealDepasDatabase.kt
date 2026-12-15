/**
 * ARCHIVO: SealDepasDatabase.kt (Capa: data/local/)
 *
 * ¿Para qué sirve?
 * Es el punto central de Room que declara todas las tablas (`entities`), la versión del esquema,
 * los conversores de tipos (`@TypeConverters`) y expone los DAOs.
 * Solo existe UNA instancia de esta clase en toda la app (creada como `@Singleton` en [DatabaseModule]).
 *
 * Equivalencia en Flutter:
 * La clase `@DriftDatabase(tables: [...]) class AppDatabase extends _$AppDatabase` de Drift.
 */
package com.kev.sealdepas.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.kev.sealdepas.data.local.dao.ApartmentDao
import com.kev.sealdepas.data.local.dao.BillingPeriodDao
import com.kev.sealdepas.data.local.dao.MeterReadingDao
import com.kev.sealdepas.data.local.entity.ApartmentEntity
import com.kev.sealdepas.data.local.entity.BillingPeriodEntity
import com.kev.sealdepas.data.local.entity.MeterReadingEntity

@Database(
    entities = [
        ApartmentEntity::class,
        BillingPeriodEntity::class,
        MeterReadingEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class SealDepasDatabase : RoomDatabase() {
    abstract fun apartmentDao(): ApartmentDao
    abstract fun billingPeriodDao(): BillingPeriodDao
    abstract fun meterReadingDao(): MeterReadingDao
}
