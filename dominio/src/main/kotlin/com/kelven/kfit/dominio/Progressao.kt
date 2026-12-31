package com.kelven.kfit.dominio

// Séries, última carga e progressão dupla.

val Entrada.feitas: List<Serie> get() = series.filter { it.feita }

val Sessao.seriesFeitas: Int get() = entradas.values.sumOf { it.feitas.size }

fun ultimaEntrada(sessoes: List<Sessao>, exId: String): Entrada? =
    sessoes.asReversed().firstNotNullOfOrNull { s -> s.entradas[exId]?.takeIf { it.feitas.isNotEmpty() } }

/** A última vez deste exercício. Se ele mudou de repetições para tempo (ou o contrário), o antigo não serve de base. */
fun ultimaEntrada(sessoes: List<Sessao>, ex: Exercicio): Entrada? = ultimaEntrada(sessoes, ex.id)?.takeIf { it.tempo == ex.tempo }

/** Progressão dupla: todas as séries feitas, todas no máximo da faixa. */
fun bateuMaximo(entrada: Entrada?): Boolean =
    entrada != null && entrada.series.all { it.feita && ((if (entrada.tempo) it.carga else it.reps?.toDouble()) ?: 0.0) >= entrada.max }

fun qtdSeries(ex: Exercicio, primeiraSemana: Boolean): Int = if (primeiraSemana) minOf(2, ex.series) else ex.series

/** Séries já preenchidas com o que foi feito da última vez. */
fun novaEntrada(ex: Exercicio, primeiraSemana: Boolean, ultima: Entrada?): Entrada {
    val antes = ultima?.feitas.orEmpty()
    val subir = bateuMaximo(ultima)
    val series = List(qtdSeries(ex, primeiraSemana)) { i ->
        val a = antes.getOrNull(i) ?: antes.lastOrNull()
        if (ex.tempo) Serie(a?.carga ?: ex.min.toDouble(), null, false)
        else Serie(a?.carga, if (subir) ex.min else a?.reps ?: ex.min, false)
    }
    return Entrada(ex.nome, ex.tempo, ex.min, ex.max, series)
}

fun maiorCarga(entrada: Entrada): Double? = entrada.feitas.mapNotNull { it.carga }.maxOrNull()

data class Progresso(val feito: Int, val total: Int) {
    val parte: Float get() = if (total == 0) 0f else feito.toFloat() / total
}

/** Progresso em séries, considerando só o que vale hoje no plano. */
fun progresso(entradas: Map<String, Entrada>, primeiraSemana: Boolean, exercicios: List<Exercicio>) = Progresso(
    feito = exercicios.sumOf { entradas[it.id]?.feitas?.size ?: 0 },
    total = exercicios.sumOf { entradas[it.id]?.series?.size ?: qtdSeries(it, primeiraSemana) },
)

data class Registro(val sessao: Sessao, val entrada: Entrada, val carga: Double?)

fun historicoDe(sessoes: List<Sessao>, exId: String): List<Registro> = sessoes.mapNotNull { s ->
    s.entradas[exId]?.takeIf { it.feitas.isNotEmpty() }?.let { Registro(s, it, maiorCarga(it)) }
}

/** Posição do próximo exercício com série por fazer: primeiro os de baixo, depois volta ao começo. */
fun proximoPendente(lista: List<Exercicio>, atual: Int, entradas: Map<String, Entrada>): Int? {
    val falta = { k: Int -> entradas[lista[k].id]?.series?.all { it.feita } != true }
    return (atual + 1..lista.lastIndex).firstOrNull(falta) ?: (0 until atual).firstOrNull(falta)
}
