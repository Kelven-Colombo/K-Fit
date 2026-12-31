package com.kelven.kfit.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kelven.kfit.LocalLoja
import com.kelven.kfit.dados.Estado
import com.kelven.kfit.dominio.Entrada
import com.kelven.kfit.dominio.Plano
import com.kelven.kfit.dominio.Sessao
import com.kelven.kfit.dominio.dataCurta
import com.kelven.kfit.dominio.dataLonga
import com.kelven.kfit.dominio.historicoDe
import com.kelven.kfit.dominio.minutos
import com.kelven.kfit.dominio.seriesFeitas
import com.kelven.kfit.dominio.textoQtd
import com.kelven.kfit.dominio.textoSeries
import com.kelven.kfit.ui.Aba
import com.kelven.kfit.ui.Botao
import com.kelven.kfit.ui.Canto
import com.kelven.kfit.ui.Confirmar
import com.kelven.kfit.ui.CorDoTreino
import com.kelven.kfit.ui.Desenho
import com.kelven.kfit.ui.Estilo
import com.kelven.kfit.ui.Grafico
import com.kelven.kfit.ui.Grupo
import com.kelven.kfit.ui.Icone
import com.kelven.kfit.ui.Info
import com.kelven.kfit.ui.Letra
import com.kelven.kfit.ui.Opcoes
import com.kelven.kfit.ui.Ponto
import com.kelven.kfit.ui.Secao
import com.kelven.kfit.ui.Tela
import com.kelven.kfit.ui.Vazio
import com.kelven.kfit.ui.area
import com.kelven.kfit.ui.cores
import com.kelven.kfit.ui.superficie
import kotlinx.coroutines.launch

private enum class Lista(val nome: String) { Exercicios("Exercícios"), Treinos("Treinos") }
private class Recente(val id: String, val entrada: Entrada, val treino: String, val quando: Long)

/** O nome do dia do treino: o plano pode ter mudado depois. */
internal fun Plano.nomeDo(s: Sessao) = s.nomeTreino ?: treinoPorId(s.treino)?.nome ?: "Treino ${s.treino}"

@Composable
fun TelaHistorico(plano: Plano, estado: Estado, aoTrocarAba: (Aba) -> Unit, aoAbrirExercicio: (String) -> Unit, aoAbrirSessao: (String) -> Unit) {
    var lista by rememberSaveable { mutableStateOf(Lista.Exercicios) }
    val sessoes = remember(estado.sessoes) { estado.sessoes.asReversed() }
    // Cada exercício uma vez, com o treino mais recente dele.
    val exercicios = remember(sessoes) {
        sessoes.flatMap { s -> s.entradas.map { (id, e) -> Recente(id, e, s.treino, s.quando) } }.distinctBy { it.id }
    }
    Tela("Histórico", aba = Aba.Historico, aoTrocarAba = aoTrocarAba, rolagem = null) {
        if (sessoes.isEmpty()) {
            Vazio("Nada por aqui ainda. Conclua um treino e ele aparece nesta tela, com o gráfico de cada exercício.")
            return@Tela
        }
        Opcoes(Lista.entries, lista, { it.nome }) { lista = it }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (lista) {
                Lista.Exercicios -> items(exercicios, key = { it.id }) {
                    Linha(it.treino, it.entrada.nome, "${dataCurta(it.quando)}: ${textoSeries(it.entrada)}") { aoAbrirExercicio(it.id) }
                }
                Lista.Treinos -> items(sessoes, key = { it.id }) { s ->
                    val detalhe = textoQtd(s.seriesFeitas) + (if (s.cardio) ", cardio" else "") + (if (s.obs.isNotEmpty()) ". ${s.obs}" else "")
                    Linha(s.treino, "${plano.nomeDo(s)}, ${dataCurta(s.quando)}", detalhe) { aoAbrirSessao(s.id) }
                }
            }
        }
    }
}

