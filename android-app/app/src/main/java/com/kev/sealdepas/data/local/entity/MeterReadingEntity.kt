/**
 * ARCHIVO: MeterReadingEntity.kt (Capa: data/local/entity/)
 *
 * ¿Para qué sirve?
 * Define la tabla SQLite `meter_readings`, que guarda la lectura del medidor de cada departamento
 * en un periodo mensual determinado.
 *
 * Reglas de integridad en SQLite:
 * - ForeignKey a `billing_periods` con `CASCADE`: si borras un borrador de periodo, sus lecturas
 *   se borran automáticamente.
 * - ForeignKey a `apartments` con `RESTRICT`: evita borrar por error un departamento que ya tiene
 *   historial de lecturas.
 * - Índice único en `(period_id, apartment_id)`: garantiza máximo una lectura por depa y periodo.
 */
package com.kev.sealdepas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.kev.sealdepas.domain.ReadingConfidence
import com.kev.sealdepas.domain.ReadingSource
import java.math.BigDecimal
import java.time.LocalDate

@Entity(
    tableName = "meter_readings",
    foreignKeys = [
        ForeignKey(
            entity = BillingPeriodEntity::class,
            parentColumns = ["id"],
            childColumns = ["period_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ApartmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["apartment_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["period_id", "apartment_id"], unique = true),
        Index(value = ["apartment_id"]),
    ],
)
data class MeterReadingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    @ColumnInfo(name = "period_id")
    val periodId: Int,
    @ColumnInfo(name = "apartment_id")
    val apartmentId: Int,
    val value: BigDecimal,
    @ColumnInfo(name = "reading_date")
    val readingDate: LocalDate,
    val source: ReadingSource = ReadingSource.MANUAL,
    @ColumnInfo(name = "scanned_serial")
    val scannedSerial: String? = null,
    val confidence: ReadingConfidence? = null,
)
