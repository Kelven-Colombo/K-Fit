package com.kelven.kfit.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kelven.kfit.dominio.Descanso
import com.kelven.kfit.dominio.relogio
import kotlin.math.ceil
import kotlinx.coroutines.delay

private val Forma = RoundedCornerShape(18.dp)

/** Conta pelo horário de término, então continua certa depois de a tela apagar. */
@Composable
fun BarraDescanso(descanso: Descanso, aoAjustar: (Int) -> Unit, aoParar: () -> Unit) {
    val agora by produceState(System.currentTimeMillis(), descanso) {
        while (true) {
            value = System.currentTimeMillis()
            delay(200)
        }
    }
    val resta = ((descanso.fim - agora) / 1000f).coerceIn(0f, descanso.total.toFloat())
    val segundos = ceil(resta).toInt()
    val acabou = segundos == 0
    val fundo by animateColorAsState(if (acabou) cores.ok else cores.cartaoInterno, tween(250), label = "descanso")
    val cor = if (acabou) cores.sobreOk else cores.texto
    val trilho = if (acabou) Color(0x33000000) else cores.borda
    val anel = area.texto
    // Tela estreita ou letra grande: o anel sai para o tempo caber numa linha.
    val letra = LocalDensity.current.fontScale
    val cabeAnel = LocalConfiguration.current.screenWidthDp >= 280 + 72 * letra
    val tamanhoTempo = 22.sp * (1.3f / letra).coerceAtMost(1f)
    Row(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp).fillMaxWidth().superficie(Forma, fundo).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (cabeAnel) Canvas(Modifier.size(40.dp).padding(4.dp)) {
            val traco = 4.dp.toPx()
            drawCircle(trilho, style = Stroke(traco))
            if (!acabou) {
                val r = size.minDimension / 2
                drawArc(anel, -90f, 360f * resta / descanso.total, false, Offset(center.x - r, center.y - r), Size(2 * r, 2 * r), style = Stroke(traco, cap = StrokeCap.Round))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(if (acabou) "Bora!" else relogio(segundos), style = Letra.numero, fontSize = tamanhoTempo, lineHeight = tamanhoTempo * 1.1f, fontWeight = FontWeight.Bold, color = cor, maxLines = 1, softWrap = false)
            Text(if (acabou) "próxima série" else "descanso", style = Letra.legenda, color = cor, maxLines = 1, softWrap = false)
        }
        if (!acabou) {
            BotaoDescanso("Menos 15 segundos", cor, { aoAjustar(-15) }) { Text("−15", style = Letra.forte, fontSize = 15.sp, color = cor) }
            BotaoDescanso("Mais 15 segundos", cor, { aoAjustar(15) }) { Text("+15", style = Letra.forte, fontSize = 15.sp, color = cor) }
        }
        BotaoDescanso(if (acabou) "Fechar" else "Pular descanso", cor, aoParar, if (acabou) Color(0x1F000000) else cores.poco) {
            Desenho(Icone.Fechar, tamanho = 20.dp, cor = cor)
        }
    }
}

@Composable
private fun BotaoDescanso(nome: String, cor: Color, aoTocar: () -> Unit, fundo: Color = cores.poco, conteudo: @Composable () -> Unit) {
    Box(
        Modifier.toque(nome = nome, aoTocar = aoTocar).size(44.dp).clip(Canto.botao).background(fundo).border(1.dp, cor.copy(alpha = 0.1f), Canto.botao),
        contentAlignment = Alignment.Center,
    ) { conteudo() }
}
