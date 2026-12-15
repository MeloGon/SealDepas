/**
 * ARCHIVO: Converters.kt (Capa: data/local/)
 *
 * ¿Para qué sirve?
 * Enseña a Room cómo guardar y recuperar tipos de Kotlin/Java que SQLite no soporta de forma nativa
 * (SQLite solo entiende TEXT, INTEGER, REAL y BLOB).
 *
 * Decisiones importantes:
 * - [BigDecimal] se guarda como `TEXT` exacto (`toPlainString()`) y NUNCA como `REAL`/`Double`,
 *   para evitar errores de redondeo con dinero y lecturas de medidores.
 * - [LocalDate] se guarda en formato ISO-8601 (`"2026-12-15"`), que además se puede ordenar en SQL.
 * - [Instant] se guarda como milisegundos epoch (`Long`).
 * - Los enums se guardan por su nombre (`"DRAFT"`, `"CLOSED"`).
 *
 * Equivalencia en Flutter:
 * Un `TypeConverter<DartType, SqlType>` en Drift.
 */
package com.kev.sealdepas.data.local

import androidx.room.TypeConverter
import com.kev.sealdepas.domain.PeriodStatus
import com.kev.sealdepas.domain.ReadingConfidence
import com.kev.sealdepas.domain.ReadingSource
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

class Converters {

    @TypeConverter
    fun fromBigDecimal(value: BigDecimal?): String? = value?.toPlainString()

    @TypeConverter
    fun toBigDecimal(value: String?): BigDecimal? = value?.let { BigDecimal(it) }

    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let { LocalDate.parse(it) }

    @TypeConverter
    fun fromInstant(value: Instant?): Long? = value?.toEpochMilli()

    @TypeConverter
    fun toInstant(value: Long?): Instant? = value?.let { Instant.ofEpochMilli(it) }

    @TypeConverter
    fun fromPeriodStatus(value: PeriodStatus?): String? = value?.name

    @TypeConverter
    fun toPeriodStatus(value: String?): PeriodStatus? = value?.let { PeriodStatus.valueOf(it) }

    @TypeConverter
    fun fromReadingSource(value: ReadingSource?): String? = value?.name

    @TypeConverter
    fun toReadingSource(value: String?): ReadingSource? = value?.let { ReadingSource.valueOf(it) }

    @TypeConverter
    fun fromReadingConfidence(value: ReadingConfidence?): String? = value?.name

    @TypeConverter
    fun toReadingConfidence(value: String?): ReadingConfidence? = value?.let { ReadingConfidence.valueOf(it) }
}
