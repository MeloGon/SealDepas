/**
 * ARCHIVO: BillingPeriodEntity.kt (Capa: data/local/entity/)
 *
 * ¿Para qué sirve?
 * Define la tabla SQLite `billing_periods`, que almacena los datos de cada recibo mensual
 * (año, mes, kWh totales, monto total y estado borrador/cerrado).
 *
 * Detalle importante:
 * El índice `Index(value = ["year", "month"], unique = true)` impide a nivel de base de datos
 * que se creen dos periodos duplicados para el mismo mes y año.
 */
package com.kev.sealdepas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.kev.sealdepas.domain.PeriodStatus
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "billing_periods",
    indices = [Index(value = ["year", "month"], unique = true)],
)
data class BillingPeriodEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val year: Int,
    val month: Int,
    @ColumnInfo(name = "bill_reading_date")
    val billReadingDate: LocalDate? = null,
    @ColumnInfo(name = "bill_kwh")
    val billKwh: BigDecimal,
    @ColumnInfo(name = "bill_total")
    val billTotal: BigDecimal,
    val status: PeriodStatus = PeriodStatus.DRAFT,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "closed_at")
    val closedAt: Instant? = null,
)
