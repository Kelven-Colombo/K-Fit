package com.kelven.kfit.telas

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kelven.kfit.LocalLoja
import com.kelven.kfit.dados.Estado
import com.kelven.kfit.dominio.Plano
import com.kelven.kfit.dominio.Progresso
import com.kelven.kfit.dominio.progresso
import com.kelven.kfit.ui.Botao
import com.kelven.kfit.ui.CampoTexto
import com.kelven.kfit.ui.Canto
import com.kelven.kfit.ui.Confirmar
import com.kelven.kfit.ui.CorDoTreino
import com.kelven.kfit.ui.Desenho
import com.kelven.kfit.ui.Estilo
import com.kelven.kfit.ui.Icone
import com.kelven.kfit.ui.Info
import com.kelven.kfit.ui.Letra
import com.kelven.kfit.ui.ListaDeExercicios
import com.kelven.kfit.ui.Saida
import com.kelven.kfit.ui.Tela
import com.kelven.kfit.ui.Vazio
import com.kelven.kfit.ui.area
import com.kelven.kfit.ui.cores
import com.kelven.kfit.ui.superficie
import kotlinx.coroutines.launch

private enum class Pergunta { Fim, Descartar }

@Composable
fun TelaTreino(plano: Plano, estado: Estado, aoVoltar: () -> Unit, aoAbrirExercicio: (String, Int) -> Unit, aoTerminar: (String) -> Unit) {
    val loja = LocalLoja.current
    val escopo = rememberCoroutineScope()
    var pergunta by rememberSaveable { mutableStateOf<Pergunta?>(null) }
    // Ao concluir ou descartar, a tela ainda aparece um instante enquanto sai.
    var ultima by remember { mutableStateOf(estado.ativa) }
    if (estado.ativa != null) ultima = estado.ativa
    val ativa = ultima
    val treino = plano.treinoPorId(ativa?.treino)
    if (ativa == null || treino == null) {
        Tela("Treino", aoVoltar) { Vazio("Nenhum treino em andamento.") }
        return
    }
    val p = progresso(ativa.entradas, ativa.primeiraSemana, treino.resolver(estado.variantes))
    val terminar: () -> Unit = { escopo.launch { loja.concluirTreino()?.let(aoTerminar) } }

    Tela(
        treino.nome, aoVoltar, treino.id,
        direita = { Text("${p.feito}/${p.total}", style = Letra.secao.copy(fontFeatureSettings = "tnum"), color = cores.texto3) },
        rodape = {
            Botao("Concluir treino", grande = true, estilo = if (p.feito < p.total) Estilo.Fraco else Estilo.Principal) {
                when {
                    p.feito == 0 -> loja.recado("Marque pelo menos uma série antes de concluir.")
                    p.feito < p.total -> pergunta = Pergunta.Fim
                    else -> terminar()
                }
            }
        },
    ) {
        val parte by animateFloatAsState(p.parte, tween(450, easing = Saida), label = "progresso")
        Box(
            Modifier.fillMaxWidth().height(7.dp).clip(Canto.pilula).background(cores.neutroFundo)
                .semantics { contentDescription = "Séries feitas"; progressBarRangeInfo = ProgressBarRangeInfo(p.parte, 0f..1f) },
        ) { Box(Modifier.fillMaxHeight().fillMaxWidth(parte).clip(Canto.pilula).background(Brush.horizontalGradient(listOf(area.cor1, cores.brilho)))) }

        if (ativa.primeiraSemana) Info("Primeira semana: até 2 séries por exercício.")
        ListaDeExercicios(treino, estado) { aoAbrirExercicio(treino.id, it) }
        if (treino.cardio.isNotBlank()) Cardio(treino.cardio, ativa.cardio) { loja.marcarCardio(it) }
        Observacao(ativa.obs) { loja.anotar(it) }
        Botao("Descartar este treino", estilo = Estilo.Texto) { pergunta = Pergunta.Descartar }
    }
    CorDoTreino(treino.id) { Perguntas(pergunta, p, { pergunta = null }, terminar) { loja.descartar(); aoVoltar() } }
}

@Composable
private fun Perguntas(pergunta: Pergunta?, p: Progresso, aoFechar: () -> Unit, aoTerminar: () -> Unit, aoDescartar: () -> Unit) {
    when (pergunta) {
        Pergunta.Fim -> Confirmar(
            "Concluir assim mesmo?",
            "Você fez ${p.feito} de ${p.total} séries. O que foi marcado fica salvo, e o próximo treino passa a ser o seguinte da sequência.",
            "Concluir treino", aoFechar = aoFechar, aoSim = aoTerminar,
        )
        Pergunta.Descartar -> Confirmar(
            "Descartar treino?", "As séries marcadas hoje serão apagadas e a sequência não muda.", "Descartar", perigo = true,
            aoFechar = aoFechar, aoSim = aoDescartar,
        )
        null -> Unit
    }
}

@Composable
private fun Cardio(nome: String, feito: Boolean, aoMudar: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().superficie().toggleable(feito, role = Role.Checkbox, onValueChange = aoMudar).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(38.dp).clip(Canto.botao).background(if (feito) cores.ok else Color.Transparent).border(2.dp, if (feito) cores.ok else cores.texto3, Canto.botao),
            contentAlignment = Alignment.Center,
        ) { if (feito) Desenho(Icone.Certo, tamanho = 26.dp, cor = cores.sobreOk) }
        Column {
            Text(nome, style = Letra.forte)
            Text("Cardio", style = Letra.legenda, color = cores.texto3)
        }
    }
}

@Composable
private fun Observacao(valor: String, aoMudar: (String) -> Unit) {
    // Texto próprio: esperar a volta pela Loja faria o cursor pular.
    var texto by rememberSaveable { mutableStateOf(valor) }
    CampoTexto(texto, "Observação do treino", exemplo = "Ex.: senti enjoo, lombar incomodou", linhas = 3) { texto = it; aoMudar(it) }
}
