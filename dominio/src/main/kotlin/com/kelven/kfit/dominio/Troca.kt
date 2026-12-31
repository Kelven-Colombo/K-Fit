package com.kelven.kfit.dominio

import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlin.math.roundToInt

// Treinos que saem e entram: arquivo compartilhado entre pessoas e resposta de uma IA.

const val APP_TREINO = "kfit-treino"

/** O que chega de fora: só treinos e o que mostrar em cada exercício. Nunca leva histórico, regras nem perfil. */
@Serializable
data class TreinosDeFora(val treinos: List<Treino>, val animacoes: Map<String, EscolhaAnimacao> = emptyMap())

sealed interface Importado {
    data class Backup(val dados: Dados) : Importado
    data class Treinos(val treinos: TreinosDeFora) : Importado
}

class ImportacaoInvalida(mensagem: String) : Exception(mensagem)

@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    allowTrailingComma = true
    prettyPrint = true
    prettyPrintIndent = "  "
}

fun montarCompartilhado(treinos: List<Treino>, animacoes: Map<String, EscolhaAnimacao>): String {
    val ids = treinos.flatMap { t -> t.exercicios.flatMap { x -> listOf(x.id) + x.alternativas.map { it.id } } }.toSet()
    val cabeca = mapOf("app" to JsonPrimitive(APP_TREINO), "versao" to JsonPrimitive(1))
    return json.encodeToString(JsonObject(cabeca + json.encodeToJsonElement(TreinosDeFora(treinos, animacoes.filterKeys { it in ids })).jsonObject))
}

/** Aceita backup, treino compartilhado e resposta de IA, inclusive com conversa em volta do JSON. */
fun lerImportado(texto: String, modelo: Plano, catalogo: Catalogo): Importado {
    val raiz = acharJson(texto)
    val app = (raiz["app"] as? JsonPrimitive)?.contentOrNull
    return when {
        app == APP_TREINO -> Importado.Treinos(lerCompartilhado(raiz))
        app != null || "sessoes" in raiz -> try {
            Importado.Backup(lerBackup(texto, modelo))
        } catch (e: BackupInvalido) {
            throw ImportacaoInvalida(e.message.orEmpty())
        }
        else -> Importado.Treinos(TreinosDeFora(lerRespostaDaIA(raiz, catalogo)))
    }
}

private fun recusar(mensagem: String): Nothing = throw ImportacaoInvalida(mensagem)

private fun acharJson(texto: String): JsonObject {
    val de = texto.indexOf('{')
    val ate = texto.lastIndexOf('}')
    if (de < 0 || ate < de) recusar("Não achei um treino nesse texto. Copie a resposta inteira.")
    val miolo = texto.substring(de, ate + 1)
    // Aspas curvas aparecem quando o texto passa por um editor ou mensageiro. Só troca se do jeito que veio não servir.
    val lidos = listOf(miolo, miolo.replace(Regex("[\u201C\u201D]"), "\"")).mapNotNull {
        try {
            json.parseToJsonElement(it) as? JsonObject
        } catch (_: SerializationException) {
            null
        }
    }
    (lidos.find { r -> r.keys.any { it in setOf("app", "sessoes", "treinos") } } ?: lidos.firstOrNull())?.let { return it }
    recusar("O texto está incompleto ou fora do formato. Copie a resposta inteira, do primeiro { ao último }.")
}

private fun lerCompartilhado(raiz: JsonObject): TreinosDeFora {
    val lido = try {
        json.decodeFromJsonElement(TreinosDeFora.serializer(), raiz)
    } catch (_: IllegalArgumentException) {
        recusar("Esse arquivo de treino está danificado.")
    }
    conferir(lido.treinos)
    return lido.copy(animacoes = lido.animacoes.mapValues { (_, a) -> a.copy(link = a.link?.let(::acharLink)) })
}

private fun conferir(treinos: List<Treino>) {
    if (treinos.isEmpty() || treinos.all { it.exercicios.isEmpty() }) recusar("Não veio nenhum exercício.")
    if (treinos.size > MAX_TREINOS) recusar("São ${treinos.size} treinos, e o limite do app é $MAX_TREINOS.")
    try {
        validarPlano(Plano(treinos)) { true }
    } catch (e: IllegalArgumentException) {
        recusar(e.message.orEmpty())
    }
}

/** Primeiro link https do texto: o TikTok e o YouTube compartilham o link com uma frase junto. */
fun acharLink(texto: String): String? = LINK.find(texto)?.value?.trimEnd('.', ',', ')', ']', '"', '\'')

private val LINK = Regex("https://[^\\s<>\"]+", RegexOption.IGNORE_CASE)

// ---------- Resposta da IA: o formato é simples e a leitura perdoa variações ----------

private fun JsonObject.texto(vararg nomes: String): String? =
    nomes.firstNotNullOfOrNull { (this[it] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotEmpty) }

private fun numeros(e: JsonElement?): List<Int> = when (e) {
    is JsonPrimitive -> e.doubleOrNull?.let { listOf(it.roundToInt()) } ?: Regex("\\d+").findAll(e.contentOrNull.orEmpty()).map { it.value.toIntOrNull() ?: 0 }.toList()
    is JsonArray -> e.flatMap(::numeros)
    else -> emptyList()
}

private fun JsonObject.lista(vararg nomes: String): List<JsonObject> =
    nomes.firstNotNullOfOrNull { this[it] as? JsonArray }?.filterIsInstance<JsonObject>().orEmpty()

