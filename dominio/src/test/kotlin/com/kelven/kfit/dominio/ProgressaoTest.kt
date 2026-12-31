package com.kelven.kfit.dominio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressaoTest {
    @Test fun `sobe o peso so com todas as series feitas no maximo`() {
        assertTrue(bateuMaximo(entrada(s(40, 12), s(40, 12), s(40, 13))))
        assertFalse(bateuMaximo(entrada(s(40, 12), s(40, 12), s(40, 11))))
        assertFalse(bateuMaximo(entrada(s(40, 12), s(40, 12), s(40, 12, false))))
        assertFalse(bateuMaximo(null))
    }

    @Test fun `em exercicio de tempo olha os segundos`() {
        assertTrue(bateuMaximo(entrada(s(30, null), s(30, null), tempo = true, max = 30)))
        assertFalse(bateuMaximo(entrada(s(30, null), s(25, null), tempo = true, max = 30)))
    }

    @Test fun `primeira vez vem sem carga e no minimo da faixa`() {
        assertEquals(List(3) { s(null, 8, false) }, novaEntrada(supino, false, null).series)
        assertEquals(20.0, novaEntrada(prancha, false, null).series[0].carga)
    }

    @Test fun `repete a ultima sessao, serie por serie`() {
        val n = novaEntrada(supino, false, entrada(s(40, 10), s(40, 9), s(35, 8)))
        assertEquals(listOf(s(40, 10, false), s(40, 9, false), s(35, 8, false)), n.series)
    }

    @Test fun `depois de bater o maximo volta ao minimo de reps`() =
        assertEquals(s(40, 8, false), novaEntrada(supino, false, entrada(s(40, 12), s(40, 12), s(40, 12))).series[0])

    @Test fun `primeira semana tem ate 2 series`() {
        assertEquals(2, novaEntrada(supino, true, null).series.size)
        assertEquals(1, novaEntrada(supino.copy(series = 1), true, null).series.size)
    }

    @Test fun `historico ignora series e sessoes nao feitas`() {
        val sessoes = listOf(entrada(s(40, 12)), entrada(s(45, 10), s(50, 8, false)), entrada(s(99, 9, false))).map { sessao("supino" to it) }
        assertEquals(45.0, ultimaEntrada(sessoes, "supino")!!.series[0].carga)
        assertEquals(listOf(40.0, 45.0), historicoDe(sessoes, "supino").map { it.carga })
        assertNull(maiorCarga(entrada(s(null, 10))))
    }

    @Test fun `progresso conta series ainda nao abertas`() =
        assertEquals(Progresso(1, 5), progresso(mapOf("supino" to entrada(s(40, 12), s(40, 12, false))), false, listOf(supino, prancha)))

    @Test fun `proximo pendente procura abaixo e depois volta ao comeco`() {
        val lista = listOf("a", "b", "c").map { supino.copy(id = it) }
        val feita = entrada(s(40, 12))
        assertEquals(2, proximoPendente(lista, 1, emptyMap()))
        assertEquals(0, proximoPendente(lista, 1, mapOf("b" to feita, "c" to feita)))
        assertNull(proximoPendente(lista, 1, mapOf("a" to feita, "b" to feita, "c" to feita)))
    }

    @Test fun `texto agrupa series com a mesma carga`() {
        assertEquals("40 kg × 12, 10 · 42,5 kg × 8", textoSeries(entrada(s(40, 12), s(40, 10), s(42.5, 8))))
        assertEquals("sem carga × 12", textoSeries(entrada(s(null, 12))))
        assertEquals("30, 25 s", textoSeries(entrada(s(30, null), s(25, null), tempo = true)))
    }

    @Test fun `texto da faixa`() {
        assertEquals("8–12", textoFaixa(supino))
        assertEquals("20 s cada lado", textoFaixa(prancha.copy(max = 20, cadaLado = true)))
    }

    @Test fun `marcas do grafico cobrem os valores`() {
        assertEquals(listOf(40.0, 45.0, 50.0), marcasDoEixo(40.0, 50.0))
        assertEquals(listOf(35.0, 40.0, 45.0), marcasDoEixo(40.0, 40.0))
        for ((a, b) in listOf(0.0 to 2.5, 1.0 to 999.0, 40.0 to 42.5)) marcasDoEixo(a, b).let { assertTrue("$it", it.first() <= a && it.last() >= b && it.size <= 6) }
    }

    @Test fun `datas e tempo`() {
        val natal = java.time.LocalDate.of(2026, 12, 25).atTime(12, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals("25 dez", dataCurta(natal))
        assertEquals("sexta-feira, 25 de dezembro", dataLonga(natal))
        assertEquals("1:05", relogio(65))
    }
}
