package com.kelven.kfit.dominio

import kotlin.math.ceil

// O que muda num treino em andamento e no descanso. O horário sempre vem de fora.

private const val HORA = 3_600_000L
private const val DESCANSO_MAX = 120.0

/** A entrada já aberta ou, na primeira vez, uma preenchida com o último treino. */
fun entradaDe(ativa: Sessao?, ex: Exercicio, sessoes: List<Sessao>): Entrada =
    ativa?.entradas?.get(ex.id)?.takeIf { it.tempo == ex.tempo } ?: novaEntrada(ex, ativa?.primeiraSemana ?: false, ultimaEntrada(sessoes, ex))

fun Sessao.com(ex: Exercicio, entrada: Entrada): Sessao = copy(entradas = entradas + (ex.id to entrada))

private fun Entrada.trocar(regra: (Int, Serie) -> Serie) = copy(series = series.mapIndexed(regra))

/** A carga nova vale também para as próximas séries ainda não feitas. */
fun Entrada.mudarCarga(i: Int, carga: Double?): Entrada =
    trocar { k, s -> if (k == i || (k > i && !s.feita)) s.copy(carga = carga) else s }

fun Entrada.mudarReps(i: Int, reps: Int): Entrada = trocar { k, s -> if (k == i) s.copy(reps = reps) else s }

fun Entrada.marcar(i: Int, feita: Boolean): Entrada = trocar { k, s -> if (k == i) s.copy(feita = feita) else s }

/** Aceitou "sobe o peso": carga nova e reps de volta ao mínimo no que falta fazer. */
fun Entrada.subirCarga(carga: Double): Entrada =
    trocar { _, s -> if (s.feita) s else s.copy(carga = carga, reps = if (tempo) null else min) }

/**
 * Treino pronto para o histórico, só com o que foi feito. Sem nenhuma série, não conclui.
 * Esqueceu de concluir e voltou mais de 3 h depois? Vale o horário da última série.
 */
fun concluir(ativa: Sessao, agora: Long): Sessao? {
    val ultima = ativa.ultimaSerie
    return ativa.copy(
        entradas = ativa.entradas.filterValues { it.feitas.isNotEmpty() },
        obs = ativa.obs.trim(),
        fim = if (ultima != null && agora - ultima > 3 * HORA) ultima else agora,
    ).takeIf { it.seriesFeitas > 0 }
}

fun novoDescanso(segundos: Int, agora: Long) = Descanso(agora + segundos * 1000L, segundos)

/** Os botões −15 e +15: nunca passa de 120 s. */
fun Descanso.ajustar(segundos: Int, agora: Long): Descanso {
    val resta = ((fim - agora) / 1000.0 + segundos).coerceIn(1.0, DESCANSO_MAX)
    return Descanso(agora + (resta * 1000).toLong(), maxOf(total, ceil(resta).toInt()))
}

/** O que mostrar no exercício e se o usuário já conferiu. O arquivo próprio ganha das fotos do banco. */
data class Animacao(val banco: String?, val confirmada: Boolean, val arquivo: String? = null, val link: String? = null, val arquivo2: String? = null) {
    val tem: Boolean get() = banco != null || arquivo != null
}

fun animacaoDe(ex: Exercicio, escolhas: Map<String, EscolhaAnimacao>): Animacao {
    val a = escolhas[ex.id]
    val link = a?.link ?: ex.link
    if (a?.arquivo != null) return Animacao(null, true, a.arquivo, link, a.arquivo2)
    if (a?.status == EscolhaAnimacao.SEM) return Animacao(null, true, link = link)
    val decidiu = a != null && a.status != EscolhaAnimacao.PADRAO
    return Animacao(a?.banco ?: ex.banco, decidiu || ex.banco == null, link = link)
}
