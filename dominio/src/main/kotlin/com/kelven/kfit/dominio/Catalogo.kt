package com.kelven.kfit.dominio

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Um exercício com o nome usado nas academias daqui. Sem `banco` = não há foto que mostre esse aparelho. */
@Serializable
data class ItemCatalogo(
    val id: String,
    val nome: String,
    val outros: List<String> = emptyList(),
    val musculo: String,
    val equip: String,
    val banco: String? = null,
    val reps: List<Int>? = null,
    val segundos: List<Int>? = null,
    val passo: Double? = null,
    val cadaLado: Boolean = false,
    val dica: String = "",
) {
    fun paraPlano() = ItemPlano(
        id = id, nome = nome, tambem = outros.firstOrNull(), series = 3, reps = reps, segundos = segundos, tipo = if (segundos != null) ItemPlano.TEMPO else null,
        cadaLado = cadaLado.takeIf { it }, passo = passo ?: if (segundos != null) 5.0 else 2.5, dica = dica, banco = banco,
    )
}

/** Exercícios para montar treino, em português (assets/exercicios.json). */
class Catalogo(val itens: List<ItemCatalogo>) {
    private class Indexado(val item: ItemCatalogo) {
        val nomes = (listOf(item.nome) + item.outros).map(::simples)
        val tudo = " " + (nomes + simples(item.musculo) + simples(item.equip)).joinToString(" ")
    }

    private val indice = itens.map(::Indexado)
    private val porNome: Map<String, ItemCatalogo> = buildMap {
        for (e in indice) put(e.nomes.first(), e.item)
        for (e in indice) for (n in e.nomes) putIfAbsent(n, e.item)
    }

    val musculos: List<String> = itens.map { it.musculo }.distinct()

    /** Nomes em português das fotos do banco, que é em inglês. */
    val nomesDasFotos: Map<String, List<String>> = itens.filter { it.banco != null }.groupBy({ it.banco!! }, { it }).mapValues { (_, l) -> l.flatMap { listOf(it.nome) + it.outros } }

    /** Só nome igual (ou apelido igual): na dúvida, melhor sem foto do que com a foto errada. */
    fun comNome(nome: String): ItemCatalogo? = porNome[simples(nome)]

    fun buscar(texto: String, musculo: String? = null): List<ItemCatalogo> {
        val busca = simples(texto)
        val palavras = busca.split(" ").filter { it.isNotEmpty() && it !in VAZIAS }
        return indice.filter { e -> (musculo == null || e.item.musculo == musculo) && palavras.all { " $it" in e.tudo } }
            .sortedBy { e -> if (busca.isEmpty()) 0 else if (busca in e.nomes) 0 else if (e.nomes.any { it.startsWith(busca) }) 1 else 2 }
            .map { it.item }
    }

    companion object {
        fun ler(texto: String) = Catalogo(Json.decodeFromString<List<ItemCatalogo>>(texto))
    }
}
