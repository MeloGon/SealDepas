/**
 * ARCHIVO: ConvertersAndMappersTest.kt (Tests unitarios de data/local/)
 *
 * ¿Para qué sirve?
 * Verifica que los conversores de Room ([Converters]) no pierdan precisión con `BigDecimal`,
 * fechas ni instantes, y que la traducción Entity <-> Domain ([toDomain] / [toEntity]) conserve
 * todos los campos intactos.
 */
package com.kev.sealdepas.data.local

import com.kev.sealdepas.domain.Apartment
import com.kev.sealdepas.domain.BillingPeriod
import com.kev.sealdepas.domain.MeterReading
import com.kev.sealdepas.domain.PeriodStatus
import com.kev.sealdepas.domain.ReadingConfidence
import com.kev.sealdepas.domain.ReadingSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

class ConvertersAndMappersTest {

    private val converters = Converters()

    @Test
    fun `BigDecimal round-trip preserves exact decimal precision`() {
        val original = BigDecimal("002554.040")
        val stored = converters.fromBigDecimal(original)
        val restored = converters.toBigDecimal(stored)

        assertEquals("2554.040", stored)
        assertEquals(original, restored)
        assertNull(converters.fromBigDecimal(null))
        assertNull(converters.toBigDecimal(null))
    }

    @Test
    fun `LocalDate and Instant round-trip preserve exact values`() {
        val date = LocalDate.of(2026, 12, 14)
        assertEquals("2026-12-14", converters.fromLocalDate(date))
        assertEquals(date, converters.toLocalDate("2026-12-14"))

        val instant = Instant.ofEpochMilli(1_765_728_000_000L)
        assertEquals(1_765_728_000_000L, converters.fromInstant(instant))
        assertEquals(instant, converters.toInstant(1_765_728_000_000L))
    }

    @Test
    fun `Apartment, BillingPeriod, and MeterReading mappers are reversible`() {
        val apartment = Apartment(
            id = 1,
            name = "Depa 1",
            displayOrder = 1,
            meterSerial = "1707162103",
            initialReading = BigDecimal("6924.8"),
            initialDate = LocalDate.of(2026, 11, 1),
            isActive = true,
        )
        assertEquals(apartment, apartment.toEntity().toDomain())

        val period = BillingPeriod(
            id = 2,
            year = 2026,
            month = 12,
            billReadingDate = LocalDate.of(2026, 12, 10),
            billKwh = BigDecimal("350.00"),
            billTotal = BigDecimal("280.00"),
            status = PeriodStatus.DRAFT,
            createdAt = Instant.ofEpochMilli(1_765_728_000_000L),
            closedAt = null,
        )
        assertEquals(period, period.toEntity().toDomain())

        val reading = MeterReading(
            id = 3,
            periodId = 2,
            apartmentId = 1,
            value = BigDecimal("7044.8"),
            readingDate = LocalDate.of(2026, 12, 11),
            source = ReadingSource.MANUAL,
            scannedSerial = "1707162103",
            confidence = ReadingConfidence.HIGH,
        )
        assertEquals(reading, reading.toEntity().toDomain())
    }
}
