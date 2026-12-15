/**
 * ARCHIVO: Mappers.kt (Capa: data/local/)
 *
 * ¿Para qué sirve?
 * Traduce los objetos entre las entidades de Room (`*Entity`, usadas para SQLite) y los modelos
 * limpios de dominio (`Apartment`, `BillingPeriod`, `MeterReading`, usados por la UI y ViewModels).
 *
 * Concepto de Kotlin usado:
 * "Extension functions" (`fun ApartmentEntity.toDomain()`), que agregan métodos a una clase sin
 * modificarla. Es exactamente igual a `extension ApartmentEntityMapper on ApartmentEntity` en Dart.
 */
package com.kev.sealdepas.data.local

import com.kev.sealdepas.data.local.entity.ApartmentEntity
import com.kev.sealdepas.data.local.entity.BillingPeriodEntity
import com.kev.sealdepas.data.local.entity.MeterReadingEntity
import com.kev.sealdepas.domain.Apartment
import com.kev.sealdepas.domain.BillingPeriod
import com.kev.sealdepas.domain.MeterReading

fun ApartmentEntity.toDomain(): Apartment = Apartment(
    id = id,
    name = name,
    displayOrder = displayOrder,
    meterSerial = meterSerial,
    initialReading = initialReading,
    initialDate = initialDate,
    isActive = isActive,
)

fun Apartment.toEntity(): ApartmentEntity = ApartmentEntity(
    id = id,
    name = name,
    displayOrder = displayOrder,
    meterSerial = meterSerial,
    initialReading = initialReading,
    initialDate = initialDate,
    isActive = isActive,
)

fun BillingPeriodEntity.toDomain(): BillingPeriod = BillingPeriod(
    id = id,
    year = year,
    month = month,
    billReadingDate = billReadingDate,
    billKwh = billKwh,
    billTotal = billTotal,
    status = status,
    createdAt = createdAt,
    closedAt = closedAt,
)

fun BillingPeriod.toEntity(): BillingPeriodEntity = BillingPeriodEntity(
    id = id,
    year = year,
    month = month,
    billReadingDate = billReadingDate,
    billKwh = billKwh,
    billTotal = billTotal,
    status = status,
    createdAt = createdAt,
    closedAt = closedAt,
)

fun MeterReadingEntity.toDomain(): MeterReading = MeterReading(
    id = id,
    periodId = periodId,
    apartmentId = apartmentId,
    value = value,
    readingDate = readingDate,
    source = source,
    scannedSerial = scannedSerial,
    confidence = confidence,
)

fun MeterReading.toEntity(): MeterReadingEntity = MeterReadingEntity(
    id = id,
    periodId = periodId,
    apartmentId = apartmentId,
    value = value,
    readingDate = readingDate,
    source = source,
    scannedSerial = scannedSerial,
    confidence = confidence,
)
