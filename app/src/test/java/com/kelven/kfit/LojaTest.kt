package com.kelven.kfit

import com.kelven.kfit.dados.Alarme
import com.kelven.kfit.dados.Armazem
import com.kelven.kfit.dados.Loja
import com.kelven.kfit.dados.Tema
import com.kelven.kfit.dominio.Config
import com.kelven.kfit.dominio.Dados
import com.kelven.kfit.dominio.Descanso
import com.kelven.kfit.dominio.EscolhaAnimacao
import com.kelven.kfit.dominio.ItemPlano
import com.kelven.kfit.dominio.Perfil
import com.kelven.kfit.dominio.animacaoDe
import com.kelven.kfit.dominio.Plano
import com.kelven.kfit.dominio.Sessao
import com.kelven.kfit.dominio.Treino
import com.kelven.kfit.dominio.TreinosDeFora
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class ArmazemFalso(var dados: Dados = Dados(emptyList(), null, emptyMap(), emptyMap(), Config())) : Armazem {
    var descanso: Descanso? = null
    var quebrado = false
    private fun gravando() = check(!quebrado) { "sem espaço" }

    override suspend fun carregar() = Armazem.Salvo(dados, descanso, Tema.ESCURO)
    override suspend fun gravarAtiva(ativa: Sessao?) { gravando(); dados = dados.copy(ativa = ativa) }
    override suspend fun gravarDescanso(descanso: Descanso?) { gravando(); this.descanso = descanso }
    override suspend fun gravarAnimacoes(animacoes: Map<String, EscolhaAnimacao>) { gravando(); dados = dados.copy(animacoes = animacoes) }
    override suspend fun gravarVariantes(variantes: Map<String, String>) { gravando(); dados = dados.copy(variantes = variantes) }
    override suspend fun gravarConfig(config: Config) { gravando(); dados = dados.copy(config = config) }
    override suspend fun gravarPlano(plano: Plano) { gravando(); dados = dados.copy(plano = plano) }
    override suspend fun gravarPerfil(perfil: Perfil) { gravando(); dados = dados.copy(perfil = perfil) }
    override suspend fun gravarTema(tema: Tema) = gravando()
    override suspend fun concluir(sessao: Sessao) { gravando(); dados = dados.copy(sessoes = dados.sessoes + sessao, ativa = null); descanso = null }
    override suspend fun apagarSessao(id: String) { gravando(); dados = dados.copy(sessoes = dados.sessoes.filter { it.id != id }) }
    override suspend fun substituirTudo(dados: Dados) { gravando(); this.dados = dados }
}

private class AlarmeFalso : Alarme {
    var marcado: Descanso? = null
    override fun marcar(descanso: Descanso, notificar: Boolean) { marcado = descanso }
    override fun cancelar() { marcado = null }
}

@OptIn(ExperimentalCoroutinesApi::class)
class LojaTest {
    private val item = ItemPlano(id = "supino", nome = "Supino", series = 3, reps = listOf(8, 12))
    private val plano = Plano(listOf("A", "B").map { Treino(it, "Treino $it", "Bike", listOf(item)) }, emptyList())
    private val ex = item.resolver(emptyMap())
    private val armazem = ArmazemFalso()
    private val alarme = AlarmeFalso()

    private fun TestScope.abrir(nova: Boolean = false) = Loja(plano, armazem, alarme, backgroundScope, nova) { currentTime }
    private fun teste(corpo: suspend TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher()) { corpo() }

    @Test fun `treino em andamento sobrevive a fechar o app`() = teste {
        val antes = abrir()
        antes.comecar("A")
        antes.mudarCarga(ex, 0, 40.0)
        antes.marcarSerie(ex, 0, true)
        val depois = abrir().estado.value
        assertEquals(antes.estado.value.ativa, depois.ativa)
        assertEquals(listOf(true, false, false), depois.ativa!!.entradas["supino"]!!.series.map { it.feita })
        assertEquals(Descanso(90_000, 90), depois.descanso)
    }

    @Test fun `comecar de novo nao apaga o treino em andamento`() = teste {
        val loja = abrir()
        loja.comecar("A")
        loja.comecar("B")
        assertEquals("A", loja.estado.value.ativa!!.treino)
    }

    @Test fun `marcar serie liga o alarme e desmarcar desliga`() = teste {
        val loja = abrir()
        loja.comecar("A")
        loja.marcarSerie(ex, 0, true)
        assertEquals(Descanso(90_000, 90), alarme.marcado)
        loja.marcarSerie(ex, 0, false)
        assertNull(alarme.marcado)
        assertNull(loja.estado.value.descanso)
    }

