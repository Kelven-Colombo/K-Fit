package com.kelven.kfit.dominio

import java.math.RoundingMode
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.roundToLong

// Como números, séries e datas aparecem na tela.

private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")
private val CURTA = DateTimeFormatter.ofPattern("d MMM", PT_BR)
private val LONGA = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", PT_BR)

fun num(n: Double?): String = if (n == null) "–" else NumberFormat.getNumberInstance(PT_BR).apply {
    maximumFractionDigits = 2
    roundingMode = RoundingMode.HALF_UP
}.format(n)

fun textoFaixa(ex: Exercicio): String =
    (if (ex.min == ex.max) "${ex.max}" else "${ex.min}–${ex.max}") + (if (ex.tempo) " s" else "") + (if (ex.cadaLado) " cada lado" else "")

private fun textoCarga(carga: Double?) = if (carga == null) "sem carga" else "${num(carga)} kg"

fun textoSerie(s: Serie, tempo: Boolean): String = if (tempo) "${num(s.carga)} s" else "${textoCarga(s.carga)} × ${s.reps}"

/** "40 kg × 12, 12, 10" ou, se a carga mudou no meio, "40 kg × 12 · 45 kg × 10". */
fun textoSeries(entrada: Entrada): String {
    val feitas = entrada.feitas
    if (entrada.tempo) return feitas.joinToString(", ") { num(it.carga) } + " s"
    val grupos = mutableListOf<Pair<Double?, MutableList<Int?>>>()
    for (s in feitas) {
        if (grupos.isNotEmpty() && grupos.last().first == s.carga) grupos.last().second += s.reps
        else grupos += s.carga to mutableListOf(s.reps)
    }
    return grupos.joinToString(" · ") { (carga, reps) -> "${textoCarga(carga)} × ${reps.joinToString(", ")}" }
}

private fun data(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())

fun dataCurta(ms: Long): String = CURTA.format(data(ms)).replace(".", "")
fun dataLonga(ms: Long): String = LONGA.format(data(ms))

fun textoQtd(n: Int): String = "$n ${if (n == 1) "série" else "séries"}"

fun minutos(sessao: Sessao): Long = maxOf(1, ((sessao.quando - sessao.inicio) / 60_000.0).roundToLong())

/** "1:05". */
fun relogio(segundos: Int): String = "${segundos / 60}:${(segundos % 60).toString().padStart(2, '0')}"

/** Umas quatro marcas redondas (1, 2, 2,5, 5, 10...) que cobrem do menor ao maior valor. */
fun marcasDoEixo(menor: Double, maior: Double): List<Double> {
    val (de, ate) = if (menor == maior) menor - 5 to maior + 5 else menor to maior
    val min = maxOf(0.0, de)
    val bruto = (ate - min) / 3
    val potencia = 10.0.pow(floor(log10(bruto)))
    val passo = listOf(1.0, 2.0, 2.5, 5.0, 10.0).map { it * potencia }.first { it >= bruto * 0.999999 }
    val inicio = floor(min / passo) * passo
    return generateSequence(0) { it + 1 }.map { inicio + it * passo }.takeWhile { it < ate + passo * 0.999 }.map { round(it * 100) / 100 }.toList()
}
