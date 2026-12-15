/**
 * ARCHIVO: PeriodFormatters.kt (Capa: ui/common/)
 *
 * ¿Para qué sirve?
 * Reúne utilidades puras para mostrar fechas, nombres de meses en español, montos en soles
 * y kWh de forma consistente en todas las pantallas (Periodos, Lecturas, Resumen e Historial).
 *
 * ¿Por qué usar una lista explícita de meses en español?
 * Para garantizar que siempre aparezcan capitalizados y en español ("Diciembre 2026"),
 * incluso si el teléfono del usuario está configurado en inglés.
 */
package com.kev.sealdepas.ui.common

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val spanishMonths = listOf(
    "Enero",
    "Febrero",
    "Marzo",
    "Abril",
    "Mayo",
    "Junio",
    "Julio",
    "Agosto",
    "Septiembre",
    "Octubre",
    "Noviembre",
    "Diciembre",
)

private val shortDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** Devuelve el nombre legible del periodo, por ejemplo "Diciembre 2026". */
fun formatPeriodTitle(year: Int, month: Int): String {
    val monthName = spanishMonths.getOrElse(month - 1) { "Mes $month" }
    return "$monthName $year"
}

/** Formatea una fecha local como `dd/MM/yyyy`. */
fun formatShortDate(date: LocalDate): String = date.format(shortDateFormatter)

/** Formatea kWh eliminando ceros decimales sobrantes (ej. `350.00` -> `"350"`). */
fun formatKwhDisplay(value: BigDecimal): String =
    if (value.compareTo(BigDecimal.ZERO) == 0) {
        "0"
    } else {
        value.stripTrailingZeros().toPlainString()
    }

/** Formatea un monto en soles siempre con 2 decimales (ej. `280` -> `"280.00"`). */
fun formatSolesDisplay(value: BigDecimal): String =
    value.setScale(2, RoundingMode.HALF_UP).toPlainString()

/** Calcula el costo unitario aproximado por kWh (`total / kWh`) a 2 decimales. */
fun formatUnitRatePerKwh(total: BigDecimal, kwh: BigDecimal): String? {
    if (kwh <= BigDecimal.ZERO) return null
    val rate = total.divide(kwh, 2, RoundingMode.HALF_UP)
    return "S/ ${rate.toPlainString()}/kWh"
}
