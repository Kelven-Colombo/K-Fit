package com.kelven.kfit.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/** Cartão: fundo, contorno de 1 px e, no claro, sombra leve. */
@Composable
fun Modifier.superficie(forma: Shape = Canto.cartao, cor: Color = cores.cartao): Modifier =
    (if (cores.escuro) this else shadow(2.dp, forma, spotColor = Color(0x660F1E46), ambientColor = Color.Transparent))
        .clip(forma).background(cor).border(1.dp, cores.bordaCartao, forma)

/** Toque sem ondinha: encolhe de leve, como na família. */
fun Modifier.toque(ligado: Boolean = true, nome: String? = null, encolhe: Float = 0.97f, aoTocar: () -> Unit): Modifier = composed {
    val interacao = remember { MutableInteractionSource() }
    val apertado by interacao.collectIsPressedAsState()
    val escala by animateFloatAsState(if (apertado) encolhe else 1f, tween(120), label = "toque")
    scale(escala)
        .then(if (nome != null) Modifier.semantics { contentDescription = nome } else Modifier)
        .clickable(interacao, indication = null, enabled = ligado, role = Role.Button, onClick = aoTocar)
}

enum class Estilo { Principal, Fraco, Sim, Perigo, Texto }

@Composable
fun Botao(
    texto: String,
    modifier: Modifier = Modifier,
    estilo: Estilo = Estilo.Principal,
    grande: Boolean = false,
    icone: Icone? = null,
    detalhe: String? = null,
    ligado: Boolean = true,
    aoTocar: () -> Unit,
) {
    val forma = Canto.botao
    val fundo: Brush = when (estilo) {
        Estilo.Principal -> area.degrade
        Estilo.Fraco -> SolidColor(cores.cartaoInterno)
        Estilo.Sim -> SolidColor(cores.ok)
        Estilo.Perigo -> SolidColor(cores.perigo)
        Estilo.Texto -> SolidColor(Color.Transparent)
    }
    val cor = when (estilo) {
        Estilo.Principal, Estilo.Perigo -> Color.White
        Estilo.Fraco -> cores.texto
        Estilo.Sim -> cores.sobreOk
        Estilo.Texto -> cores.texto3
    }
    val contorno = when (estilo) {
        Estilo.Fraco -> cores.bordaCartao
        Estilo.Texto -> Color.Transparent
        else -> Color(0x2EFFFFFF)
    }
    val altura = if (grande) 54.dp else if (estilo == Estilo.Texto) 44.dp else 46.dp
    val brilho = if (estilo == Estilo.Principal && ligado) Modifier.shadow(8.dp, forma, spotColor = area.cor1, ambientColor = Color.Transparent) else Modifier
    Row(
        modifier.toque(ligado, aoTocar = aoTocar).alpha(if (ligado) 1f else 0.4f).then(brilho).clip(forma).background(fundo).border(1.dp, contorno, forma)
            .fillMaxWidth().defaultMinSize(minHeight = altura).padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides cor) {
            if (icone != null) Desenho(icone, tamanho = if (grande) 24.dp else 20.dp)
            Column(Modifier.weight(1f, fill = false), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(texto, style = Letra.forte, fontSize = if (grande) 16.5.sp else 14.sp,
                    fontWeight = if (grande) FontWeight.Bold else FontWeight.SemiBold, textAlign = TextAlign.Center)
                if (detalhe != null) Text(detalhe, style = Letra.numero, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun BotaoRedondo(icone: Icone, nome: String, ligado: Boolean = true, aoTocar: () -> Unit) {
    Box(
        Modifier.toque(ligado, nome, 0.92f, aoTocar).alpha(if (ligado) 1f else 0.4f).size(42.dp).clip(CircleShape)
            .background(cores.cartaoInterno).border(1.dp, cores.bordaCartao, CircleShape),
        contentAlignment = Alignment.Center,
    ) { Desenho(icone, tamanho = 20.dp, cor = cores.texto2) }
}

/** Escolha de uma entre poucas opções. */
@Composable
fun <T> Opcoes(opcoes: List<T>, escolhida: T, nome: (T) -> String, modifier: Modifier = Modifier, aoEscolher: (T) -> Unit) {
    Row(
        modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(Canto.botao).background(cores.poco).border(1.dp, cores.bordaCartao, Canto.botao)
            .padding(3.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        for (o in opcoes) {
            val ligada = o == escolhida
            Box(
                Modifier.weight(1f).fillMaxHeight().defaultMinSize(minHeight = 40.dp).clip(CantoOpcao)
                    .then(if (ligada) Modifier.background(area.degrade) else Modifier)
                    .selectable(ligada, role = Role.RadioButton) { aoEscolher(o) }.padding(horizontal = 1.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) { Text(nome(o), style = Letra.forte, fontSize = if (opcoes.size > 4) 12.5.sp else 14.sp, color = if (ligada) Color.White else cores.texto3, textAlign = TextAlign.Center) }
        }
    }
}

private val CantoOpcao = RoundedCornerShape(11.dp)

enum class TipoSelo { Neutro, Conferir, Subir, SobreFoto }

@Composable
fun Selo(texto: String, tipo: TipoSelo = TipoSelo.Neutro, modifier: Modifier = Modifier) {
    val (fundo, cor) = when (tipo) {
        TipoSelo.Neutro -> cores.neutroFundo to cores.neutroTexto
        TipoSelo.Conferir -> cores.atencaoFundo to cores.atencaoTexto
        TipoSelo.Subir -> cores.okFundo to cores.okTexto
        TipoSelo.SobreFoto -> cores.atencao to cores.sobreAtencao
    }
    Row(
        modifier.clip(Canto.pilula).background(fundo).padding(horizontal = 10.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (tipo == TipoSelo.Subir) Desenho(Icone.Subir, tamanho = 14.dp, cor = cor)
        Text(texto, style = Letra.legenda, fontWeight = FontWeight.SemiBold, color = cor)
    }
}

/** Liga/desliga com título e explicação. A linha inteira é o botão. */
@Composable
fun Chave(titulo: String, texto: String, ligada: Boolean, aoMudar: (Boolean) -> Unit) {
    val x by animateDpAsState(if (ligada) 18.dp else 0.dp, tween(220, easing = Saida), label = "chave")
    val fundo by animateColorAsState(if (ligada) area.cor1 else cores.neutroFundo, tween(180), label = "chave")
    Row(
        Modifier.fillMaxWidth().toggleable(ligada, remember { MutableInteractionSource() }, null, role = Role.Switch, onValueChange = aoMudar).defaultMinSize(minHeight = 48.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = Letra.forte)
            Text(texto, style = Letra.legenda, color = cores.texto3)
        }
        Box(Modifier.size(46.dp, 28.dp).clip(Canto.pilula).background(fundo).border(1.dp, cores.borda, Canto.pilula).padding(4.dp)) {
            Box(Modifier.offset(x = x).size(20.dp).shadow(2.dp, CircleShape).background(Color.White, CircleShape))
        }
    }
}

/** Grupo dentro de um cartão, com título. */
@Composable
fun Grupo(titulo: String, conteudo: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().superficie().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(titulo, style = Letra.cartao)
        conteudo()
    }
}

@Composable
fun Secao(texto: String) = Text(texto, Modifier.padding(top = 6.dp), style = Letra.secao)

@Composable
fun Info(texto: String) = Text(texto, style = Letra.pequeno, color = cores.texto3)

@Composable
fun Vazio(texto: String) = Text(texto, Modifier.padding(vertical = 32.dp), color = cores.texto3)

/** Linha de menu: ícone, o que faz e uma explicação curta. */
@Composable
fun LinhaMenu(icone: Icone, titulo: String, detalhe: String? = null, modifier: Modifier = Modifier, aoTocar: () -> Unit) {
    Row(
        modifier.toque(encolhe = 0.98f, aoTocar = aoTocar).fillMaxWidth().superficie().defaultMinSize(minHeight = 54.dp).padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Desenho(icone, cor = area.texto)
        Column(Modifier.weight(1f)) {
            Text(titulo, style = Letra.forte)
            if (detalhe != null) Text(detalhe, style = Letra.legenda, color = cores.texto3)
        }
        Desenho(Icone.Seguir, tamanho = 18.dp, cor = cores.texto3)
    }
}

/** Escolhas em pílulas que quebram de linha. Tocar na ligada desliga: toda resposta é opcional. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> Fichas(opcoes: List<T>, ligadas: Set<T>, nome: (T) -> String, aoTocar: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (o in opcoes) Ficha(nome(o), o in ligadas) { aoTocar(o) }
    }
}

@Composable
fun Ficha(texto: String, ligada: Boolean, aoTocar: () -> Unit) {
    Box(
        Modifier.clip(Canto.pilula).then(if (ligada) Modifier.background(area.degrade) else Modifier.background(cores.cartaoInterno))
            .border(1.dp, if (ligada) Color.Transparent else cores.borda, Canto.pilula)
            .toggleable(ligada, role = Role.Checkbox) { aoTocar() }.defaultMinSize(minHeight = 40.dp).padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) { Text(texto, style = Letra.forte, fontSize = 14.sp, color = if (ligada) Color.White else cores.texto2) }
}

/** Pergunta que sobe de baixo. O voltar do Android fecha. */
@Composable
fun Confirmar(titulo: String, texto: String, sim: String, perigo: Boolean = false, aoFechar: () -> Unit, aoSim: () -> Unit) = Folha(titulo, aoFechar) { fechar ->
    Text(texto, Modifier.padding(bottom = 8.dp), color = cores.texto2)
    Botao(sim, estilo = if (perigo) Estilo.Perigo else Estilo.Principal) { fechar(aoSim) }
    Botao("Cancelar", estilo = Estilo.Fraco) { fechar {} }
}

/** Folha que sobe de baixo. O conteúdo recebe `fechar`, que desce a folha e depois faz o que foi pedido. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Folha(titulo: String, aoFechar: () -> Unit, conteudo: @Composable ColumnScope.(fechar: (() -> Unit) -> Unit) -> Unit) {
    val folha = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val escopo = rememberCoroutineScope()
    val fechar = { depois: () -> Unit ->
        escopo.launch { folha.hide() }.invokeOnCompletion { aoFechar(); depois() }
        Unit
    }
    ModalBottomSheet(
        onDismissRequest = aoFechar, sheetState = folha, shape = Canto.janela, containerColor = cores.cartao, contentColor = cores.texto,
        sheetMaxWidth = LarguraMaxima, dragHandle = null,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding().padding(18.dp, 20.dp, 18.dp, 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(titulo, style = Letra.titulo)
            conteudo(fechar)
        }
    }
}
