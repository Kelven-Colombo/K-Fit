package com.kelven.kfit.dominio

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupTest {
    private fun treino(id: String, fim: Long) = sessao("leg-press" to Entrada("Leg press", false, 10, 12, listOf(s(40, 12))), id = id, fim = fim)
    private val dados = Dados(
        sessoes = listOf(treino("1", 5000), treino("2", 9000)),
        animacoes = mapOf("prancha" to EscolhaAnimacao(EscolhaAnimacao.SEM)),
        variantes = mapOf("leg-press" to "agachamento-guiado"),
        config = Config(descanso = 105),
        plano = plano.copy(treinos = plano.treinos + Treino("C", "Pernas", exercicios = plano.treinos[0].exercicios)),
        perfil = Perfil(objetivo = Objetivo.SAUDE, dias = 3, cuidados = setOf(Cuidado.LOMBAR)),
    )
    private fun texto(d: Dados = dados) = montarBackup(d, Instant.EPOCH)

    @Test fun `importa o que exportou`() {
        assertEquals(dados, lerBackup(texto(), plano))
        val comAtiva = dados.copy(ativa = treino("3", 0).copy(fim = null))
        assertEquals(comAtiva, lerBackup(texto(comAtiva), plano))
    }

    @Test fun `aceita o app antigo e poe os treinos em ordem`() {
        val antigo = texto(dados.copy(sessoes = dados.sessoes.reversed())).replace("\"app\": \"kfit\"", "\"app\": \"treino\"")
        assertTrue("treino\"" in antigo)
        assertEquals(listOf("1", "2"), lerBackup(antigo, plano).sessoes.map { it.id })
    }

    // Como a versão web grava: números sem casas, campos que ela não preenche ausentes.
    @Test fun `le arquivo da versao web`() {
        val web = """{"app":"kfit","versao":1,"exportadoEm":"2026-12-31T10:00:00.000Z","sessoes":[{"id":"a","treino":"A","inicio":1,"primeiraSemana":true,
            "entradas":{"prancha":{"nome":"Prancha","tempo":true,"min":20,"max":30,"series":[{"carga":30,"reps":null,"feita":true}]}},
            "cardio":false,"obs":"oi","ultimaSerie":2,"fim":3}],"ativa":null,"animacoes":{"prancha":{"status":"confirmado","banco":"Plank"}},"variantes":{},
            "config":{"descanso":75,"primeiraSemana":false,"primeiraSemanaDesde":null,"notificar":false}}"""
        val d = lerBackup(web, plano)
        assertEquals(30.0, d.sessoes[0].entradas["prancha"]!!.series[0].carga)
        assertEquals(Config(descanso = 75, notificar = false), d.config)
        assertEquals("Plank", d.animacoes["prancha"]!!.banco)
        // Sem plano no arquivo: vale o que vinha no app.
        assertEquals(plano, d.plano)
    }

    @Test fun `recusa arquivo errado`() {
        fun recusado(trecho: String, texto: String) = recusa<BackupInvalido>(trecho) { lerBackup(texto, plano) }
        recusado("JSON", "oi")
        recusado("JSON", "")
        recusado("JSON", "{\"app\":")
        recusado("não é um backup", "[1]")
        recusado("não é um backup", """{"app":"x","versao":1}""")
        recusado("incompleto", """{"app":"kfit","versao":1}""")
        recusado("incompleto", texto().replaceFirst("\"carga\": 40.0", "\"carga\": \"muito\""))
        recusado("incompleto", texto(dados.copy(sessoes = listOf(treino("1", 0).copy(fim = null)))))
        recusado("incompleto", texto(dados.copy(ativa = treino("3", 0).copy(treino = "Z"))))
    }
}
