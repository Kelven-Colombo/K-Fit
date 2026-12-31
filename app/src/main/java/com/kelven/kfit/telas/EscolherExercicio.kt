package com.kelven.kfit.telas

import androidx.annotation.Keep
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kelven.kfit.KFitApp
import com.kelven.kfit.LocalLoja
import com.kelven.kfit.dados.Estado
import com.kelven.kfit.dominio.Catalogo
import com.kelven.kfit.dominio.ItemCatalogo
import com.kelven.kfit.dominio.ItemPlano
import com.kelven.kfit.dominio.Treino
import com.kelven.kfit.dominio.comAlternativa
import com.kelven.kfit.dominio.comExercicio
import com.kelven.kfit.dominio.exercicioProprio
import com.kelven.kfit.dominio.tem
import com.kelven.kfit.ui.Botao
import com.kelven.kfit.ui.CampoTexto
import com.kelven.kfit.ui.Desenho
import com.kelven.kfit.ui.Ficha
import com.kelven.kfit.ui.FotosDoExercicio
import com.kelven.kfit.ui.Icone
import com.kelven.kfit.ui.Letra
import com.kelven.kfit.ui.LinhaMenu
import com.kelven.kfit.ui.Tela
import com.kelven.kfit.ui.Vazio
import com.kelven.kfit.ui.area
import com.kelven.kfit.ui.cores
import com.kelven.kfit.ui.superficie
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** `@Keep`: a rota acha este enum pelo nome, que o R8 trocaria na versão final. */
@Keep
enum class Escolha(val titulo: String) { Adicionar("Adicionar exercícios"), Trocar("Trocar por"), Alternativa("Escolher alternativa") }

/** A lista de exercícios com os nomes daqui. Adicionando, dá para tocar em vários; nos outros casos, um e volta. */
@Composable
fun TelaEscolherExercicio(app: KFitApp, treinoId: String, i: Int, escolha: Escolha, estado: Estado, aoVoltar: () -> Unit, aoEditar: (Int) -> Unit) {
    val loja = LocalLoja.current
    val treino = estado.plano.treinoPorId(treinoId)
    if (treino == null) {
        Tela("Exercícios", aoVoltar) { Vazio("Esse treino não existe mais.") }
        return
    }
    var texto by rememberSaveable { mutableStateOf("") }
    var musculo by rememberSaveable { mutableStateOf<String?>(null) }
    val catalogo by produceState<Catalogo?>(null) { value = withContext(Dispatchers.Default) { app.catalogo } }

    fun por(item: ItemPlano, proprio: Boolean) {
        val novo: Treino? = when (escolha) {
            Escolha.Adicionar -> treino.comExercicio(item)
            Escolha.Trocar -> treino.comExercicio(item, i)
            Escolha.Alternativa -> treino.comAlternativa(i, item)
        }
        if (novo == null) return loja.recado("${item.nome} já está neste treino.")
        loja.editarTreino(treinoId) { novo }
        when {
            escolha != Escolha.Adicionar -> aoVoltar()
            proprio -> aoEditar(novo.exercicios.lastIndex)
        }
    }

    Tela(
        escolha.titulo, aoVoltar, treinoId, rolagem = null,
        rodape = if (escolha != Escolha.Adicionar) null else ({ Botao(if (treino.exercicios.isEmpty()) "Voltar" else "Pronto, ${exercicios(treino.exercicios.size)}", grande = true, aoTocar = aoVoltar) }),
    ) {
        CampoTexto(texto, "Buscar exercício", exemplo = "Ex.: leg press, voador, ombro", icone = Icone.Buscar, mostrarRotulo = false, busca = true) { texto = it }
        val c = catalogo ?: return@Tela
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (m in c.musculos) Ficha(m, m == musculo) { musculo = if (m == musculo) null else m }
        }
        val achados = c.buscar(texto, musculo)
        val lista = rememberLazyListState()
        LaunchedEffect(texto, musculo) { lista.scrollToItem(0) }
        LazyColumn(Modifier.fillMaxSize(), lista, contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(achados, key = { it.id }) { item -> Linha(item, treino.tem(item.id, menos = i.takeIf { escolha == Escolha.Trocar })) { por(item.paraPlano(), proprio = false) } }
            if (texto.isNotBlank() && c.comNome(texto) == null) item(key = "proprio") {
                LinhaMenu(Icone.Mais, "Criar “${texto.trim()}”", "Com esse nome, do jeito que você conhece") { por(estado.plano.exercicioProprio(texto.trim().take(80).replaceFirstChar(Char::uppercase)), proprio = true) }
            }
        }
    }
}

@Composable
private fun Linha(item: ItemCatalogo, jaTem: Boolean, aoTocar: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().superficie().clickable(role = Role.Button, onClick = aoTocar).height(IntrinsicSize.Min).heightIn(min = 62.dp).padding(end = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // matchParentSize: quem manda na altura é o texto, não a foto.
        Box(Modifier.width(76.dp).fillMaxHeight()) { FotosDoExercicio(item.banco, item.nome, Modifier.matchParentSize(), mini = true) }
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
            Text(item.nome, style = Letra.forte)
            Text("${item.musculo}, ${item.equip}", style = Letra.legenda, color = cores.texto3)
        }
        Desenho(if (jaTem) Icone.Certo else Icone.Mais, cor = if (jaTem) cores.ok else area.texto)
    }
}
