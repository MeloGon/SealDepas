package com.kev.sealdepas.domain

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

enum class ConfianzaLectura {
    ALTA,
    MEDIA,
    BAJA,
}

enum class NivelAlerta {
    ERROR,
    ADVERTENCIA,
    AVISO,
}

enum class TipoAlerta {
    LECTURA_MENOR_A_ANTERIOR,
    SUMA_CONSUMOS_EXCEDE_RECIBO,
    FECHA_LEJANA_DEL_RECIBO,
    CONSUMO_ANOMALO,
    SERIE_NO_COINCIDE,
    CONFIANZA_BAJA_O_MEDIA,
}

data class Alerta(
    val tipo: TipoAlerta,
    val nivel: NivelAlerta,
    val mensaje: String,
    val depaId: Int? = null,
)

data class LecturaDepa(
    val depaId: Int,
    val nombre: String,
    val anterior: BigDecimal,
    val actual: BigDecimal,
    val promedioUltimos3Meses: BigDecimal? = null,
    val diasDiferenciaRecibo: Int? = null,
    val serieEsperada: String? = null,
    val serieLeida: String? = null,
    val confianza: ConfianzaLectura? = null,
)

data class ResultadoDepa(
    val depaId: Int,
    val nombre: String,
    val consumo: BigDecimal,
    val porcentaje: BigDecimal,
    val pago: BigDecimal,
)

data class ResultadoCalculo(
    val kwhRecibo: BigDecimal,
    val totalRecibo: BigDecimal,
    val depas: List<ResultadoDepa>,
    val consumoCasa: BigDecimal,
    val porcentajeCasa: BigDecimal,
    val pagoCasa: BigDecimal,
    val alertas: List<Alerta>,
) {
    val tieneErrores: Boolean
        get() = alertas.any { it.nivel == NivelAlerta.ERROR }
}

private const val MAX_DIAS_DIFERENCIA_RECIBO = 3
private val FACTOR_CONSUMO_ANOMALO = BigDecimal("2")