@Composable
private fun Linha(treino: String, titulo: String, detalhe: String, aoTocar: () -> Unit) = CorDoTreino(treino) {
    Row(
        Modifier.fillMaxWidth().superficie().clickable(role = Role.Button, onClick = aoTocar).heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(34.dp).clip(Canto.pequeno).background(area.degrade), contentAlignment = Alignment.Center) {
            Text(treino, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Column(Modifier.weight(1f)) {
            Text(titulo, style = Letra.forte)
            Text(detalhe, style = Letra.legenda, color = cores.texto3, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Desenho(Icone.Seguir, tamanho = 20.dp, cor = cores.texto3)
    }
}

/** Linhas "à esquerda o quê, à direita quanto". */
@Composable
private fun Registros(linhas: List<Pair<String, String>>) {
    Column(Modifier.fillMaxWidth().superficie().padding(horizontal = 14.dp, vertical = 2.dp)) {
        linhas.forEachIndexed { i, (nome, valor) ->
            if (i > 0) Box(Modifier.fillMaxWidth().heightIn(min = 1.dp).background(cores.bordaCartao))
            Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(nome, Modifier.weight(1f), color = cores.texto3)
                Text(valor, Modifier.weight(1.4f), style = Letra.numero, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
            }
        }
    }
}

@Composable
fun TelaHistoricoExercicio(id: String, estado: Estado, aoVoltar: () -> Unit) {
    // Exercício que virou de tempo (ou deixou de ser): no gráfico, só o tipo de agora.
    val registros = remember(estado.sessoes, id) { historicoDe(estado.sessoes, id).let { l -> l.filter { it.entrada.tempo == l.last().entrada.tempo } } }
    val ultimo = registros.lastOrNull()
    if (ultimo == null) {
        Tela("Histórico", aoVoltar) { Vazio("Sem registros deste exercício.") }
        return
    }
    val tempo = ultimo.entrada.tempo
    val pontos = remember(registros) { registros.mapNotNull { r -> r.carga?.let { Ponto(r.sessao.quando, it) } } }
    Tela(ultimo.entrada.nome, aoVoltar, ultimo.sessao.treino) {
        if (pontos.isEmpty()) Info("Nenhuma carga anotada até agora.")
        else Grupo(if (tempo) "Maior tempo por treino (s)" else "Maior carga por treino (kg)") {
            Grafico(pontos, if (tempo) "s" else "kg")
            if (pontos.size == 1) Info("A linha aparece a partir do segundo registro.")
        }
        Secao("Registros")
        Registros(registros.asReversed().map { dataCurta(it.sessao.quando) to textoSeries(it.entrada) })
    }
}

@Composable
fun TelaSessao(plano: Plano, id: String, estado: Estado, aoVoltar: () -> Unit) {
    val loja = LocalLoja.current
    val escopo = rememberCoroutineScope()
    var apagando by rememberSaveable { mutableStateOf(false) }
    var ultima by remember { mutableStateOf<Sessao?>(null) }
    estado.sessoes.find { it.id == id }?.let { ultima = it }
    val s = ultima
    if (s == null) {
        Tela("Treino", aoVoltar) { Vazio("Esse treino foi apagado.") }
        return
    }
    Tela(plano.nomeDo(s), aoVoltar, s.treino) {
        Info("${dataLonga(s.quando)}, ${minutos(s)} min${if (s.primeiraSemana) ", primeira semana" else ""}")
        val temCardio = s.cardio || !plano.treinoPorId(s.treino)?.cardio.isNullOrBlank()
        Registros(s.entradas.values.map { it.nome to textoSeries(it) } + if (temCardio) listOf("Cardio" to if (s.cardio) "feito" else "não feito") else emptyList())
        if (s.obs.isNotEmpty()) Grupo("Observação") { Text(s.obs) }
        Botao("Apagar este treino", estilo = Estilo.Texto) { apagando = true }
    }
    if (apagando) {
        Confirmar(
            "Apagar treino?", "Ele sai do histórico e dos gráficos. A sequência é recalculada pelo treino anterior.", "Apagar", perigo = true,
            aoFechar = { apagando = false }, aoSim = { escopo.launch { loja.apagarSessao(s.id); aoVoltar() } },
        )
    }
}
