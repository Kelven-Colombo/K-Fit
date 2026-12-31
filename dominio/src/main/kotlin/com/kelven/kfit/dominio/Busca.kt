package com.kelven.kfit.dominio

import java.text.Normalizer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Um exercício do Free Exercise DB (nome em inglês). */
@Serializable
data class ItemBanco(val id: String, val nome: String, val musculo: String, val equip: String) {
    val descricao: String get() = listOfNotNull(MUSCULOS[musculo], EQUIPAMENTOS[equip]).joinToString(", ")
}

internal val VAZIAS = setOf("de", "do", "da", "no", "na", "com", "o", "a", "em", "para", "e", "reto", "reta", "ou")

private val ACENTOS = Regex("[\\u0300-\\u036f]")
private val SEPARADORES = Regex("[^a-z0-9]+")
/** Minúsculas, sem acento nem pontuação: para comparar nomes. */
internal fun simples(t: String) = Normalizer.normalize(t.lowercase(), Normalizer.Form.NFD).replace(ACENTOS, "").replace(SEPARADORES, " ").trim()

private val OES = Regex("oes\\b")
private val AIS = Regex("ais\\b")

// Depois das regex acima: usa simples() ao carregar.
private val FRASES = TERMOS.entries.sortedByDescending { it.key.length }.map { (frase, ingles) -> Regex(" $frase(s|es)? ") to simples(ingles).split(" ") }

private fun traduzir(texto: String): List<String> {
    // plurais: flexões -> flexao, abdominais -> abdominal
    var resto = " ${simples(texto).replace(OES, "ao").replace(AIS, "al")} "
    val palavras = linkedSetOf<String>()
    for ((frase, ingles) in FRASES) {
        if (frase.containsMatchIn(resto)) {
            resto = frase.replaceFirst(resto, " ")
            palavras += ingles
        }
    }
    palavras += resto.split(" ").filter { it.isNotEmpty() && it !in VAZIAS }
    return palavras.toList()
}

/** Busca no banco de fotos aceitando termos de academia em português. */
class Busca(banco: List<ItemBanco>, private val nomesPt: Map<String, List<String>> = emptyMap()) {
    private class Indexado(val item: ItemBanco, pt: List<String>) {
        val pt = pt.joinToString("") { " " + simples(it) }
        val nome = " " + simples(item.nome)
        val junto = nome.replace(" ", "")
        val extra = " " + simples("${MUSCULOS[item.musculo].orEmpty()} ${EQUIPAMENTOS[item.equip].orEmpty()}")
    }

    private val indice = banco.map { Indexado(it, nomesPt[it.id].orEmpty()) }
    private val porId = banco.associateBy { it.id }

    fun nomePt(item: ItemBanco): String? = nomesPt[item.id]?.first()

    fun buscar(texto: String, bancoAtual: String? = null): List<ItemBanco> {
        val palavras = traduzir(texto)
        if (palavras.isEmpty()) return sugerir(porId[bancoAtual])
        // Primeiro as fotos com esse nome em português; depois a busca traduzida.
        val daqui = simples(texto).split(" ").filter { it.isNotEmpty() && it !in VAZIAS }
        val emPt = if (daqui.isEmpty()) emptyList() else indice.filter { e -> daqui.all { " $it" in e.pt } }.map { it.item }
        return (emPt + procurar(palavras)).distinct()
    }

    /** Sem texto: sugere o mesmo músculo, começando pelo mesmo tipo de equipamento. */
    private fun sugerir(ref: ItemBanco?): List<ItemBanco> {
        val todos = indice.map { it.item }
        if (ref == null) return todos
        return todos.filter { it.musculo == ref.musculo && it.id != ref.id }.sortedWith(compareByDescending<ItemBanco> { it.equip == ref.equip }.thenByDescending { it.id in nomesPt })
    }

    private fun procurar(palavras: List<String>): List<ItemBanco> {
        data class Nota(val item: ItemBanco, val achou: Int, val pontos: Int)
        val notas = indice.map { e ->
            val noNome = palavras.map { " $it" in e.nome || (it.length > 3 && it in e.junto) }
            Nota(e.item, palavras.indices.count { noNome[it] || " ${palavras[it]}" in e.extra }, noNome.count { it })
        }
        val melhor = notas.maxOfOrNull { it.achou } ?: 0
        if (melhor == 0) return emptyList()
        return notas.filter { it.achou == melhor }.sortedWith(compareByDescending<Nota> { it.pontos }.thenBy { it.item.nome.length }).map { it.item }
    }

    companion object {
        fun ler(texto: String, nomesPt: Map<String, List<String>> = emptyMap()) = Busca(Json.decodeFromString<List<ItemBanco>>(texto), nomesPt)
    }
}
