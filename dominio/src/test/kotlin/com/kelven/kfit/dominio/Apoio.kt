package com.kelven.kfit.dominio

import java.io.File
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue

val assets = File(System.getProperty("kfit.assets"))
val plano: Plano by lazy { Plano.ler(File(assets, "plano.json").readText()) }
val catalogo: Catalogo by lazy { Catalogo.ler(File(assets, "exercicios.json").readText()) }

fun s(carga: Number?, reps: Int?, feita: Boolean = true) = Serie(carga?.toDouble(), reps, feita)
fun entrada(vararg series: Serie, tempo: Boolean = false, max: Int = 12) = Entrada("x", tempo, 8, max, series.toList())
fun sessao(vararg entradas: Pair<String, Entrada>, id: String = "1", treino: String = "A", fim: Long? = 5000) =
    Sessao(id, treino, inicio = 0, fim = fim, entradas = mapOf(*entradas), obs = "")

val supino = Exercicio(id = "supino", nome = "Supino", series = 3, min = 8, max = 12)
val prancha = Exercicio(id = "prancha", nome = "Prancha", series = 3, min = 20, max = 30, tempo = true)

inline fun <reified E : Throwable> recusa(trecho: String, crossinline acao: () -> Unit) {
    val erro = assertThrows(E::class.java) { acao() }
    assertTrue("mensagem: ${erro.message}", trecho in erro.message.orEmpty())
}
