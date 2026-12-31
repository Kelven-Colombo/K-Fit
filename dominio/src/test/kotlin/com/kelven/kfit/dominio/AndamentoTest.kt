package com.kelven.kfit.dominio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AndamentoTest {
    private val hora = 3_600_000L
    private val tres = entrada(s(40, 10), s(40, 10, false), s(40, 10, false))

    @Test fun `carga nova vale para as proximas series nao feitas`() {
        assertEquals(listOf(40.0, 45.0, 45.0), tres.mudarCarga(1, 45.0).series.map { it.carga })
        // corrigir uma série antiga não mexe nas já feitas
        assertEquals(listOf(42.0, 40.0, 42.0), tres.marcar(1, true).mudarCarga(0, 42.0).series.map { it.carga })
    }

    @Test fun `reps valem so para a serie`() = assertEquals(listOf(10, 9, 10), tres.mudarReps(1, 9).series.map { it.reps })

    @Test fun `subir carga volta ao minimo so no que falta`() =
        assertEquals(listOf(s(40, 10), s(45, 8, false), s(45, 8, false)), tres.subirCarga(45.0).series)

    @Test fun `concluir incompleto vale, sem nenhuma serie nao`() {
        val ativa = sessao("supino" to tres, "outro" to entrada(s(1, 1, false)), fim = null).copy(obs = " ok ")
        val fim = concluir(ativa, 9000)!!
        assertEquals(setOf("supino"), fim.entradas.keys)
        assertEquals("ok", fim.obs)
        assertEquals(9000L, fim.fim)
        assertNull(concluir(sessao("outro" to entrada(s(1, 1, false)), fim = null), 9000))
    }

    @Test fun `treino esquecido termina na ultima serie`() {
        val ativa = sessao("supino" to tres, fim = null).copy(ultimaSerie = 1000)
        assertEquals(1000 + 3 * hora, concluir(ativa, 1000 + 3 * hora)!!.fim)
        assertEquals(1000L, concluir(ativa, 1001 + 3 * hora)!!.fim)
    }

    @Test fun `primeira semana vale pelo treino em andamento`() {
        assertEquals(3, entradaDe(sessao(fim = null), supino, emptyList()).series.size)
        assertEquals(2, entradaDe(sessao(fim = null).copy(primeiraSemana = true), supino, emptyList()).series.size)
    }

    @Test fun `descanso ajusta entre 1 e 120 segundos`() {
        val d = novoDescanso(90, 0)
        assertEquals(Descanso(90_000, 90), d)
        assertEquals(Descanso(105_000, 105), d.ajustar(15, 0))
        assertEquals(Descanso(75_000, 90), d.ajustar(-15, 0))
        assertEquals(Descanso(120_000, 120), novoDescanso(120, 0).ajustar(15, 0))
        assertEquals(Descanso(81_000, 90), d.ajustar(-15, 80_000))
    }

    @Test fun `animacao confirmada, trocada ou sem`() {
        val ex = supino.copy(banco = "X")
        assertEquals(Animacao("X", false), animacaoDe(ex, emptyMap()))
        assertEquals(Animacao("Y", true), animacaoDe(ex, mapOf("supino" to EscolhaAnimacao(banco = "Y"))))
        assertEquals(Animacao(null, true), animacaoDe(ex, mapOf("supino" to EscolhaAnimacao(EscolhaAnimacao.SEM))))
        assertEquals(Animacao(null, true), animacaoDe(supino, emptyMap()))
    }
}
