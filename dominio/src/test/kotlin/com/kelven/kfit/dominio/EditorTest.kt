package com.kelven.kfit.dominio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorTest {
    private fun item(nome: String) = catalogo.comNome(nome)!!.paraPlano()
    private fun Plano.valido() = also { validarPlano(it) { true } }

    @Test fun `treino novo ganha a primeira letra livre`() {
        val (p, id) = Plano().novoTreino()!!
        assertEquals("A" to "Treino A", id to p.treinos[0].nome)
        val (q, c) = plano.novoTreino()!!
        assertEquals("C", c)
        assertEquals("A", q.semTreino("A").novoTreino()!!.second)
    }

    @Test fun `limite de treinos`() {
        val cheio = generateSequence(Plano()) { it.novoTreino()?.first }.takeWhile { it.treinos.size <= MAX_TREINOS }.last()
        assertEquals(MAX_TREINOS, cheio.treinos.size)
        assertNull(cheio.novoTreino())
        assertNull(plano.juntar(cheio.treinos))
    }

    @Test fun `duplicar e juntar nao mexem nos que existem`() {
        val (p, id) = plano.duplicarTreino("A")!!
        assertEquals(plano.treinos, p.treinos.take(2))
        assertEquals("Treino C", p.treinoPorId(id)!!.nome)
        assertEquals(listOf("A", "B", "C", "Pernas"), plano.juntar(listOf(plano.treinos[0], plano.treinos[1].copy(nome = "Pernas")))!!.valido().treinos.map { if (it.nome == "Pernas") it.nome else it.id })
    }

    @Test fun `mover para nas pontas`() {
        assertEquals(listOf("B", "A"), plano.moverTreino("A", 1).treinos.map { it.id })
        assertEquals(plano, plano.moverTreino("A", -1))
        val t = plano.treinos[0]
        assertEquals(t.exercicios[1], t.moverExercicio(0, 1).exercicios[0])
    }

    @Test fun `mesmo exercicio nao entra duas vezes no treino, mas pode estar em outro`() {
        val t = plano.treinos[0]
        assertNull(t.comExercicio(item("Prancha")))
        assertNull(t.comExercicio(item("agachamento guiado"))) // já é alternativa do leg press
        assertNotNull(t.comExercicio(item("Prancha"), i = t.exercicios.lastIndex)) // trocar por ele mesmo pode
        plano.mudarTreino("B") { it.comExercicio(item("Prancha"))!! }.valido()
    }

    @Test fun `alternativa de outro tipo leva a propria faixa e a propria foto`() {
        val t = Treino("A", "A").comExercicio(item("Prancha"))!!.comAlternativa(0, item("Abdominal supra"))!!.comAlternativa(0, item("Isometria na parede"))!!
        Plano(listOf(t)).valido()
        val supra = t.exercicios[0].resolver(mapOf("prancha" to "abdominal-supra"))
        assertEquals(listOf(false, 12, 20, 3), listOf(supra.tempo, supra.min, supra.max, supra.series))
        val parede = t.exercicios[0].resolver(mapOf("prancha" to "isometria-na-parede"))
        assertTrue(parede.tempo)
        assertNull(parede.banco)
    }

    @Test fun `faixa nunca fica invertida`() {
        val x = item("Supino reto com barra")
        assertEquals(listOf(15, 15), x.mudarFaixa(min = 15).reps)
        assertEquals(listOf(5, 5), x.mudarFaixa(max = 5).reps)
        assertEquals(listOf(20, 30), x.mudarTipo(tempo = true).faixa)
        assertEquals(listOf(8, 12), x.mudarTipo(tempo = true).mudarTipo(tempo = false).faixa)
    }

    @Test fun `mesmo nome e o mesmo historico, nome reaproveitado nao`() {
        assertEquals("prancha", plano.idPara(" PRANCHA "))
        val renomeado = plano.mudarTreino("A") { t -> t.mudarExercicio(6) { it.copy(nome = "Outra coisa") } }
        assertEquals("prancha-2", renomeado.idPara("Prancha"))
        assertEquals("exercicio", plano.idPara("???"))
    }

    @Test fun `mudar para tempo nao usa a carga antiga como segundos`() {
        val antes = listOf(sessao("supino" to entrada(s(40, 12))))
        val nova = entradaDe(null, supino.copy(tempo = true, min = 20, max = 30), antes)
        assertEquals(20.0, nova.series[0].carga)
    }

    @Test fun `treino vazio e pulado na sequencia`() {
        val p = plano.novoTreino()!!.first
        assertEquals("A", p.proximoTreino(listOf(sessao(treino = "B")))!!.id)
        assertNull(Plano().proximoTreino(emptyList()))
    }
}
