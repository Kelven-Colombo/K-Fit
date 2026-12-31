package com.kelven.kfit.dominio

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true }

/** Treinos, exercícios e regras. O plano.json é o modelo que vem no app; cada pessoa muda o seu na tela. */
@Serializable
data class Plano(val treinos: List<Treino> = emptyList(), val regras: List<Regra> = emptyList()) {
    fun treinoPorId(id: String?): Treino? = treinos.find { it.id == id }
    fun outrosTreinos(id: String): List<Treino> = treinos.filter { it.id != id && it.exercicios.isNotEmpty() }

    /** A, B, A, B... sempre a partir do último treino concluído, não do dia da semana. Pula treino vazio. */
    fun proximoTreino(sessoes: List<Sessao>): Treino? {
        val i = treinos.indexOfFirst { it.id == sessoes.lastOrNull()?.treino }
        val ordem = treinos.drop(i + 1) + treinos.take(i + 1)
        return ordem.find { it.exercicios.isNotEmpty() } ?: ordem.firstOrNull()
    }

    companion object {
        fun ler(texto: String): Plano = json.decodeFromString(texto)
    }
}

@Serializable
data class Treino(val id: String, val nome: String, val cardio: String = "", val exercicios: List<ItemPlano> = emptyList()) {
    fun resolver(variantes: Map<String, String>): List<Exercicio> = exercicios.map { it.resolver(variantes) }
}

@Serializable
data class Regra(val titulo: String, val texto: String, val nivel: String? = null) {
    companion object {
        const val ATENCAO = "atencao"
        const val PARAR = "parar"
    }
}

/** Um exercício como está escrito no plano. Numa alternativa, o que falta vem do principal. */
@Serializable
data class ItemPlano(
    val id: String? = null,
    val nome: String? = null,
    val tambem: String? = null,
    val series: Int? = null,
    val reps: List<Int>? = null,
    val tipo: String? = null,
    val segundos: List<Int>? = null,
    val cadaLado: Boolean? = null,
    val passo: Double? = null,
    val dica: String? = null,
    val banco: String? = null,
    val avisoAnimacao: String? = null,
    val link: String? = null,
    val alternativas: List<ItemPlano> = emptyList(),
) {
    val faixa: List<Int>? get() = if (tipo == TEMPO) segundos else reps

    /** Este item com os campos de `alt` por cima. */
    fun com(alt: ItemPlano) = ItemPlano(
        id = alt.id,
        nome = alt.nome ?: nome,
        tambem = alt.tambem, // não herda: seria o apelido do outro aparelho
        series = alt.series ?: series,
        reps = alt.reps ?: reps,
        tipo = alt.tipo ?: tipo,
        segundos = alt.segundos ?: segundos,
        cadaLado = alt.cadaLado ?: cadaLado,
        passo = alt.passo ?: passo,
        dica = alt.dica ?: dica,
        banco = alt.banco, // não herda: seria a foto do outro aparelho
        avisoAnimacao = alt.avisoAnimacao,
        link = alt.link,
    )

    /** Exercício que vale para esta posição do plano, já com a alternativa escolhida. */
    fun resolver(variantes: Map<String, String>): Exercicio {
        val e = alternativas.find { it.id == variantes[id] }?.let(::com) ?: this
        val (min, max) = e.faixa!!
        return Exercicio(
            id = e.id!!, slotId = id!!, nome = e.nome!!, tambem = e.tambem, series = e.series!!, min = min, max = max,
            tempo = e.tipo == TEMPO, cadaLado = e.cadaLado == true, passo = e.passo ?: 2.5, dica = e.dica.orEmpty(),
            banco = e.banco, avisoAnimacao = e.avisoAnimacao, link = e.link,
        )
    }

    companion object {
        const val TEMPO = "tempo"
    }
}

/** Exercício pronto para usar. `slotId` é a posição no plano; `id` liga ao histórico. */
data class Exercicio(
    val id: String,
    val slotId: String = id,
    val nome: String,
    val tambem: String? = null,
    val series: Int,
    val min: Int,
    val max: Int,
    val tempo: Boolean = false,
    val cadaLado: Boolean = false,
    val passo: Double = 2.5,
    val dica: String = "",
    val banco: String? = null,
    val avisoAnimacao: String? = null,
    val link: String? = null,
)

/**
 * Confere um plano antes de aceitar. O mesmo exercício pode estar em dois treinos (o histórico é um só),
 * mas não duas vezes no mesmo. Devolve os ids de fotos usados.
 */
fun validarPlano(plano: Plano, existeBanco: (String) -> Boolean): Set<String> {
    val bancos = mutableSetOf<String>()
    require(plano.treinos.distinctBy { it.id }.size == plano.treinos.size) { "Há dois treinos com o mesmo \"id\"." }
    val ids = mutableSetOf<Pair<String, String>>()
    for (t in plano.treinos) for (item in t.exercicios) for (x in listOf(item) + item.alternativas.map(item::com)) {
        val onde = "${t.nome}, \"${x.nome}\""
        val faixa = x.faixa
        require(!x.nome.isNullOrBlank()) { "$onde: falta o \"nome\"." }
        require(!x.id.isNullOrEmpty() && ids.add(t.id to x.id)) { "$onde: \"id\" faltando ou repetido (${x.id})." }
        require((x.series ?: 0) in 1..MAX_SERIES) { "$onde: \"series\" precisa ser um número." }
        require(faixa != null && faixa.size == 2 && faixa[0] in 1..faixa[1]) {
            "$onde: use \"reps\": [mínimo, máximo] (ou \"segundos\" quando \"tipo\" for \"tempo\")."
        }
        x.banco?.let {
            require(existeBanco(it)) { "$onde: não existe \"$it\" em assets/banco." }
            bancos += it
        }
    }
    return bancos
}
