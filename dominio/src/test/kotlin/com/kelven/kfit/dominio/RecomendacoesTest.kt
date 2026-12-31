package com.kelven.kfit.dominio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecomendacoesTest {
    @Test fun `sem respostas ficam so as gerais`() {
        val r = recomendar(Perfil())
        assertEquals(Regra.PARAR, r.regras.last().nivel)
        assertNull(r.descanso)
        assertNull(r.primeiraSemana)
    }

    @Test fun `todo cuidado muda as recomendacoes, sem titulo repetido`() {
        val gerais = recomendar(Perfil()).regras
        for (c in Cuidado.entries) assertTrue(c.nome, (recomendar(Perfil(cuidados = setOf(c))).regras - gerais.toSet()).isNotEmpty())
        val tudo = recomendar(Perfil(Objetivo.FORCA, Experiencia.NUNCA, Idade.DE_60, 3, Local.ACADEMIA, Cuidado.entries.toSet())).regras
        assertEquals(tudo.size, tudo.distinctBy { it.titulo }.size)
    }

    @Test fun `condicao seria pede liberacao e nao sugere carga dificil`() {
        for (c in listOf(Cuidado.CORACAO, Cuidado.GRAVIDEZ, Cuidado.CIRURGIA)) {
            val r = recomendar(Perfil(experiencia = Experiencia.TREINO, objetivo = Objetivo.FORCA, cuidados = setOf(c))).regras
            assertNotNull(r.find { "liberação" in it.texto })
            assertTrue("Comece leve" in r.first { it.titulo == "Carga" }.texto)
        }
    }

    @Test fun `juntar troca pelo titulo e mantem o resto`() {
        val atuais = listOf(Regra("Carga", "a"), Regra("Minha", "b"), Regra("Pare", "c", Regra.PARAR))
        assertEquals(listOf("Carga:x", "Minha:b", "Nova:y", "Pare:c"), juntarRegras(atuais, listOf(Regra("CARGA", "x"), Regra("Nova", "y"))).map { it.titulo.replace("CARGA", "Carga") + ":" + it.texto })
    }
}
