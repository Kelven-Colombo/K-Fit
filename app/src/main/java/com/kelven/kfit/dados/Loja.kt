package com.kelven.kfit.dados

import android.util.Log
import com.kelven.kfit.dominio.Config
import com.kelven.kfit.dominio.Dados
import com.kelven.kfit.dominio.Descanso
import com.kelven.kfit.dominio.Entrada
import com.kelven.kfit.dominio.EscolhaAnimacao
import com.kelven.kfit.dominio.Exercicio
import com.kelven.kfit.dominio.Perfil
import com.kelven.kfit.dominio.Plano
import com.kelven.kfit.dominio.Regra
import com.kelven.kfit.dominio.Sessao
import com.kelven.kfit.dominio.Treino
import com.kelven.kfit.dominio.TreinosDeFora
import com.kelven.kfit.dominio.ajustar
import com.kelven.kfit.dominio.com
import com.kelven.kfit.dominio.concluir
import com.kelven.kfit.dominio.entradaDe
import com.kelven.kfit.dominio.juntar
import com.kelven.kfit.dominio.marcar
import com.kelven.kfit.dominio.mudarCarga
import com.kelven.kfit.dominio.mudarReps
import com.kelven.kfit.dominio.mudarTreino
import com.kelven.kfit.dominio.novoDescanso
import com.kelven.kfit.dominio.ordenar
import com.kelven.kfit.dominio.recomendar
import com.kelven.kfit.dominio.semTreino
import com.kelven.kfit.dominio.subirCarga
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Recado(val texto: String, val id: Long)

data class Estado(
    val pronto: Boolean = false,
    val erro: String? = null,
    val recado: Recado? = null,
    val tema: Tema = Tema.ESCURO,
    /** Em ordem de data. */
    val sessoes: List<Sessao> = emptyList(),
    val ativa: Sessao? = null,
    val descanso: Descanso? = null,
    val animacoes: Map<String, EscolhaAnimacao> = emptyMap(),
    val variantes: Map<String, String> = emptyMap(),
    val config: Config = Config(),
    /** Sem treinos = pessoa nova, que ainda não montou o seu. */
    val plano: Plano = Plano(),
    val perfil: Perfil = Perfil(),
)

/** Avisa na hora em que o descanso acaba, mesmo com o app fechado. */
interface Alarme {
    fun marcar(descanso: Descanso, notificar: Boolean)
    fun cancelar()
}

/**
 * Estado único do app. A tela lê [estado] e só muda pelas funções daqui, sempre na thread principal.
 * A tela muda na hora; a gravação vai para uma fila, na ordem em que as mudanças aconteceram.
 *
 * `modelo` é o plano que vem no app: vale para quem já usava a versão de plano fixo. Numa `instalacaoNova`, começa vazio.
 */
