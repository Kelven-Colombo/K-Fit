package com.kelven.kfit.dominio

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogoTest {
    @Test fun `todo item vira um exercicio valido e com foto que existe`() {
        assertEquals(catalogo.itens.size, catalogo.itens.distinctBy { it.id }.size)
        for (i in catalogo.itens) validarPlano(Plano(listOf(Treino("A", "A", exercicios = listOf(i.paraPlano()))))) { File(assets, "banco/$it/0.webp").exists() }
    }

    @Test fun `acha pelos nomes daqui`() {
        val casos = mapOf(
            "leg horizontal" to "Leg press horizontal", "voador" to "Crucifixo no voador", "banco extensor" to "Cadeira extensora", "smith agachamento" to "Agachamento na barra guiada",
            "graviton" to "Barra fixa no graviton", "gêmeos" to "Panturrilha sentado", "serrote" to "Remada unilateral com halter", "supino" to "Supino reto com barra",
        )
        for ((texto, esperado) in casos) assertEquals(texto, esperado, catalogo.buscar(texto).first().nome)
        assertTrue(catalogo.buscar("", "Peito").all { it.musculo == "Peito" })
        assertTrue(catalogo.buscar("xyzq").isEmpty())
    }

    @Test fun `leg press horizontal nao mostra a foto do 45`() = assertNull(catalogo.comNome("Leg Press Horizontal")!!.banco)

    @Test fun `nome exato ganha de apelido`() = assertEquals("Remada alta com barra", catalogo.comNome("remada alta")!!.nome)

    @Test fun `busca de fotos mostra primeiro as que tem nome em portugues`() {
        val busca = Busca.ler(File(assets, "banco.json").readText(), catalogo.nomesDasFotos)
        val r = busca.buscar("serrote").first()
        assertEquals("One-Arm_Dumbbell_Row", r.id)
        assertEquals("Remada unilateral com halter", busca.nomePt(r))
    }
}
