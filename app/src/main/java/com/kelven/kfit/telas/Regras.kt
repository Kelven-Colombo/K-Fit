package com.kelven.kfit.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kelven.kfit.LocalLoja
import com.kelven.kfit.dados.Estado
import com.kelven.kfit.dominio.Regra
import com.kelven.kfit.ui.Aba
import com.kelven.kfit.ui.Botao
import com.kelven.kfit.ui.BotaoRedondo
import com.kelven.kfit.ui.CampoTexto
import com.kelven.kfit.ui.Canto
import com.kelven.kfit.ui.Estilo
import com.kelven.kfit.ui.Icone
import com.kelven.kfit.ui.Info
import com.kelven.kfit.ui.Letra
import com.kelven.kfit.ui.LinhaMenu
import com.kelven.kfit.ui.Opcoes
import com.kelven.kfit.ui.Tela
import com.kelven.kfit.ui.Vazio
import com.kelven.kfit.ui.cores
import com.kelven.kfit.ui.superficie

@Composable
fun TelaRegras(estado: Estado, aoTrocarAba: (Aba) -> Unit, aoEditar: () -> Unit, aoPerguntas: () -> Unit) =
    Tela("Regras", aba = Aba.Regras, aoTrocarAba = aoTrocarAba, direita = { BotaoRedondo(Icone.Editar, "Editar regras", aoTocar = aoEditar) }) {
        val regras = estado.plano.regras
        if (regras.isEmpty()) Vazio("Nenhuma regra. Escreva as suas ou responda às perguntas para ter recomendações.")
        else Column(Modifier.fillMaxWidth().superficie().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            regras.forEachIndexed { i, r ->
                if (i > 0 && r.nivel == null) Box(Modifier.fillMaxWidth().height(1.dp).background(cores.bordaCartao))
                LinhaRegra(r)
            }
        }
        LinhaMenu(Icone.Perguntas, "Recomendações para você", "Responda o que quiser e escolha o que entra aqui", aoTocar = aoPerguntas)
    }

@Composable
private fun LinhaRegra(r: Regra) {
    val fundo = when (r.nivel) {
        Regra.PARAR -> cores.perigo
        Regra.ATENCAO -> cores.atencaoFundo
        else -> Color.Transparent
    }
    val (corTitulo, corTexto) = when (r.nivel) {
        Regra.PARAR -> Color.White to Color.White
        Regra.ATENCAO -> cores.atencaoTexto to cores.atencaoTexto
        else -> cores.texto to cores.texto2
    }
    Column(Modifier.fillMaxWidth().clip(Canto.botao).background(fundo).padding(horizontal = 12.dp, vertical = if (r.nivel == null) 4.dp else 14.dp)) {
        Text(r.titulo, Modifier.padding(bottom = 2.dp), style = Letra.cartao, color = corTitulo)
        Text(r.texto, color = corTexto)
    }
}

@Composable
fun TelaEditarRegras(estado: Estado, aoVoltar: () -> Unit, aoAbrir: (Int) -> Unit) {
    val loja = LocalLoja.current
    val regras = estado.plano.regras
    Tela("Editar regras", aoVoltar, rodape = { Botao("Nova regra", grande = true, icone = Icone.Mais) { aoAbrir(-1) } }) {
        if (regras.isEmpty()) Vazio("Nenhuma regra ainda.") else Info("Toque numa regra para mudar o texto ou apagar.")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            regras.forEachIndexed { i, r ->
                LinhaMovel(r.titulo, r.texto, i, regras.size, { passo -> loja.mudarRegras(regras.toMutableList().apply { add(i + passo, removeAt(i)) }) }, { aoAbrir(i) })
            }
        }
    }
}

private enum class Nivel(val nome: String, val valor: String?) { Normal("Normal", null), Atencao("Atenção", Regra.ATENCAO), Parar("Parar", Regra.PARAR) }

/** `i` negativo = regra nova. */
@Composable
fun TelaRegra(i: Int, estado: Estado, aoVoltar: () -> Unit) {
    val loja = LocalLoja.current
    val regras = estado.plano.regras
    val atual = regras.getOrNull(i)
    var titulo by rememberSaveable { mutableStateOf(atual?.titulo.orEmpty()) }
    var texto by rememberSaveable { mutableStateOf(atual?.texto.orEmpty()) }
    var nivel by rememberSaveable { mutableStateOf(Nivel.entries.find { it.valor == atual?.nivel } ?: Nivel.Normal) }
    Tela(
        if (i < 0) "Nova regra" else "Editar regra", aoVoltar,
        rodape = {
            Botao("Salvar", grande = true, ligado = titulo.isNotBlank() && texto.isNotBlank()) {
                val nova = Regra(titulo.trim(), texto.trim(), nivel.valor)
                loja.mudarRegras(if (i in regras.indices) regras.mapIndexed { k, r -> if (k == i) nova else r } else regras + nova)
                aoVoltar()
            }
        },
    ) {
        CampoTexto(titulo, "Título", exemplo = "Ex.: Respiração") { titulo = it.take(80) }
        CampoTexto(texto, "Texto", exemplo = "O que lembrar durante o treino", linhas = 4) { texto = it.take(500) }
        Opcoes(Nivel.entries, nivel, { it.nome }) { nivel = it }
        if (i in regras.indices) Botao("Apagar regra", estilo = Estilo.Texto, icone = Icone.Lixeira) {
            aoVoltar()
            loja.mudarRegras(regras.filterIndexed { k, _ -> k != i })
        }
    }
}
