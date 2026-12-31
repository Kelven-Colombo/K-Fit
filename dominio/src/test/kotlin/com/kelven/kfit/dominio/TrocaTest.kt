package com.kelven.kfit.dominio

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrocaTest {
    private fun ler(texto: String) = lerImportado(texto, plano, catalogo)
    private fun treinos(texto: String) = (ler(texto) as Importado.Treinos).treinos.treinos

    @Test fun `compartilhado volta igual, sem nada pessoal`() {
        val animacoes = mapOf("prancha" to EscolhaAnimacao(arquivo = "a.mp4", link = "https://youtu.be/x"), "de-outro-treino" to EscolhaAnimacao())
        val texto = montarCompartilhado(plano.treinos.take(1), animacoes)
        assertFalse("sessoes" in texto || "regras" in texto || "de-outro-treino" in texto)
        assertEquals(Importado.Treinos(TreinosDeFora(plano.treinos.take(1), animacoes - "de-outro-treino")), ler(texto))
    }

    @Test fun `reconhece backup`() {
        val dados = Dados(listOf(sessao("prancha" to entrada(s(20, null), tempo = true))), null, emptyMap(), emptyMap(), Config(), plano)
        assertEquals(Importado.Backup(dados), ler(montarBackup(dados, Instant.EPOCH)))
        recusa<ImportacaoInvalida>("não é um backup") { ler("""{"app":"x","versao":1}""") }
    }

    @Test fun `resposta da IA com conversa em volta e variacoes`() {
        val t = treinos(
            """
            Claro! Aqui está {seu} treino:
            """.trimIndent().replace("{seu}", "seu") + """
            ```json
            {"treinos":[{"nome":"Pernas","cardio":"Esteira 10 min","exercicios":[
              {"nome":"LEG PRESS HORIZONTAL","series":"3","reps":"10-12","alternativas":[{"nome":"Cadeira extensora","reps":[12,15]},{"nome":"Prancha"}]},
              {"nome":"Prancha lateral","series":2,"segundos":30,},
              {"nome":"Máquina nova da academia","series":4,"reps":[12,8],"dica":"Devagar"},
              {"nome":"Leg press horizontal","reps":10}
            ]}]}
            ```
            Bom treino!""",
        ).single()
        assertEquals("Pernas" to "Esteira 10 min", t.nome to t.cardio)
        val (leg, lateral, nova) = t.exercicios
        assertEquals(3, t.exercicios.size)
        assertEquals(listOf("leg-press-horizontal", listOf(10, 12), 5.0), listOf(leg.id, leg.reps, leg.passo))
        assertEquals("Leg_Extensions", leg.alternativas[0].banco)
        assertTrue(leg.com(leg.alternativas[1]).tipo == ItemPlano.TEMPO)
        assertEquals(listOf(30, 30), lateral.segundos)
        assertEquals(listOf("maquina-nova-da-academia", listOf(8, 12), null, "Devagar"), listOf(nova.id, nova.reps, nova.banco, nova.dica))
    }

    @Test fun `aspas curvas`() = assertEquals("Prancha", treinos("{“treinos”:[{“nome”:“X”,“exercicios”:[{“nome”:“Prancha”,“series”:3}]}]}").single().exercicios.single().nome)

    @Test fun `explica o que falta`() {
        recusa<ImportacaoInvalida>("Não achei") { ler("oi") }
        recusa<ImportacaoInvalida>("incompleto") { ler("""{"treinos":[{"nome":"A"}""") }
        recusa<ImportacaoInvalida>("nenhum exercício") { ler("""{"treinos":[]}""") }
        recusa<ImportacaoInvalida>("repetições de \"Coisa\"") { ler("""{"treinos":[{"exercicios":[{"nome":"Coisa"}]}]}""") }
        recusa<ImportacaoInvalida>("limite") { ler("""{"treinos":[${List(8) { """{"exercicios":[{"nome":"Prancha"}]}""" }.joinToString()}]}""") }
    }

    @Test fun `o exemplo do pedido e aceito pelo app`() {
        val pedido = pedidoParaIA(Perfil(dias = 3, cuidados = setOf(Cuidado.JOELHO)), catalogo)
        assertTrue("Dias por semana: 3" in pedido && "Dor no joelho" in pedido && "Leg press horizontal" in pedido)
        assertEquals(2, treinos(pedido.substringBefore("Regras do formato")).single().exercicios.size)
        assertFalse("Sobre mim" in pedidoParaIA(null, catalogo))
    }

    @Test fun `tira o link do texto compartilhado`() {
        assertEquals("https://vm.tiktok.com/ZM1/", acharLink("Olha esse vídeo! https://vm.tiktok.com/ZM1/ #treino"))
        assertNull(acharLink("javascript:alert(1) http://x.com"))
    }
}
