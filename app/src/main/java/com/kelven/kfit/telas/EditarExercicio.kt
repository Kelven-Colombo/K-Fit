package com.kelven.kfit.telas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kelven.kfit.LocalLoja
import com.kelven.kfit.dados.Estado
import com.kelven.kfit.dominio.ItemPlano
import com.kelven.kfit.dominio.MAX_REPS
import com.kelven.kfit.dominio.MAX_SEGUNDOS
import com.kelven.kfit.dominio.MAX_SERIES
import com.kelven.kfit.dominio.mudarExercicio
import com.kelven.kfit.dominio.mudarFaixa
import com.kelven.kfit.dominio.mudarTipo
import com.kelven.kfit.dominio.semAlternativa
import com.kelven.kfit.dominio.semExercicio
import com.kelven.kfit.ui.Botao
import com.kelven.kfit.ui.BotaoRedondo
import com.kelven.kfit.ui.CampoTexto
import com.kelven.kfit.ui.Chave
import com.kelven.kfit.ui.Confirmar
import com.kelven.kfit.ui.Estilo
import com.kelven.kfit.ui.Grupo
import com.kelven.kfit.ui.Icone
import com.kelven.kfit.ui.Info
import com.kelven.kfit.ui.Letra
import com.kelven.kfit.ui.LinhaMenu
import com.kelven.kfit.ui.Opcoes
import com.kelven.kfit.ui.Passo
import com.kelven.kfit.ui.Tela
import com.kelven.kfit.ui.Vazio

/** Cada mudança já fica salva: não há botão de salvar para esquecer. */
@Composable
fun TelaEditarExercicio(treinoId: String, i: Int, estado: Estado, aoVoltar: () -> Unit, aoImagem: () -> Unit, aoTrocar: () -> Unit, aoAlternativa: () -> Unit) {
    val loja = LocalLoja.current
    val item = estado.plano.treinoPorId(treinoId)?.exercicios?.getOrNull(i)
    if (item == null) {
        Tela("Exercício", aoVoltar) { Vazio("Esse exercício não existe mais no plano.") }
        return
    }
    val mudar = { regra: (ItemPlano) -> ItemPlano -> loja.editarTreino(treinoId) { it.mudarExercicio(i, regra) } }
    var tirando by rememberSaveable { mutableStateOf(false) }
    // A chave é o id: trocar por outro exercício recomeça os campos.
    var nome by rememberSaveable(item.id) { mutableStateOf(item.nome.orEmpty()) }
    var dica by rememberSaveable(item.id) { mutableStateOf(item.dica.orEmpty()) }

    Tela("Editar exercício", aoVoltar, treinoId, rodape = { Botao("Pronto", grande = true, aoTocar = aoVoltar) }) {
        CampoTexto(nome, "Nome", exemplo = item.nome.orEmpty()) { novo ->
            nome = novo.take(80)
            if (nome.isNotBlank()) mudar { it.copy(nome = nome.trim()) }
        }
        Info("Mudar o nome mantém o histórico. Se o exercício for outro, use “Trocar por outro”.")
        CampoTexto(dica, "Dica (opcional)", exemplo = "Ex.: banco na posição 4", linhas = 2) { novo ->
            dica = novo.take(200)
            mudar { it.copy(dica = dica.trim()) }
        }
        QuantoFazer(item, mudar)
        Grupo("Alternativas") {
            Info("Para quando o aparelho está ocupado. Cada uma tem o próprio histórico.")
            for (a in item.alternativas) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(a.nome.orEmpty(), Modifier.weight(1f), style = Letra.forte)
                BotaoRedondo(Icone.Fechar, "Tirar ${a.nome}") { mudar { it.semAlternativa(a.id) } }
            }
            Botao("Adicionar alternativa", estilo = Estilo.Fraco, icone = Icone.Mais, aoTocar = aoAlternativa)
        }
        LinhaMenu(Icone.Galeria, "Foto, vídeo ou link", "Filme o aparelho da sua academia ou escolha do app", aoTocar = aoImagem)
        LinhaMenu(Icone.Trocar, "Trocar por outro", "Fica no mesmo lugar do treino", aoTocar = aoTrocar)
        Botao("Tirar do treino", estilo = Estilo.Texto, icone = Icone.Lixeira) { tirando = true }
    }
    if (tirando) Confirmar(
        "Tirar ${item.nome}?", "Ele sai deste treino. O que você já fez continua no histórico.", "Tirar", perigo = true, aoFechar = { tirando = false },
        aoSim = { aoVoltar(); loja.editarTreino(treinoId) { it.semExercicio(i) } },
    )
}

private enum class Tipo(val nome: String) { Reps("Repetições"), Tempo("Tempo") }

@Composable
private fun QuantoFazer(item: ItemPlano, mudar: ((ItemPlano) -> ItemPlano) -> Unit) = Grupo("Quanto fazer") {
    val tempo = item.tipo == ItemPlano.TEMPO
    val (min, max) = item.faixa ?: listOf(8, 12)
    // O que a pessoa quis em cada ponta: digitar "1" a caminho de "12" não pode puxar a outra de vez.
    var querMin by rememberSaveable(item.id, tempo) { mutableIntStateOf(min) }
    var querMax by rememberSaveable(item.id, tempo) { mutableIntStateOf(max) }
    val unidade = if (tempo) "segundos" else "reps"
    val limite = (if (tempo) MAX_SEGUNDOS else MAX_REPS).toDouble()
    val passo = if (tempo) 5.0 else 1.0

    Opcoes(Tipo.entries, if (tempo) Tipo.Tempo else Tipo.Reps, { it.nome }) { t -> if ((t == Tipo.Tempo) != tempo) mudar { it.mudarTipo(t == Tipo.Tempo) } }
    Rotulado("Séries") { Passo("séries", item.series?.toDouble(), 1.0, decimal = false, min = 1.0, max = MAX_SERIES.toDouble()) { n -> if (n != null) mudar { it.copy(series = n.toInt()) } } }
    Rotulado("Mínimo") {
        Passo(unidade, min.toDouble(), passo, decimal = false, min = 1.0, max = limite) { n ->
            if (n != null) { querMin = n.toInt(); mudar { it.mudarFaixa(querMin, maxOf(querMin, querMax)) } }
        }
    }
    Rotulado("Máximo") {
        Passo(unidade, max.toDouble(), passo, decimal = false, min = 1.0, max = limite) { n ->
            if (n != null) { querMax = n.toInt(); mudar { it.mudarFaixa(minOf(querMin, querMax), querMax) } }
        }
    }
    Info("Quando fizer o máximo em todas as séries, o app sugere ${if (tempo) "aumentar o tempo" else "subir o peso"}.")
    if (!tempo) Rotulado("Quanto sobe por vez") {
        Passo("kg", item.passo ?: 2.5, 0.5, decimal = true, min = 0.5, max = 50.0) { n -> if (n != null) mudar { it.copy(passo = n) } }
    }
    Chave("Um lado de cada vez", "Mostra “cada lado” no treino", item.cadaLado == true) { ligado -> mudar { it.copy(cadaLado = ligado.takeIf { l -> l }) } }
}

@Composable
private fun Rotulado(nome: String, campo: @Composable () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(nome, style = Letra.forte)
    campo()
}
