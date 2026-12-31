package com.kelven.kfit.dominio

import kotlinx.serialization.Serializable

// Os nomes dos campos são os do arquivo de backup: não renomear.

/** Em exercício de tempo, `carga` guarda os segundos e `reps` fica nulo. */
@Serializable
data class Serie(val carga: Double?, val reps: Int?, val feita: Boolean)

/** Um exercício dentro de um treino feito, com a faixa que valia no dia. */
@Serializable
data class Entrada(
    val nome: String,
    val tempo: Boolean = false,
    val min: Int = 0,
    val max: Int,
    val series: List<Serie>,
)

/** Um treino. Sem `fim` = ainda em andamento. */
@Serializable
data class Sessao(
    val id: String,
    val treino: String,
    val inicio: Long,
    val fim: Long? = null,
    val primeiraSemana: Boolean = false,
    val entradas: Map<String, Entrada> = emptyMap(),
    val cardio: Boolean = false,
    val obs: String,
    val ultimaSerie: Long? = null,
    /** Nome do treino no dia: o plano pode mudar depois. */
    val nomeTreino: String? = null,
) {
    /** Só faz sentido em treino concluído. */
    val quando: Long get() = fim ?: inicio
}

/** O que o usuário escolheu mostrar num exercício: fotos do banco, foto ou vídeo próprio, ou nada. O `link` é à parte. */
@Serializable
data class EscolhaAnimacao(
    val status: String = CONFIRMADO,
    val banco: String? = null,
    /** Nome do arquivo na pasta de mídia do app. */
    val arquivo: String? = null,
    /** Foto do fim do movimento. Com ela, as duas se alternam como as do banco. */
    val arquivo2: String? = null,
    val link: String? = null,
) {
    val arquivos: List<String> get() = listOfNotNull(arquivo, arquivo2)

    companion object {
        const val CONFIRMADO = "confirmado"
        const val SEM = "sem"

        /** Ainda não conferiu: guarda só o link. */
        const val PADRAO = "padrao"
    }
}

@Serializable
data class Config(
    val descanso: Int = 90,
    val primeiraSemana: Boolean = false,
    val primeiraSemanaDesde: Long? = null,
    val notificar: Boolean = true,
)

@Serializable
data class Descanso(val fim: Long, val total: Int)
