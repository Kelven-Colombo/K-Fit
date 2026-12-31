package com.kelven.kfit.dominio

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanoTest {
    private fun feitos(vararg treinos: String) = treinos.map { sessao(treino = it) }
    private fun temFoto(id: String) = File(assets, "banco/$id/0.webp").exists() && File(assets, "banco/$id/1.webp").exists()

    @Test fun `comeca no A e alterna a partir do ultimo concluido`() {
        assertEquals("A", plano.proximoTreino(emptyList())!!.id)
        assertEquals("B", plano.proximoTreino(feitos("A"))!!.id)
        assertEquals("A", plano.proximoTreino(feitos("A", "B"))!!.id)
        assertEquals("B", plano.proximoTreino(feitos("A", "A"))!!.id)
    }

    @Test fun `volta ao comeco se o ultimo treino saiu do plano`() = assertEquals("A", plano.proximoTreino(feitos("Z"))!!.id)

    @Test fun `alternativa troca id, faixa e fotos`() {
        val slot = plano.treinoPorId("B")!!.exercicios.first { it.id == "elevacao-pelvica" }
        val principal = slot.resolver(emptyMap())
        assertEquals(listOf("elevacao-pelvica", 10, 12), listOf(principal.id, principal.min, principal.max))
        assertEquals(
            Exercicio("cadeira-abdutora", "elevacao-pelvica", "Cadeira abdutora", series = 3, min = 12, max = 15, passo = 2.5,
                dica = "Abra as pernas e volte devagar.", banco = "Thigh_Abductor"),
            slot.resolver(mapOf("elevacao-pelvica" to "cadeira-abdutora")),
        )
    }

    @Test fun `alternativa nao herda o apelido do principal`() {
        val slot = plano.treinoPorId("B")!!.exercicios.first { it.id == "mesa-flexora" }
        assertEquals("banco flexor", slot.resolver(emptyMap()).tambem)
        assertNull(slot.resolver(mapOf("mesa-flexora" to "cadeira-flexora")).tambem)
    }

    @Test fun `plano json e valido e tem todas as fotos`() {
        assertTrue(validarPlano(plano, ::temFoto).isNotEmpty())
        assertEquals(listOf(7, 9), plano.treinos.map { it.resolver(emptyMap()).size })
        assertEquals(7, plano.regras.size)
    }

    @Test fun `recusa plano errado`() {
        fun com(mudanca: (ItemPlano) -> ItemPlano): Plano {
            val a = plano.treinos[0]
            return plano.copy(treinos = listOf(a.copy(exercicios = listOf(mudanca(a.exercicios[0])) + a.exercicios.drop(1))))
        }
        recusa<IllegalArgumentException>("não existe \"Nao_Existe\"") { validarPlano(com { it.copy(banco = "Nao_Existe") }, ::temFoto) }
        recusa<IllegalArgumentException>("mínimo, máximo") { validarPlano(com { it.copy(reps = listOf(12, 8)) }, ::temFoto) }
        recusa<IllegalArgumentException>("repetido") { validarPlano(com { it.copy(id = "supino-aparelho") }, ::temFoto) }
    }
}
