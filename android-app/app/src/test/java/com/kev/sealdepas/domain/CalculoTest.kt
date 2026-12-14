package com.kev.sealdepas.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CalculoTest {

    @Test
    fun `ejemplo del plan calcula consumos, porcentajes y pagos exactos`() {
        val resultado = calcular(
            kwhRecibo = BigDecimal("350"),
            totalRecibo = BigDecimal("280.00"),
            lecturas = listOf(
                LecturaDepa(1, "Depa 1", BigDecimal("1000"), BigDecimal("1120")),
                LecturaDepa(2, "Depa 2", BigDecimal("2000"), BigDecimal("2095")),
                LecturaDepa(3, "Depa 3", BigDecimal("3000"), BigDecimal("3080")),
            ),
        )

        assertEquals(3, resultado.depas.size)

        assertEquals(BigDecimal("120"), resultado.depas[0].consumo)
        assertEquals(BigDecimal("0.342857"), resultado.depas[0].porcentaje)
        assertEquals(BigDecimal("96.00"), resultado.depas[0].pago)

        assertEquals(BigDecimal("95"), resultado.depas[1].consumo)
        assertEquals(BigDecimal("0.271429"), resultado.depas[1].porcentaje)
        assertEquals(BigDecimal("76.00"), resultado.depas[1].pago)

        assertEquals(BigDecimal("80"), resultado.depas[2].consumo)
        assertEquals(BigDecimal("0.228571"), resultado.depas[2].porcentaje)
        assertEquals(BigDecimal("64.00"), resultado.depas[2].pago)

        assertEquals(BigDecimal("55"), resultado.consumoCasa)
        assertEquals(BigDecimal("0.157143"), resultado.porcentajeCasa)
        assertEquals(BigDecimal("44.00"), resultado.pagoCasa)
        assertTrue(resultado.alertas.isEmpty())
        assertFalse(resultado.tieneErrores)
    }

    @Test
    fun `casa de adelante absorbe el centimo sobrante por redondeo`() {
        val resultado = calcular(
            kwhRecibo = BigDecimal("300"),
            totalRecibo = BigDecimal("100.00"),
            lecturas = listOf(
                LecturaDepa(1, "Depa 1", BigDecimal("0"), BigDecimal("100")),
                LecturaDepa(2, "Depa 2", BigDecimal("0"), BigDecimal("100")),
                LecturaDepa(3, "Depa 3", BigDecimal("0"), BigDecimal("100")),
            ),
        )

        // Cada depa paga 33.33 (3 * 33.33 = 99.99) -> casa absorbe 0.01
        resultado.depas.forEach { depa ->
            assertEquals(BigDecimal("33.33"), depa.pago)
        }
        assertEquals(BigDecimal("0"), resultado.consumoCasa)
        assertEquals(BigDecimal("0.01"), resultado.pagoCasa)

        val sumaTotal = resultado.depas.fold(BigDecimal.ZERO) { acc, d -> acc + d.pago } + resultado.pagoCasa
        assertEquals(BigDecimal("100.00"), sumaTotal)
    }

    @Test
    fun `lecturas con decimales de medidores LCD mantienen precision`() {
        val resultado = calcular(
            kwhRecibo = BigDecimal("100.00"),
            totalRecibo = BigDecimal("85.50"),
            lecturas = listOf(
                LecturaDepa(1, "Depa 1", BigDecimal("006924.8"), BigDecimal("006950.3")),
                LecturaDepa(2, "Depa 2", BigDecimal("002554.04"), BigDecimal("002584.29")),
            ),
        )

        assertEquals(0, BigDecimal("25.5").compareTo(resultado.depas[0].consumo))
        assertEquals(0, BigDecimal("30.25").compareTo(resultado.depas[1].consumo))
        assertEquals(BigDecimal("21.80"), resultado.depas[0].pago) // 85.50 * 25.5 / 100 = 21.8025
        assertEquals(BigDecimal("25.86"), resultado.depas[1].pago) // 85.50 * 30.25 / 100 = 25.86375
        assertEquals(0, BigDecimal("44.25").compareTo(resultado.consumoCasa))
        assertEquals(BigDecimal("37.84"), resultado.pagoCasa) // 85.50 - 21.80 - 25.86 = 37.84
    }

    @Test(expected = IllegalArgumentException::class)
    fun `kwh del recibo igual a cero lanza excepcion`() {
        calcular(
            kwhRecibo = BigDecimal.ZERO,
            totalRecibo = BigDecimal("100.00"),
            lecturas = emptyList(),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `total del recibo negativo lanza excepcion`() {
        calcular(
            kwhRecibo = BigDecimal("100"),
            totalRecibo = BigDecimal("-10.00"),
            lecturas = emptyList(),
        )
    }

    @Test
    fun `sin lecturas de depas la casa paga el total del recibo`() {
        val resultado = calcular(
            kwhRecibo = BigDecimal("200"),
            totalRecibo = BigDecimal("150.5"),
            lecturas = emptyList(),
        )

        assertEquals(BigDecimal("200"), resultado.consumoCasa)
        assertEquals(BigDecimal("150.50"), resultado.pagoCasa)
        assertTrue(resultado.alertas.isEmpty())
    }

    @Test
    fun `alerta de error cuando lectura actual es menor a la anterior`() {
        val resultado = calcular(
            kwhRecibo = BigDecimal("200"),
            totalRecibo = BigDecimal("160.00"),
            lecturas = listOf(
                LecturaDepa(1, "Depa 1", BigDecimal("500"), BigDecimal("450")),
            ),
        )

        assertTrue(resultado.tieneErrores)
        val alerta = resultado.alertas.single()
        assertEquals(TipoAlerta.LECTURA_MENOR_A_ANTERIOR, alerta.tipo)
        assertEquals(NivelAlerta.ERROR, alerta.nivel)
        assertEquals(1, alerta.depaId)
    }

    @Test
    fun `alerta de advertencia cuando suma de consumos supera kwh del recibo`() {
        val resultado = calcular(
            kwhRecibo = BigDecimal("100"),
            totalRecibo = BigDecimal("80.00"),
            lecturas = listOf(
                LecturaDepa(1, "Depa 1", BigDecimal("0"), BigDecimal("70")),
                LecturaDepa(2, "Depa 2", BigDecimal("0"), BigDecimal("50")),
            ),
        )

        assertEquals(BigDecimal("-20"), resultado.consumoCasa)
        assertFalse(resultado.tieneErrores)
        assertEquals(1, resultado.alertas.size)
        assertEquals(TipoAlerta.SUMA_CONSUMOS_EXCEDE_RECIBO, resultado.alertas[0].tipo)
        assertEquals(NivelAlerta.ADVERTENCIA, resultado.alertas[0].nivel)
    }

    @Test
    fun `alertas opcionales de fecha, consumo anomalo, serie y confianza`() {
        val resultado = calcular(
            kwhRecibo = BigDecimal("300"),
            totalRecibo = BigDecimal("240.00"),
            lecturas = listOf(
                LecturaDepa(
                    depaId = 2,
                    nombre = "Depa 2",
                    anterior = BigDecimal("1000"),
                    actual = BigDecimal("1150"), // consumo 150 > 2 * 60
                    promedioUltimos3Meses = BigDecimal("60"),
                    diasDiferenciaRecibo = -5, // > 3 días
                    serieEsperada = "1707162103",
                    serieLeida = "1707161762",
                    confianza = ConfianzaLectura.MEDIA,
                ),
            ),
        )

        val tipos = resultado.alertas.map { it.tipo }.toSet()
        assertEquals(
            setOf(
                TipoAlerta.FECHA_LEJANA_DEL_RECIBO,
                TipoAlerta.CONSUMO_ANOMALO,
                TipoAlerta.SERIE_NO_COINCIDE,
                TipoAlerta.CONFIANZA_BAJA_O_MEDIA,
            ),
            tipos,
        )
    }

    @Test
    fun `no dispara alertas cuando serie coincide, dias dentro de limite y confianza es alta`() {
        val resultado = calcular(
            kwhRecibo = BigDecimal("300"),
            totalRecibo = BigDecimal("240.00"),
            lecturas = listOf(
                LecturaDepa(
                    depaId = 1,
                    nombre = "Depa 1",
                    anterior = BigDecimal("1000"),
                    actual = BigDecimal("1120"), // consumo 120 == 2 * 60 (no supera el doble)
                    promedioUltimos3Meses = BigDecimal("60"),
                    diasDiferenciaRecibo = 3, // justo en el límite
                    serieEsperada = "1707162103",
                    serieLeida = " 1707162103 ",
                    confianza = ConfianzaLectura.ALTA,
                ),
            ),
        )

        assertTrue(resultado.alertas.isEmpty())
    }

    @Test
    fun `formatearResumenWhatsApp genera texto legible exacto`() {
        val resultado = calcular(
            kwhRecibo = BigDecimal("350.00"),
            totalRecibo = BigDecimal("280"),
            lecturas = listOf(
                LecturaDepa(1, "Depa 1", BigDecimal("1000.0"), BigDecimal("1120.0")),
                LecturaDepa(2, "Depa 2", BigDecimal("2000"), BigDecimal("2095")),
                LecturaDepa(3, "Depa 3", BigDecimal("3000"), BigDecimal("3080")),
            ),
        )

        val esperado = """
            ⚡ Luz — Noviembre 2026
            Recibo: 350 kWh · S/ 280.00

            Depa 1: 120 kWh → S/ 96.00
            Depa 2: 95 kWh → S/ 76.00
            Depa 3: 80 kWh → S/ 64.00
            Casa adelante: 55 kWh → S/ 44.00
        """.trimIndent()

        assertEquals(esperado, formatearResumenWhatsApp("Noviembre 2026", resultado))
    }
}