    @Test fun `barra do descanso some uns segundos depois de acabar`() = teste {
        val loja = abrir()
        loja.comecar("A")
        loja.marcarSerie(ex, 0, true)
        advanceTimeBy(92_000)
        assertNotNull(loja.estado.value.descanso)
        advanceTimeBy(3_000)
        assertNull(loja.estado.value.descanso)
        assertNull(armazem.descanso)
    }

    @Test fun `concluir guarda no historico e desliga o descanso`() = teste {
        val loja = abrir()
        loja.comecar("A")
        assertNull(loja.concluirTreino())
        loja.marcarSerie(ex, 0, true)
        assertNotNull(loja.concluirTreino())
        assertNull(loja.estado.value.ativa)
        assertNull(alarme.marcado)
        assertEquals("B", plano.proximoTreino(armazem.dados.sessoes)!!.id)
    }

    @Test fun `se nao conseguir gravar, o treino continua em andamento`() = teste {
        val loja = abrir()
        loja.comecar("A")
        loja.marcarSerie(ex, 0, true)
        armazem.quebrado = true
        assertNull(loja.concluirTreino())
        assertNotNull(loja.estado.value.ativa)
        assertTrue("Não consegui salvar" in loja.estado.value.recado!!.texto)
        assertFalse(loja.restaurar(armazem.dados.copy(ativa = null)))
        assertNotNull(loja.estado.value.ativa)
    }

    @Test fun `primeira semana vale para o treino que comecar com ela ligada`() = teste {
        val loja = abrir()
        loja.comecar("A")
        loja.mudarPrimeiraSemana(true)
        assertFalse(loja.estado.value.ativa!!.primeiraSemana)
        loja.descartar()
        loja.comecar("A")
        assertTrue(loja.estado.value.ativa!!.primeiraSemana)
    }

    @Test fun `quem ja usava ganha o plano que vinha no app, e pessoa nova comeca vazia`() = teste {
        assertEquals(plano, abrir().estado.value.plano)
        assertEquals(plano, armazem.dados.plano)
        armazem.dados = Dados(emptyList(), null, emptyMap(), emptyMap(), Config())
        val nova = abrir(nova = true).estado.value.plano
        assertTrue(nova.treinos.isEmpty() && nova.regras.isNotEmpty())
        // Atualizar o app antes de montar o treino não traz o plano dos outros.
        assertEquals(nova, abrir().estado.value.plano)
    }

    @Test fun `celular novo com backup do Android mantem o plano`() = teste {
        armazem.dados = armazem.dados.copy(animacoes = mapOf("supino" to EscolhaAnimacao()))
        assertEquals(plano, abrir(nova = true).estado.value.plano)
    }

    @Test fun `treino em andamento nao pode ser apagado nem trocado`() = teste {
        val loja = abrir()
        loja.comecar("A")
        assertFalse(loja.apagarTreino("A"))
        assertTrue(loja.apagarTreino("B"))
        assertNotNull(loja.receberTreinos(TreinosDeFora(plano.treinos), trocar = true))
        assertEquals(listOf("A"), loja.estado.value.plano.treinos.map { it.id })
    }

    @Test fun `treino recebido entra sem mexer no historico nem na foto propria`() = teste {
        val loja = abrir()
        loja.usarArquivo("supino", "minha.jpg")
        assertNull(loja.receberTreinos(TreinosDeFora(plano.treinos.take(1), mapOf("supino" to EscolhaAnimacao(banco = "X"), "leg" to EscolhaAnimacao(arquivo = "b.mp4"))), trocar = false))
        assertEquals(listOf("A", "B", "C"), armazem.dados.plano!!.treinos.map { it.id })
        assertEquals("minha.jpg", armazem.dados.animacoes["supino"]!!.arquivo)
        assertEquals("b.mp4", armazem.dados.animacoes["leg"]!!.arquivo)
    }

    @Test fun `link sozinho nao confirma a animacao, e trocar a animacao mantem o link`() = teste {
        val loja = abrir()
        loja.mudarLink("supino", "https://x")
        assertEquals(EscolhaAnimacao.PADRAO, loja.estado.value.animacoes["supino"]!!.status)
        loja.escolherAnimacao("supino", "Y")
        assertEquals(EscolhaAnimacao(banco = "Y", link = "https://x"), loja.estado.value.animacoes["supino"])
    }

    @Test fun `duas fotos ficam juntas, e trocar por uma so tira a do fim`() = teste {
        val loja = abrir()
        loja.usarArquivo("supino", "a.jpg", "b.jpg")
        assertEquals(listOf("a.jpg", "b.jpg"), armazem.dados.animacoes["supino"]!!.arquivos)
        assertEquals("b.jpg", animacaoDe(plano.treinos[0].resolver(emptyMap()).first { it.id == "supino" }, loja.estado.value.animacoes).arquivo2)
        loja.usarArquivo("supino", "c.jpg")
        assertEquals(listOf("c.jpg"), armazem.dados.animacoes["supino"]!!.arquivos)
    }
}
