package com.kelven.kfit.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kelven.kfit.LocalLoja
import com.kelven.kfit.dados.Estado
import com.kelven.kfit.dominio.MAX_TREINOS
import com.kelven.kfit.dominio.Plano
import com.kelven.kfit.dominio.duplicarTreino
import com.kelven.kfit.dominio.moverExercicio
import com.kelven.kfit.dominio.moverTreino
import com.kelven.kfit.dominio.novoTreino
import com.kelven.kfit.dominio.textoFaixa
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
import com.kelven.kfit.ui.LinhaMenu
import com.kelven.kfit.ui.Secao
import com.kelven.kfit.ui.Tela
import com.kelven.kfit.ui.Vazio
import com.kelven.kfit.ui.area
import com.kelven.kfit.ui.cores
import com.kelven.kfit.ui.superficie

internal fun exercicios(n: Int) = if (n == 1) "1 exercício" else "$n exercícios"

/** Para onde as telas de montar treino levam. */
class CaminhosDoEditor(
    val treino: (String) -> Unit,
    val exercicio: (String, Int) -> Unit,
    val adicionar: (String) -> Unit,
    val importar: () -> Unit,
    val ia: () -> Unit,
    val compartilhar: () -> Unit,
)

@Composable
fun TelaMeusTreinos(estado: Estado, aoVoltar: () -> Unit, ir: CaminhosDoEditor) {
    val loja = LocalLoja.current
    val treinos = estado.plano.treinos
    /** Cria e já abre. */
    fun criar(como: Plano.() -> Pair<Plano, String>?) {
        val (plano, id) = estado.plano.como() ?: return loja.recado("O limite é de $MAX_TREINOS treinos.")
        loja.editarPlano { plano }
        ir.treino(id)
    }
    Tela("Meus treinos", aoVoltar, rodape = { Botao("Novo treino", grande = true, icone = Icone.Mais) { criar { novoTreino() } } }) {
        if (treinos.isEmpty()) Vazio("Nenhum treino ainda. Crie um, peça para uma IA ou importe o de alguém.")
        else Info("São feitos nesta ordem, um depois do outro, e depois volta ao primeiro.")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            treinos.forEachIndexed { i, t ->
                CorDoTreino(t.id) {
                    LinhaMovel(t.nome, exercicios(t.exercicios.size), i, treinos.size, { loja.editarPlano { p -> p.moverTreino(t.id, it) } }, { ir.treino(t.id) }) { Letreiro(t.id) }
                }
            }
        }
        Secao("Trazer e enviar")
        LinhaMenu(Icone.Ideia, "Montar com uma IA", "Copie o pedido, cole na IA que você usa e traga a resposta", aoTocar = ir.ia)
        LinhaMenu(Icone.Receber, "Importar treino", "Um arquivo que alguém mandou para você", aoTocar = ir.importar)
        if (treinos.any { it.exercicios.isNotEmpty() }) LinhaMenu(Icone.Enviar, "Compartilhar treino", "Mande para outra pessoa, sem o seu histórico", aoTocar = ir.compartilhar)
    }
}

/** A letra do treino na cor dele. */
@Composable
internal fun Letreiro(letra: String) = Box(Modifier.size(34.dp).clip(Canto.pequeno).background(area.degrade), contentAlignment = Alignment.Center) {
    Text(letra, fontWeight = FontWeight.Bold, color = Color.White)
}

/** Linha que abre ao tocar e muda de lugar pelas setas. */
@Composable
internal fun LinhaMovel(titulo: String, detalhe: String, i: Int, total: Int, aoMover: (Int) -> Unit, aoAbrir: () -> Unit, inicio: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().superficie().clickable(role = Role.Button, onClick = aoAbrir).heightIn(min = 56.dp).padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        inicio?.invoke()
        Column(Modifier.weight(1f).padding(start = if (inicio != null) 12.dp else 0.dp, end = 12.dp)) {
            Text(titulo, style = Letra.forte)
            if (detalhe.isNotEmpty()) Text(detalhe, style = Letra.legenda, color = cores.texto3)
        }
        if (total > 1) {
            Seta(Icone.Subir, "Subir $titulo", i > 0) { aoMover(-1) }
            Seta(Icone.Descer, "Descer $titulo", i < total - 1) { aoMover(1) }
        }
    }
}