private fun lerRespostaDaIA(raiz: JsonObject, catalogo: Catalogo): List<Treino> {
    val treinos = raiz.lista("treinos").mapIndexed { i, t ->
        val nome = (t.texto("nome") ?: "Treino ${'A' + i % 26}").take(40)
        var treino = Treino(('A' + i % 26).toString() + if (i >= 26) "$i" else "", nome, t.texto("cardio").orEmpty().take(80))
        for (x in t.lista("exercicios", "exercícios")) {
            val principal = lerExercicio(x, nome, catalogo)
            // Repetido no mesmo treino não acrescenta nada: fica o primeiro.
            treino = treino.comExercicio(principal) ?: continue
            for (a in x.lista("alternativas")) treino = treino.comAlternativa(treino.exercicios.lastIndex, lerExercicio(a, nome, catalogo, principal)) ?: treino
        }
        treino
    }
    conferir(treinos)
    return treinos
}

private fun lerExercicio(x: JsonObject, treino: String, catalogo: Catalogo, principal: ItemPlano? = null): ItemPlano {
    val nome = x.texto("nome") ?: recusar("No $treino há um exercício sem nome.")
    val base = catalogo.comNome(nome)?.paraPlano()
    val segundos = numeros(x["segundos"])
    val reps = numeros(x["reps"] ?: x["repeticoes"] ?: x["repetições"])
    val tempo = segundos.isNotEmpty() || (reps.isEmpty() && (base ?: principal)?.tipo == ItemPlano.TEMPO)
    val faixa = (if (tempo) segundos else reps).ifEmpty { base?.faixa ?: principal?.faixa ?: recusar("Faltam as repetições de \"$nome\", no $treino.") }
    val limite = if (tempo) MAX_SEGUNDOS else MAX_REPS
    val (min, max) = faixa.first().coerceIn(1, limite) to faixa.last().coerceIn(1, limite)
    return ItemPlano(
        id = base?.id ?: apelido(nome), nome = nome.take(80), tambem = base?.tambem?.takeIf { simples(it) != simples(nome) },
        series = (numeros(x["series"] ?: x["séries"]).firstOrNull() ?: principal?.series ?: 3).coerceIn(1, MAX_SERIES),
        tipo = ItemPlano.TEMPO.takeIf { tempo },
        reps = listOf(minOf(min, max), maxOf(min, max)).takeIf { !tempo }, segundos = listOf(minOf(min, max), maxOf(min, max)).takeIf { tempo },
        cadaLado = ((x["cadaLado"] as? JsonPrimitive)?.booleanOrNull ?: base?.cadaLado)?.takeIf { it },
        passo = if (tempo) 5.0 else base?.passo ?: 2.5, dica = (x.texto("dica") ?: base?.dica).orEmpty().take(200), banco = base?.banco,
    )
}

/** O pedido para colar na IA. As respostas do perfil só entram se a pessoa quiser. */
fun pedidoParaIA(perfil: Perfil?, catalogo: Catalogo): String = buildString {
    appendLine("Monte um treino de musculação para mim, em português do Brasil.")
    appendLine()
    if (perfil != null && !perfil.vazio) {
        appendLine("Sobre mim:")
        perfil.objetivo?.let { appendLine("- Objetivo: ${it.nome}") }
        perfil.experiencia?.let { appendLine("- Experiência: ${it.nome}") }
        perfil.idade?.let { appendLine("- Idade: ${it.nome} anos") }
        perfil.dias?.let { appendLine("- Dias por semana: $it") }
        perfil.local?.let { appendLine("- Onde treino: ${it.nome}") }
        if (perfil.cuidados.isNotEmpty()) appendLine("- Cuidados: ${perfil.cuidados.joinToString { it.nome }}")
        appendLine()
    } else {
        appendLine("Antes de montar, pergunte meu objetivo, experiência, quantos dias por semana, onde treino e se tenho dor ou problema de saúde.")
        appendLine()
    }
    appendLine("Responda o treino final só com um JSON neste formato, sem comentários dentro dele:")
    appendLine(
        """
        {
          "treinos": [
            {
              "nome": "Treino A",
              "cardio": "Bike leve 10 min",
              "exercicios": [
                { "nome": "Leg press horizontal", "series": 3, "reps": [10, 12], "dica": "Lombar encostada.",
                  "alternativas": [ { "nome": "Cadeira extensora", "reps": [12, 15] } ] },
                { "nome": "Prancha", "series": 3, "segundos": [20, 30] }
              ]
            }
          ]
        }
        """.trimIndent(),
    )
    appendLine()
    appendLine("Regras do formato:")
    appendLine("- No máximo $MAX_TREINOS treinos. Eles são feitos em sequência, um por dia de treino.")
    appendLine("- \"reps\" ou \"segundos\" é sempre [mínimo, máximo]. Use \"segundos\" só em exercício por tempo.")
    appendLine("- \"cadaLado\": true quando for um lado de cada vez. \"cardio\", \"dica\" e \"alternativas\" são opcionais.")
    appendLine("- \"dica\" é uma frase curta de execução. Não coloque links nem cargas em kg.")
    appendLine("- Sempre que der, use exatamente estes nomes, para o app achar as fotos:")
    append(catalogo.itens.joinToString("; ") { it.nome })
    append(".")
}
