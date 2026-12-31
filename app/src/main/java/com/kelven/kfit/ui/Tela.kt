package com.kelven.kfit.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kelven.kfit.LocalLoja

val LarguraMaxima = 520.dp

enum class Aba(val nome: String, val icone: Icone) {
    Treino("Treino", Icone.Treino), Historico("Histórico", Icone.Historico), Regras("Regras", Icone.Regras), Ajustes("Ajustes", Icone.Ajustes)
}

/** Duas luzes paradas atrás de tudo. */
@Composable
fun Modifier.fundoDoApp(): Modifier {
    val (fundo, luz1, luz2) = Triple(cores.fundo, cores.luz1, cores.luz2)
    return drawBehind {
        drawRect(fundo)
        fun luz(cor: Color, centro: Offset, raio: Float) = drawRect(Brush.radialGradient(0f to cor, 0.7f to Color.Transparent, center = centro, radius = raio))
        luz(luz1, Offset(size.width * 0.9f, -96.dp.toPx()), 430.dp.toPx())
        luz(luz2, Offset(-96.dp.toPx(), size.height), 390.dp.toPx())
    }
}

/**
 * Moldura de toda tela: topo, conteúdo que rola e, embaixo, descanso, ação principal e abas.
 * `aoVoltar` nulo = sem seta. `rolagem` nula = a tela traz a própria lista.
 */
@Composable
fun Tela(
    titulo: String? = null,
    aoVoltar: (() -> Unit)? = null,
    cor: String? = null,
    marca: Boolean = false,
    aba: Aba? = null,
    aoTrocarAba: (Aba) -> Unit = {},
    direita: @Composable RowScope.() -> Unit = {},
    rodape: (@Composable RowScope.() -> Unit)? = null,
    rolagem: ScrollState? = rememberScrollState(),
    conteudo: @Composable ColumnScope.() -> Unit,
) = CorDoTreino(cor) {
    val loja = LocalLoja.current
    val estado by loja.estado.collectAsState()
    Column(Modifier.fillMaxSize().fundoDoApp(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (titulo != null || marca) {
            Box(Modifier.fillMaxWidth().background(cores.vidro).statusBarsPadding(), contentAlignment = Alignment.Center) {
                Row(
                    Modifier.widthIn(max = LarguraMaxima).fillMaxWidth().heightIn(min = 54.dp).padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (marca) {
                        Image(MarcaKFit, null, Modifier.size(28.dp))
                        Text("K-Fit", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                    if (aoVoltar != null) BotaoRedondo(Icone.Voltar, "Voltar", aoTocar = aoVoltar)
                    if (titulo != null) Text(titulo, Modifier.weight(1f).semantics { heading() }, style = Letra.titulo, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    direita()
                }
            }
        }
        Column(
            Modifier.weight(1f).widthIn(max = LarguraMaxima).fillMaxWidth()
                .then(if (rolagem != null) Modifier.verticalScroll(rolagem) else Modifier)
                .then(if (titulo == null && !marca) Modifier.statusBarsPadding() else Modifier)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = if (rolagem != null) 28.dp else 0.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp), content = conteudo,
        )
        val descanso = estado.descanso
        val temRodape = rodape != null || aba != null || descanso != null
        Column(
            Modifier.fillMaxWidth()
                .then(if (temRodape) Modifier.background(cores.vidro) else Modifier)
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (temRodape) Box(Modifier.fillMaxWidth().height(1.dp).background(cores.bordaCartao))
            Column(Modifier.widthIn(max = LarguraMaxima)) {
                if (descanso != null) BarraDescanso(descanso, loja::ajustarDescanso, loja::pararDescanso)
                if (rodape != null) Row(Modifier.padding(horizontal = 16.dp, vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), content = rodape)
                if (aba != null) Abas(aba, aoTrocarAba)
            }
        }
    }
}

@Composable
private fun Abas(atual: Aba, aoTrocar: (Aba) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(8.dp, 4.dp, 8.dp, 6.dp)) {
        for (a in Aba.entries) {
            val ligada = a == atual
            Column(
                Modifier.weight(1f).clip(Canto.botao).selectable(ligada, role = Role.Tab) { if (!ligada) aoTrocar(a) }.heightIn(min = 50.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
            ) {
                Box(
                    Modifier.size(50.dp, 26.dp).clip(Canto.pilula).background(if (ligada) area.texto.copy(alpha = 0.18f) else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) { Desenho(a.icone, tamanho = 20.dp, cor = if (ligada) area.texto else cores.texto3) }
                Text(a.nome, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, color = if (ligada) cores.texto else cores.texto3)
            }
        }
    }
}
