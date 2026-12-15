/**
 * ARCHIVO: ApartmentEntity.kt (Capa: data/local/entity/)
 *
 * ¿Para qué sirve?
 * Define la tabla SQLite `apartments` dentro de Room. Cada propiedad de esta `data class`
 * se convierte en una columna de la base de datos local.
 *
 * Anotaciones clave:
 * - `@Entity(tableName = ...)`: marca la clase como tabla de Room.
 * - `@PrimaryKey(autoGenerate = true)`: clave primaria autoincremental (`AUTOINCREMENT`).
 * - `@ColumnInfo(name = ...)`: define el nombre exacto de la columna en SQL (snake_case).
 *
 * Equivalencia en Flutter:
 * Una clase `class Apartments extends Table` en Drift.
 */
package com.kev.sealdepas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.math.BigDecimal
import java.time.LocalDate

@Entity(tableName = "apartments")
data class ApartmentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    @ColumnInfo(name = "display_order")
    val displayOrder: Int,
    @ColumnInfo(name = "meter_serial")
    val meterSerial: String? = null,
    @ColumnInfo(name = "initial_reading")
    val initialReading: BigDecimal,
    @ColumnInfo(name = "initial_date")
    val initialDate: LocalDate,
    @ColumnInfo(name = "is_active")
    val isActive: Boolean = true,
)
