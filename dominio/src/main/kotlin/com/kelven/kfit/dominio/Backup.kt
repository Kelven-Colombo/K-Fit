package com.kelven.kfit.dominio

import java.time.Instant
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

/** Tudo o que o backup leva. Mesmo formato da versão web, mais o plano e o perfil. */
@Serializable
data class Dados(
    val sessoes: List<Sessao>,
    @OptIn(ExperimentalSerializationApi::class) @EncodeDefault val ativa: Sessao? = null,
    val animacoes: Map<String, EscolhaAnimacao>,
    val variantes: Map<String, String>,
    val config: Config,
    /** Só falta em backup antigo, de quando o plano era fixo. */
    val plano: Plano? = null,
    val perfil: Perfil = Perfil(),
)

class BackupInvalido(mensagem: String) : Exception(mensagem)

private const val VERSAO = 1

// "treino" era o nome do app antes de virar K-Fit.
private val APPS = setOf("kfit", "treino")

@OptIn(ExperimentalSerializationApi::class)
private val json = Json {
    encodeDefaults = true
    ignoreUnknownKeys = true
    prettyPrint = true
    prettyPrintIndent = "  "
}

fun ordenar(sessoes: List<Sessao>): List<Sessao> = sessoes.sortedBy { it.quando }

fun montarBackup(dados: Dados, agora: Instant): String {
    val cabeca = mapOf("app" to JsonPrimitive("kfit"), "versao" to JsonPrimitive(VERSAO), "exportadoEm" to JsonPrimitive(agora.toString()))
    return json.encodeToString(JsonObject(cabeca + json.encodeToJsonElement(dados).jsonObject))
}

/**
 * Confere o arquivo inteiro antes de aceitar. Lança [BackupInvalido] com o texto para a tela.
 * Backup sem plano é de quando ele era fixo: vale o `modelo`.
 */
fun lerBackup(texto: String, modelo: Plano): Dados {
    val raiz = try {
        json.parseToJsonElement(texto.removePrefix("\uFEFF"))
    } catch (_: SerializationException) {
        null
    }
    // Texto solto sem aspas passa pelo leitor, mas não é JSON.
    if (raiz == null || (raiz is JsonPrimitive && !raiz.isString && raiz.contentOrNull?.toDoubleOrNull() == null)) {
        throw BackupInvalido("Esse arquivo não é um JSON válido.")
    }
    val app = ((raiz as? JsonObject)?.get("app") as? JsonPrimitive)?.contentOrNull
    val versao = ((raiz as? JsonObject)?.get("versao") as? JsonPrimitive)?.intOrNull
    if (app !in APPS || versao != VERSAO) throw BackupInvalido("Esse arquivo não é um backup deste app.")

    val dados = try {
        json.decodeFromJsonElement<Dados>(raiz)
    } catch (_: IllegalArgumentException) { // inclui SerializationException
        null
    }
    val plano = dados?.plano ?: modelo
    val ok = dados != null && runCatching { validarPlano(plano) { true } }.isSuccess && dados.sessoes.all { it.fim != null } &&
        dados.sessoes.distinctBy { it.id }.size == dados.sessoes.size &&
        (dados.ativa == null || plano.treinoPorId(dados.ativa.treino) != null)
    if (!ok) throw BackupInvalido("O backup está incompleto ou danificado. Nada foi alterado.")
    return dados.copy(sessoes = ordenar(dados.sessoes), plano = plano)
}