fun calcular(
    kwhRecibo: BigDecimal,
    totalRecibo: BigDecimal,
    lecturas: List<LecturaDepa>,
): ResultadoCalculo {
    require(kwhRecibo > BigDecimal.ZERO) { "Los kWh del recibo deben ser mayores a 0" }
    require(totalRecibo >= BigDecimal.ZERO) { "El total del recibo no puede ser negativo" }

    val totalNormalizado = totalRecibo.setScale(2, RoundingMode.HALF_UP)
    val alertas = mutableListOf<Alerta>()

    val depas = lecturas.map { lectura ->
        val consumo = lectura.actual - lectura.anterior
        if (consumo < BigDecimal.ZERO) {
            alertas += Alerta(
                tipo = TipoAlerta.LECTURA_MENOR_A_ANTERIOR,
                nivel = NivelAlerta.ERROR,
                mensaje = "${lectura.nombre}: lectura actual (${formatearKwh(lectura.actual)}) menor a la anterior (${formatearKwh(lectura.anterior)}). Revisa si hubo cambio de medidor.",
                depaId = lectura.depaId,
            )
        }

        if (lectura.diasDiferenciaRecibo != null && abs(lectura.diasDiferenciaRecibo) > MAX_DIAS_DIFERENCIA_RECIBO) {
            alertas += Alerta(
                tipo = TipoAlerta.FECHA_LEJANA_DEL_RECIBO,
                nivel = NivelAlerta.AVISO,
                mensaje = "${lectura.nombre}: lectura tomada a ${abs(lectura.diasDiferenciaRecibo)} días de la fecha del recibo.",
                depaId = lectura.depaId,
            )
        }

        if (
            lectura.promedioUltimos3Meses != null &&
            lectura.promedioUltimos3Meses > BigDecimal.ZERO &&
            consumo > lectura.promedioUltimos3Meses * FACTOR_CONSUMO_ANOMALO
        ) {
            alertas += Alerta(
                tipo = TipoAlerta.CONSUMO_ANOMALO,
                nivel = NivelAlerta.AVISO,
                mensaje = "${lectura.nombre}: consumo (${formatearKwh(consumo)} kWh) supera el doble del promedio (${formatearKwh(lectura.promedioUltimos3Meses)} kWh).",
                depaId = lectura.depaId,
            )
        }

        val serieEsperada = lectura.serieEsperada?.trim().orEmpty()
        val serieLeida = lectura.serieLeida?.trim().orEmpty()
        if (
            serieEsperada.isNotEmpty() &&
            serieLeida.isNotEmpty() &&
            !serieEsperada.equals(serieLeida, ignoreCase = true)
        ) {
            alertas += Alerta(
                tipo = TipoAlerta.SERIE_NO_COINCIDE,
                nivel = NivelAlerta.ADVERTENCIA,
                mensaje = "${lectura.nombre}: la serie leída ($serieLeida) no coincide con el medidor registrado ($serieEsperada).",
                depaId = lectura.depaId,
            )
        }

        if (lectura.confianza == ConfianzaLectura.MEDIA || lectura.confianza == ConfianzaLectura.BAJA) {
            val nivelTexto = if (lectura.confianza == ConfianzaLectura.MEDIA) "media" else "baja"
            alertas += Alerta(
                tipo = TipoAlerta.CONFIANZA_BAJA_O_MEDIA,
                nivel = NivelAlerta.AVISO,
                mensaje = "${lectura.nombre}: confianza $nivelTexto al leer la foto; confirma mirando el medidor.",
                depaId = lectura.depaId,
            )
        }

        val porcentaje = consumo.divide(kwhRecibo, 6, RoundingMode.HALF_UP)
        val pago = (totalNormalizado * consumo).divide(kwhRecibo, 2, RoundingMode.HALF_UP)

        ResultadoDepa(
            depaId = lectura.depaId,
            nombre = lectura.nombre,
            consumo = consumo,
            porcentaje = porcentaje,
            pago = pago,
        )
    }

    val sumaConsumos = depas.fold(BigDecimal.ZERO) { acc, depa -> acc + depa.consumo }
    if (sumaConsumos > kwhRecibo) {
        alertas += Alerta(
            tipo = TipoAlerta.SUMA_CONSUMOS_EXCEDE_RECIBO,
            nivel = NivelAlerta.ADVERTENCIA,
            mensaje = "La suma de consumos (${formatearKwh(sumaConsumos)} kWh) supera los kWh del recibo (${formatearKwh(kwhRecibo)} kWh).",
        )
    }

    val consumoCasa = kwhRecibo - sumaConsumos
    val porcentajeCasa = consumoCasa.divide(kwhRecibo, 6, RoundingMode.HALF_UP)
    val sumaPagosDepas = depas.fold(BigDecimal.ZERO) { acc, depa -> acc + depa.pago }
    val pagoCasa = (totalNormalizado - sumaPagosDepas).setScale(2, RoundingMode.HALF_UP)

    return ResultadoCalculo(
        kwhRecibo = kwhRecibo,
        totalRecibo = totalNormalizado,
        depas = depas,
        consumoCasa = consumoCasa,
        porcentajeCasa = porcentajeCasa,
        pagoCasa = pagoCasa,
        alertas = alertas,
    )
}

fun formatearResumenWhatsApp(
    etiquetaPeriodo: String,
    resultado: ResultadoCalculo,
): String = buildString {
    appendLine("⚡ Luz — $etiquetaPeriodo")
    appendLine("Recibo: ${formatearKwh(resultado.kwhRecibo)} kWh · S/ ${formatearSoles(resultado.totalRecibo)}")
    appendLine()
    resultado.depas.forEach { depa ->
        appendLine("${depa.nombre}: ${formatearKwh(depa.consumo)} kWh → S/ ${formatearSoles(depa.pago)}")
    }
    append("Casa adelante: ${formatearKwh(resultado.consumoCasa)} kWh → S/ ${formatearSoles(resultado.pagoCasa)}")
}

internal fun formatearKwh(valor: BigDecimal): String =
    if (valor.compareTo(BigDecimal.ZERO) == 0) {
        "0"
    } else {
        valor.stripTrailingZeros().toPlainString()
    }

internal fun formatearSoles(valor: BigDecimal): String =
    valor.setScale(2, RoundingMode.HALF_UP).toPlainString()