class Loja(
    private val modelo: Plano,
    private val armazem: Armazem,
    private val alarme: Alarme,
    private val escopo: CoroutineScope,
    private val instalacaoNova: Boolean = false,
    private val agora: () -> Long = System::currentTimeMillis,
) {
    private val _estado = MutableStateFlow(Estado())
    val estado: StateFlow<Estado> = _estado.asStateFlow()
    private val atual get() = _estado.value
    private fun mudar(parte: Estado.() -> Estado) = _estado.update(parte)

    private val fila = Channel<suspend () -> Unit>(Channel.UNLIMITED)
    private var relogioDescanso: Job? = null
    private var relogioRecado: Job? = null

    init {
        escopo.launch {
            carregar()
            for (gravacao in fila) gravacao()
        }
    }

    private suspend fun carregar() {
        val salvo = try {
            armazem.carregar()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            registrar(e)
            mudar { copy(erro = "Não consegui abrir os dados salvos neste celular.") }
            return
        }
        val d = salvo.dados
        val jaUsava = !instalacaoNova || d.sessoes.isNotEmpty() || d.ativa != null || d.animacoes.isNotEmpty()
        val plano = d.plano ?: if (jaUsava) modelo else Plano(regras = recomendar(d.perfil).regras)
        if (d.plano == null) gravar { gravarPlano(plano) }
        mudar {
            copy(
                pronto = true, tema = salvo.tema, sessoes = d.sessoes, ativa = d.ativa?.takeIf { plano.treinoPorId(it.treino) != null },
                animacoes = d.animacoes, variantes = d.variantes, config = d.config, plano = plano, perfil = d.perfil,
            )
        }
        // Remarca o alarme: reiniciar o celular ou forçar a parada apaga os que estavam marcados.
        salvo.descanso?.let { if (it.fim > agora()) descansar(it) else descansar(null) }
    }

    // ---------- Gravação ----------

    private fun registrar(e: Exception) {
        runCatching { Log.e("K-Fit", "Falha nos dados", e) }
    }

    private fun gravar(acao: suspend Armazem.() -> Unit) {
        escopo.launch { esperarGravacao(acao) }
    }

    /** Devolve false se não deu para salvar, já com o recado na tela. */
    private suspend fun esperarGravacao(acao: suspend Armazem.() -> Unit): Boolean {
        val deuCerto = CompletableDeferred<Boolean>()
        fila.send {
            deuCerto.complete(
                try {
                    armazem.acao()
                    true
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    registrar(e)
                    false
                },
            )
        }
        return deuCerto.await().also { if (!it) recado("Não consegui salvar. Confira o espaço livre do celular.") }
    }

    fun recado(texto: String) {
        relogioRecado?.cancel()
        mudar { copy(recado = Recado(texto, agora())) }
        relogioRecado = escopo.launch {
            delay(3500)
            mudar { copy(recado = null) }
        }
    }

    // ---------- Treino em andamento ----------

    private fun mudarAtiva(ativa: Sessao?) {
        mudar { copy(ativa = ativa) }
        gravar { gravarAtiva(ativa) }
    }

    fun comecar(treinoId: String) {
        if (atual.ativa != null) return
        mudarAtiva(Sessao(UUID.randomUUID().toString(), treinoId, inicio = agora(), primeiraSemana = atual.config.primeiraSemana, obs = "", nomeTreino = atual.plano.treinoPorId(treinoId)?.nome))
    }

    fun descartar() {
        mudarAtiva(null)
        descansar(null)
    }

    fun marcarCardio(feito: Boolean) = atual.ativa?.let { mudarAtiva(it.copy(cardio = feito)) }
    fun anotar(obs: String) = atual.ativa?.let { mudarAtiva(it.copy(obs = obs)) }

    private fun editar(ex: Exercicio, regra: Entrada.() -> Entrada) {
        val a = atual.ativa ?: return
        mudarAtiva(a.com(ex, entradaDe(a, ex, atual.sessoes).regra()))
    }

    fun mudarCarga(ex: Exercicio, i: Int, carga: Double?) = editar(ex) { mudarCarga(i, carga) }
    fun mudarReps(ex: Exercicio, i: Int, reps: Int) = editar(ex) { mudarReps(i, reps) }
    fun subirCarga(ex: Exercicio, carga: Double) = editar(ex) { subirCarga(carga) }

    fun marcarSerie(ex: Exercicio, i: Int, feita: Boolean) {
        val a = atual.ativa ?: return
        val nova = a.com(ex, entradaDe(a, ex, atual.sessoes).marcar(i, feita))
        mudarAtiva(if (feita) nova.copy(ultimaSerie = agora()) else nova)
        descansar(if (feita) novoDescanso(atual.config.descanso, agora()) else null)
    }

    private var concluindo = false

    /** Devolve o id do treino que entrou no histórico, ou null se não deu. */
    suspend fun concluirTreino(): String? {
        val sessao = atual.ativa?.let { concluir(it, agora()) }
        if (sessao == null || concluindo) return null
        concluindo = true
        try {
            if (!esperarGravacao { concluir(sessao) }) return null
            mudar { copy(sessoes = ordenar(sessoes + sessao), ativa = null) }
            descansar(null)
            return sessao.id
        } finally {
            concluindo = false
        }
    }

    suspend fun apagarSessao(id: String) {
        if (esperarGravacao { apagarSessao(id) }) mudar { copy(sessoes = sessoes.filter { it.id != id }) }
    }

    // ---------- Descanso ----------

    private fun descansar(d: Descanso?) {
        relogioDescanso?.cancel()
        mudar { copy(descanso = d) }
        gravar { gravarDescanso(d) }
        if (d == null) {
            alarme.cancelar()
            return
        }
        alarme.marcar(d, atual.config.notificar)
        // A barra mostra "Bora!" por uns segundos e some. Confere pelo horário, porque a espera para com o celular dormindo.
        relogioDescanso = escopo.launch {
            while (agora() < d.fim + BORA) delay((d.fim + BORA - agora()).coerceIn(1, 1000))
            mudar { copy(descanso = null) }
            gravar { gravarDescanso(null) }
        }
    }

    fun pararDescanso() = descansar(null)
    fun ajustarDescanso(segundos: Int) {
        atual.descanso?.let { descansar(it.ajustar(segundos, agora())) }
    }

    // ---------- Ajustes, alternativas e animações ----------

    private fun configurar(config: Config) {
        mudar { copy(config = config) }
        gravar { gravarConfig(config) }
    }

    fun mudarDescanso(segundos: Int) = configurar(atual.config.copy(descanso = segundos))
    fun mudarNotificar(ligado: Boolean) = configurar(atual.config.copy(notificar = ligado))
    fun mudarPrimeiraSemana(ligada: Boolean) =
        configurar(atual.config.copy(primeiraSemana = ligada, primeiraSemanaDesde = if (ligada) agora() else null))

    fun mudarTema(tema: Tema) {
        mudar { copy(tema = tema) }
        gravar { gravarTema(tema) }
    }

    fun escolherVariante(slotId: String, id: String) {
        val novas = atual.variantes + (slotId to id)
        mudar { copy(variantes = novas) }
        gravar { gravarVariantes(novas) }
    }

    // O arquivo que deixa de ser usado é apagado depois, por Midia.limpar.
    private fun mudarAnimacao(exId: String, regra: (EscolhaAnimacao?) -> EscolhaAnimacao) = guardarAnimacoes(atual.animacoes + (exId to regra(atual.animacoes[exId])))

    private fun guardarAnimacoes(novas: Map<String, EscolhaAnimacao>) {
        mudar { copy(animacoes = novas) }
        gravar { gravarAnimacoes(novas) }
    }

    /** Sem `banco`, o exercício fica sem animação, só com "Ver vídeo". */
    fun escolherAnimacao(exId: String, banco: String?) =
        mudarAnimacao(exId) { EscolhaAnimacao(if (banco == null) EscolhaAnimacao.SEM else EscolhaAnimacao.CONFIRMADO, banco, link = it?.link) }

    /** Foto ou vídeo da pessoa, já guardado na pasta de mídia. */
    fun usarArquivo(exId: String, arquivo: String, fim: String? = null) = mudarAnimacao(exId) { EscolhaAnimacao(arquivo = arquivo, arquivo2 = fim, link = it?.link) }

    fun mudarLink(exId: String, link: String?) = mudarAnimacao(exId) { (it ?: EscolhaAnimacao(EscolhaAnimacao.PADRAO)).copy(link = link) }

    // ---------- Plano e perfil ----------

    fun editarPlano(regra: (Plano) -> Plano) {
        val novo = regra(atual.plano)
        if (novo == atual.plano) return
        mudar { copy(plano = novo) }
        gravar { gravarPlano(novo) }
    }

    fun editarTreino(id: String, regra: (Treino) -> Treino) = editarPlano { it.mudarTreino(id, regra) }
    fun mudarRegras(regras: List<Regra>) = editarPlano { it.copy(regras = regras) }
    fun usarModelo() = editarPlano { modelo }

    /** O treino em andamento não pode sumir de baixo da pessoa. */
    fun apagarTreino(id: String): Boolean {
        if (atual.ativa?.treino == id) return false
        editarPlano { it.semTreino(id) }
        return true
    }

    fun mudarPerfil(perfil: Perfil) {
        mudar { copy(perfil = perfil) }
        gravar { gravarPerfil(perfil) }
    }

    /** Treinos de outra pessoa ou da IA. O histórico e as regras de quem recebe não mudam. Devolve o erro, se houver. */
    fun receberTreinos(t: TreinosDeFora, trocar: Boolean): String? {
        if (trocar && atual.ativa != null) return "Conclua ou descarte o treino em andamento antes de trocar."
        val base = if (trocar) atual.plano.copy(treinos = emptyList()) else atual.plano
        val novo = base.juntar(t.treinos) ?: return "Passa do limite de treinos. Apague algum ou troque os seus por estes."
        editarPlano { novo }
        // Quem recebe não perde a própria foto ou vídeo para uma escolha sem arquivo.
        guardarAnimacoes(atual.animacoes + t.animacoes.filter { (id, a) -> a.arquivo != null || atual.animacoes[id]?.arquivo == null })
        return null
    }

    // ---------- Backup ----------

    fun dados() = atual.run { Dados(sessoes, ativa, animacoes, variantes, config, plano, perfil) }

    suspend fun restaurar(d: Dados): Boolean {
        if (!esperarGravacao { substituirTudo(d) }) return false
        descansar(null)
        mudar {
            copy(sessoes = d.sessoes, ativa = d.ativa, animacoes = d.animacoes, variantes = d.variantes, config = d.config, plano = d.plano ?: modelo, perfil = d.perfil)
        }
        return true
    }

    private companion object {
        const val BORA = 4000L
    }
}
