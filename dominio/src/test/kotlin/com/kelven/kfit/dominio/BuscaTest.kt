package com.kelven.kfit.dominio

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuscaTest {
    private val busca = Busca.ler(File(assets, "banco.json").readText())

    @Test fun `acha em portugues`() {
        val casos = mapOf(
            "supino" to "Bench Press", "cadeira extensora" to "Leg Extension", "flexões" to "Push", "elevação pélvica" to "Hip Thrust",
            "panturrilha sentado" to "Seated Calf", "bíceps halteres" to "Dumbbell", "ombro aparelho" to "Machine",
        )
        for ((texto, esperado) in casos) {
            val nome = busca.buscar(texto).first().nome
            assertTrue("\"$texto\" achou \"$nome\"", esperado in nome)
        }
    }

    @Test fun `sem resultado devolve lista vazia`() = assertEquals(emptyList<ItemBanco>(), busca.buscar("xyzq"))

    @Test fun `sem texto sugere o mesmo musculo, sem repetir o atual`() {
        val r = busca.buscar("", "Machine_Bench_Press")
        assertTrue(r.isNotEmpty() && r.all { it.musculo == "chest" && it.id != "Machine_Bench_Press" })
        assertEquals("machine", r.first().equip)
    }
}
