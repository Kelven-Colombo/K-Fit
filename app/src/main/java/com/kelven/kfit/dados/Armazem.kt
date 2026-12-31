package com.kelven.kfit.dados

import com.kelven.kfit.dominio.Config
import com.kelven.kfit.dominio.Dados
import com.kelven.kfit.dominio.Descanso
import com.kelven.kfit.dominio.Entrada
import com.kelven.kfit.dominio.EscolhaAnimacao
import com.kelven.kfit.dominio.Perfil
import com.kelven.kfit.dominio.Plano
import com.kelven.kfit.dominio.Sessao
import kotlinx.serialization.json.Json

/** O que fica guardado no celular. A [Loja] só conhece esta interface. */
interface Armazem {
    class Salvo(val dados: Dados, val descanso: Descanso?, val tema: Tema)

    suspend fun carregar(): Salvo
    suspend fun gravarAtiva(ativa: Sessao?)
    suspend fun gravarDescanso(descanso: Descanso?)
    suspend fun gravarAnimacoes(animacoes: Map<String, EscolhaAnimacao>)
    suspend fun gravarVariantes(variantes: Map<String, String>)
    suspend fun gravarConfig(config: Config)
    suspend fun gravarPlano(plano: Plano)
    suspend fun gravarPerfil(perfil: Perfil)
    suspend fun gravarTema(tema: Tema)
    suspend fun concluir(sessao: Sessao)
    suspend fun apagarSessao(id: String)
    suspend fun substituirTudo(dados: Dados)
}

class ArmazemNoCelular(banco: Banco, private val ajustes: Ajustes) : Armazem {
    private val tabelas = banco.tabelas()
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun carregar(): Armazem.Salvo {
        val valores = tabelas.dados().associate { it.chave to it.valor }
        val (config, tema) = ajustes.ler()
        val dados = Dados(
            sessoes = tabelas.sessoes().map(::daLinha),
            ativa = valores[ATIVA]?.let { json.decodeFromString<Sessao>(it) },
            animacoes = valores[ANIMACOES]?.let { json.decodeFromString<Map<String, EscolhaAnimacao>>(it) }.orEmpty(),
            variantes = valores[VARIANTES]?.let { json.decodeFromString<Map<String, String>>(it) }.orEmpty(),
            config = config,
            plano = valores[PLANO]?.let { json.decodeFromString<Plano>(it) },
            perfil = valores[PERFIL]?.let { json.decodeFromString<Perfil>(it) } ?: Perfil(),
        )
        return Armazem.Salvo(dados, valores[DESCANSO]?.let { json.decodeFromString<Descanso>(it) }, tema)
    }

    private suspend inline fun <reified T : Any> gravar(chave: String, valor: T?) {
        if (valor == null) tabelas.apagarDados(listOf(chave)) else tabelas.gravar(LinhaDado(chave, json.encodeToString(valor)))
    }

    override suspend fun gravarAtiva(ativa: Sessao?) = gravar(ATIVA, ativa)
    override suspend fun gravarDescanso(descanso: Descanso?) = gravar(DESCANSO, descanso)
    override suspend fun gravarAnimacoes(animacoes: Map<String, EscolhaAnimacao>) = gravar(ANIMACOES, animacoes)
    override suspend fun gravarVariantes(variantes: Map<String, String>) = gravar(VARIANTES, variantes)
    override suspend fun gravarConfig(config: Config) = ajustes.gravar(config)
    override suspend fun gravarPlano(plano: Plano) = gravar(PLANO, plano)
    override suspend fun gravarPerfil(perfil: Perfil) = gravar(PERFIL, perfil)
    override suspend fun gravarTema(tema: Tema) = ajustes.gravar(tema)
    override suspend fun concluir(sessao: Sessao) = tabelas.concluir(paraLinha(sessao), listOf(ATIVA, DESCANSO))
    override suspend fun apagarSessao(id: String) = tabelas.apagarSessao(id)

    override suspend fun substituirTudo(dados: Dados) {
        val linhas = buildList {
            dados.ativa?.let { add(LinhaDado(ATIVA, json.encodeToString(it))) }
            add(LinhaDado(ANIMACOES, json.encodeToString(dados.animacoes)))
            add(LinhaDado(VARIANTES, json.encodeToString(dados.variantes)))
            dados.plano?.let { add(LinhaDado(PLANO, json.encodeToString(it))) }
            add(LinhaDado(PERFIL, json.encodeToString(dados.perfil)))
        }
        tabelas.substituir(dados.sessoes.map(::paraLinha), linhas)
        ajustes.gravar(dados.config)
    }

    private fun daLinha(l: LinhaSessao) = Sessao(
        id = l.id, treino = l.treino, inicio = l.inicio, fim = l.fim, primeiraSemana = l.primeiraSemana,
        entradas = json.decodeFromString<Map<String, Entrada>>(l.entradas), cardio = l.cardio, obs = l.obs, nomeTreino = l.nomeTreino,
    )

    private fun paraLinha(s: Sessao) = LinhaSessao(
        id = s.id, treino = s.treino, inicio = s.inicio, fim = s.quando, primeiraSemana = s.primeiraSemana,
        cardio = s.cardio, obs = s.obs, entradas = json.encodeToString(s.entradas), nomeTreino = s.nomeTreino,
    )

    private companion object {
        const val ATIVA = "ativa"
        const val DESCANSO = "descanso"
        const val ANIMACOES = "animacoes"
        const val VARIANTES = "variantes"
        const val PLANO = "plano"
        const val PERFIL = "perfil"
    }
}
