/**
 * ARCHIVO: BillingCalculatorTest.kt (Tests unitarios de domain/)
 *
 * ¿Para qué sirve?
 * Verifica automáticamente todas las reglas matemáticas y alertas de [calculateBill] y
 * [formatWhatsAppSummary] usando JUnit (corre en la JVM de tu Mac en milisegundos, sin celular).
 *
 * Equivalencia en Flutter:
 * Un archivo `test/domain/billing_calculator_test.dart` usando `package:test/test.dart`.
 */
package com.kev.sealdepas.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class BillingCalculatorTest {

    @Test
    fun `plan example calculates exact usage, percentages, and amounts`() {
        val result = calculateBill(
            billKwh = BigDecimal("350"),
            billTotal = BigDecimal("280.00"),
            readings = listOf(
                ApartmentReadingInput(1, "Depa 1", BigDecimal("1000"), BigDecimal("1120")),
                ApartmentReadingInput(2, "Depa 2", BigDecimal("2000"), BigDecimal("2095")),
                ApartmentReadingInput(3, "Depa 3", BigDecimal("3000"), BigDecimal("3080")),
            ),
        )

        assertEquals(3, result.apartments.size)

        assertEquals(BigDecimal("120"), result.apartments[0].usageKwh)
        assertEquals(BigDecimal("0.342857"), result.apartments[0].percentage)
        assertEquals(BigDecimal("96.00"), result.apartments[0].amountDue)

        assertEquals(BigDecimal("95"), result.apartments[1].usageKwh)
        assertEquals(BigDecimal("0.271429"), result.apartments[1].percentage)
        assertEquals(BigDecimal("76.00"), result.apartments[1].amountDue)

        assertEquals(BigDecimal("80"), result.apartments[2].usageKwh)
        assertEquals(BigDecimal("0.228571"), result.apartments[2].percentage)
        assertEquals(BigDecimal("64.00"), result.apartments[2].amountDue)

        assertEquals(BigDecimal("55"), result.mainHouseUsageKwh)
        assertEquals(BigDecimal("0.157143"), result.mainHousePercentage)
        assertEquals(BigDecimal("44.00"), result.mainHouseAmountDue)
        assertTrue(result.alerts.isEmpty())
        assertFalse(result.hasErrors)
    }

    @Test
    fun `main house absorbs rounding remainder cent`() {
        val result = calculateBill(
            billKwh = BigDecimal("300"),
            billTotal = BigDecimal("100.00"),
            readings = listOf(
                ApartmentReadingInput(1, "Depa 1", BigDecimal("0"), BigDecimal("100")),
                ApartmentReadingInput(2, "Depa 2", BigDecimal("0"), BigDecimal("100")),
                ApartmentReadingInput(3, "Depa 3", BigDecimal("0"), BigDecimal("100")),
            ),
        )

        // Cada depa paga 33.33 (3 * 33.33 = 99.99) -> la casa absorbe 0.01
        result.apartments.forEach { apartment ->
            assertEquals(BigDecimal("33.33"), apartment.amountDue)
        }
        assertEquals(BigDecimal("0"), result.mainHouseUsageKwh)
        assertEquals(BigDecimal("0.01"), result.mainHouseAmountDue)

        val totalSum = result.apartments.fold(BigDecimal.ZERO) { acc, item -> acc + item.amountDue } + result.mainHouseAmountDue
        assertEquals(BigDecimal("100.00"), totalSum)
    }

    @Test
    fun `decimal meter readings preserve precision`() {
        val result = calculateBill(
            billKwh = BigDecimal("100.00"),
            billTotal = BigDecimal("85.50"),
            readings = listOf(
                ApartmentReadingInput(1, "Depa 1", BigDecimal("006924.8"), BigDecimal("006950.3")),
                ApartmentReadingInput(2, "Depa 2", BigDecimal("002554.04"), BigDecimal("002584.29")),
            ),
        )

        assertEquals(0, BigDecimal("25.5").compareTo(result.apartments[0].usageKwh))
        assertEquals(0, BigDecimal("30.25").compareTo(result.apartments[1].usageKwh))
        assertEquals(BigDecimal("21.80"), result.apartments[0].amountDue)
        assertEquals(BigDecimal("25.86"), result.apartments[1].amountDue)
        assertEquals(0, BigDecimal("44.25").compareTo(result.mainHouseUsageKwh))
        assertEquals(BigDecimal("37.84"), result.mainHouseAmountDue)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `zero bill kWh throws IllegalArgumentException`() {
        calculateBill(
            billKwh = BigDecimal.ZERO,
            billTotal = BigDecimal("100.00"),
            readings = emptyList(),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `negative bill total throws IllegalArgumentException`() {
        calculateBill(
            billKwh = BigDecimal("100"),
            billTotal = BigDecimal("-10.00"),
            readings = emptyList(),
        )
    }

    @Test
    fun `empty apartment readings assigns full bill to main house`() {
        val result = calculateBill(
            billKwh = BigDecimal("200"),
            billTotal = BigDecimal("150.5"),
            readings = emptyList(),
        )

        assertEquals(BigDecimal("200"), result.mainHouseUsageKwh)
        assertEquals(BigDecimal("150.50"), result.mainHouseAmountDue)
        assertTrue(result.alerts.isEmpty())
    }

    @Test
    fun `emits error alert when current reading is lower than previous`() {
        val result = calculateBill(
            billKwh = BigDecimal("200"),
            billTotal = BigDecimal("160.00"),
            readings = listOf(
                ApartmentReadingInput(1, "Depa 1", BigDecimal("500"), BigDecimal("450")),
            ),
        )

        assertTrue(result.hasErrors)
        val alert = result.alerts.single()
        assertEquals(AlertType.READING_LOWER_THAN_PREVIOUS, alert.type)
        assertEquals(AlertSeverity.ERROR, alert.severity)
        assertEquals(1, alert.apartmentId)
    }

    @Test
    fun `emits warning alert when total apartment usage exceeds bill kWh`() {
        val result = calculateBill(
            billKwh = BigDecimal("100"),
            billTotal = BigDecimal("80.00"),
            readings = listOf(
                ApartmentReadingInput(1, "Depa 1", BigDecimal("0"), BigDecimal("70")),
                ApartmentReadingInput(2, "Depa 2", BigDecimal("0"), BigDecimal("50")),
            ),
        )

        assertEquals(BigDecimal("-20"), result.mainHouseUsageKwh)
        assertFalse(result.hasErrors)
        assertEquals(1, result.alerts.size)
        assertEquals(AlertType.TOTAL_USAGE_EXCEEDS_BILL, result.alerts[0].type)
        assertEquals(AlertSeverity.WARNING, result.alerts[0].severity)
    }

    @Test
    fun `emits optional alerts for date gap, abnormal usage, serial mismatch, and confidence`() {
        val result = calculateBill(
            billKwh = BigDecimal("300"),
            billTotal = BigDecimal("240.00"),
            readings = listOf(
                ApartmentReadingInput(
                    apartmentId = 2,
                    name = "Depa 2",
                    previousReading = BigDecimal("1000"),
                    currentReading = BigDecimal("1150"), // 150 > 2 * 60
                    threeMonthAverageUsage = BigDecimal("60"),
                    daysFromBillDate = -5, // > 3 días
                    expectedSerial = "1707162103",
                    scannedSerial = "1707161762",
                    confidence = ReadingConfidence.MEDIUM,
                ),
            ),
        )

        val alertTypes = result.alerts.map { it.type }.toSet()
        assertEquals(
            setOf(
                AlertType.READING_DATE_FAR_FROM_BILL,
                AlertType.ABNORMAL_USAGE,
                AlertType.SERIAL_MISMATCH,
                AlertType.LOW_OR_MEDIUM_CONFIDENCE,
            ),
            alertTypes,
        )
    }

    @Test
    fun `does not emit alerts when values are within valid bounds`() {
        val result = calculateBill(
            billKwh = BigDecimal("300"),
            billTotal = BigDecimal("240.00"),
            readings = listOf(
                ApartmentReadingInput(
                    apartmentId = 1,
                    name = "Depa 1",
                    previousReading = BigDecimal("1000"),
                    currentReading = BigDecimal("1120"), // 120 == 2 * 60 (no supera el doble)
                    threeMonthAverageUsage = BigDecimal("60"),
                    daysFromBillDate = 3, // justo en el límite
                    expectedSerial = "1707162103",
                    scannedSerial = " 1707162103 ",
                    confidence = ReadingConfidence.HIGH,
                ),
            ),
        )

        assertTrue(result.alerts.isEmpty())
    }

    @Test
    fun `formatWhatsAppSummary produces exact Spanish summary text`() {
        val result = calculateBill(
            billKwh = BigDecimal("350.00"),
            billTotal = BigDecimal("280"),
            readings = listOf(
                ApartmentReadingInput(1, "Depa 1", BigDecimal("1000.0"), BigDecimal("1120.0")),
                ApartmentReadingInput(2, "Depa 2", BigDecimal("2000"), BigDecimal("2095")),
                ApartmentReadingInput(3, "Depa 3", BigDecimal("3000"), BigDecimal("3080")),
            ),
        )

        val expected = """
            ⚡ Luz — Noviembre 2026
            Recibo: 350 kWh · S/ 280.00

            Depa 1: 120 kWh → S/ 96.00
            Depa 2: 95 kWh → S/ 76.00
            Depa 3: 80 kWh → S/ 64.00
            Casa adelante: 55 kWh → S/ 44.00
        """.trimIndent()

        assertEquals(expected, formatWhatsAppSummary("Noviembre 2026", result))
    }
}