@Composable
private fun Seta(icone: Icone, nome: String, ligada: Boolean, aoTocar: () -> Unit) = Box(
    Modifier.clip(Canto.pilula).clickable(ligada, role = Role.Button, onClick = aoTocar).semantics { contentDescription = nome }.size(44.dp).alpha(if (ligada) 1f else 0.25f),
    contentAlignment = Alignment.Center,
) { Desenho(icone, tamanho = 20.dp, cor = cores.texto2) }

@Composable
fun TelaEditarTreino(id: String, estado: Estado, aoVoltar: () -> Unit, ir: CaminhosDoEditor) {
    val loja = LocalLoja.current
    val treino = estado.plano.treinoPorId(id)
    if (treino == null) {
        Tela("Treino", aoVoltar) { Vazio("Esse treino não existe mais.") }
        return
    }
    var apagando by rememberSaveable { mutableStateOf(false) }
    // Texto próprio: apagar tudo para escrever de novo não pode gravar um nome vazio.
    var nome by rememberSaveable { mutableStateOf(treino.nome) }
    var cardio by rememberSaveable { mutableStateOf(treino.cardio) }
    val lista = treino.resolver(emptyMap())

    Tela(
        "Editar treino", aoVoltar, id, direita = { Letreiro(id) },
        rodape = {
            if (lista.isNotEmpty()) Botao("Pronto", Modifier.weight(1f), Estilo.Fraco, grande = true, aoTocar = aoVoltar)
            Botao("Adicionar", Modifier.weight(1.4f), grande = true, icone = Icone.Mais.takeIf { lista.isEmpty() }) { ir.adicionar(id) }
        },
    ) {
        CampoTexto(nome, "Nome", exemplo = treino.nome) { novo ->
            nome = novo.take(40)
            if (nome.isNotBlank()) loja.editarTreino(id) { it.copy(nome = nome.trim()) }
        }
        Secao("Exercícios")
        if (lista.isEmpty()) Info("Toque em Adicionar para escolher os exercícios.")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            lista.forEachIndexed { i, ex ->
                val outras = treino.exercicios[i].alternativas.size
                val detalhe = "${ex.series} × ${textoFaixa(ex)}" + if (outras > 0) ", com ${if (outras == 1) "1 alternativa" else "$outras alternativas"}" else ""
                LinhaMovel(ex.nome, detalhe, i, lista.size, { loja.editarTreino(id) { t -> t.moverExercicio(i, it) } }, { ir.exercicio(id, i) })
            }
        }
        CampoTexto(cardio, "Cardio no fim (opcional)", exemplo = "Ex.: bike leve 10 min") { novo ->
            cardio = novo.take(80)
            loja.editarTreino(id) { it.copy(cardio = cardio.trim()) }
        }
        Row {
            Botao("Duplicar", Modifier.weight(1f), Estilo.Texto, icone = Icone.Copiar) {
                val copia = estado.plano.duplicarTreino(id)
                if (copia == null) loja.recado("O limite é de $MAX_TREINOS treinos.")
                else {
                    loja.editarPlano { copia.first }
                    loja.recado("Cópia criada: ${copia.first.treinos.last().nome}.")
                }
            }
            Botao("Apagar", Modifier.weight(1f), Estilo.Texto, icone = Icone.Lixeira) { apagando = true }
        }
    }
    if (apagando) Confirmar(
        "Apagar ${treino.nome}?", "O treino sai da sequência. O que você já fez continua no histórico.", "Apagar", perigo = true, aoFechar = { apagando = false },
        aoSim = { if (loja.apagarTreino(id)) aoVoltar() else loja.recado("Esse treino está em andamento. Conclua ou descarte antes.") },
    )
}
