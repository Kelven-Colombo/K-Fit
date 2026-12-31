package com.kelven.kfit.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kelven.kfit.dominio.dataCurta
import com.kelven.kfit.dominio.marcasDoEixo
import com.kelven.kfit.dominio.num
import kotlin.math.abs

data class Ponto(val quando: Long, val valor: Double)

/** Carga por treino, em ordem de data. Tocar ou arrastar mostra o valor do ponto. */
@Composable
fun Grafico(pontos: List<Ponto>, unidade: String) {
    var tocado by remember(pontos) { mutableStateOf<Int?>(null) }
    val traco = remember { Animatable(0f) }
    LaunchedEffect(Unit) { traco.animateTo(1f, tween(700, easing = Saida)) }

    val medidor = rememberTextMeasurer()
    val legenda = Letra.numero.copy(fontSize = 12.sp, color = cores.texto3)
    val forte = Letra.numero.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cores.texto)
    val dica = Letra.numero.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = cores.fundo)
    val (corLinha, corGrade, corCartao) = Triple(area.texto, cores.bordaCartao, cores.cartao)
    val corTexto = cores.texto
    val corMira = cores.texto3

    val marcas = remember(pontos) { marcasDoEixo(pontos.minOf { it.valor }, pontos.maxOf { it.valor }) }
    val x0 = pontos.first().quando
    val x1 = pontos.last().quando
    val ultimo = pontos.last()

    /** Posição de 0 a 1 na largura do gráfico. */
    fun parteX(p: Ponto) = if (x1 == x0) 0.5f else ((p.quando - x0).toDouble() / (x1 - x0)).toFloat()

    Canvas(
        Modifier.fillMaxWidth().height(234.dp)
            .semantics { contentDescription = "Carga por treino, de ${num(pontos.first().valor)} a ${num(ultimo.valor)} $unidade. Valores na lista abaixo." }
            .pointerInput(pontos) {
                val esq = 48.dp.toPx()
                val largura = size.width - esq - 46.dp.toPx()
                fun achar(x: Float) { tocado = pontos.indices.minBy { abs(esq + parteX(pontos[it]) * largura - x) } }
                awaitEachGesture {
                    val dedo = awaitFirstDown()
                    achar(dedo.position.x)
                    // Só o arrasto para o lado é do gráfico; para cima e para baixo a tela rola.
                    awaitHorizontalTouchSlopOrCancellation(dedo.id) { mudanca, _ -> mudanca.consume() }?.let { inicio ->
                        horizontalDrag(inicio.id) { achar(it.position.x); it.consume() }
                    }
                }
            },
    ) {
        val esq = 48.dp.toPx()
        val dir = size.width - 46.dp.toPx()
        val topo = 44.dp.toPx()
        val base = size.height - 30.dp.toPx()
        fun lugar(p: Ponto) = Offset(
            esq + parteX(p) * (dir - esq),
            base - ((p.valor - marcas.first()) / (marcas.last() - marcas.first())).toFloat() * (base - topo),
        )

        for (m in marcas) {
            val y = lugar(Ponto(x0, m)).y
            drawLine(corGrade, Offset(40.dp.toPx(), y), Offset(dir + 8.dp.toPx(), y), 1.dp.toPx())
            val t = medidor.measure(num(m), legenda)
            drawText(t, topLeft = Offset(32.dp.toPx() - t.size.width, y - t.size.height / 2))
        }

        val lugares = pontos.map(::lugar)
        val linha = Path().apply { lugares.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
        if (pontos.size > 1) {
            val sombra = Path().apply { addPath(linha); lineTo(lugares.last().x, base); lineTo(lugares.first().x, base); close() }
            clipRect(right = esq + (dir - esq) * traco.value + 2.dp.toPx()) {
                drawPath(sombra, corLinha.copy(alpha = 0.1f))
                drawPath(linha, corLinha, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }

        fun bola(p: Offset, raio: Float) {
            drawCircle(corCartao, raio + 2.dp.toPx(), p)
            drawCircle(corLinha, raio, p)
        }
        val i = tocado
        if (i == null) {
            bola(lugares.last(), 5.dp.toPx())
            val t = medidor.measure(num(ultimo.valor), forte)
            drawText(t, topLeft = Offset(lugares.last().x + 10.dp.toPx(), lugares.last().y - t.size.height / 2))
        } else {
            val p = lugares[i]
            drawLine(corMira, Offset(p.x, 32.dp.toPx()), Offset(p.x, base), 1.dp.toPx())
            bola(p, 6.dp.toPx())
            val t = medidor.measure("${num(pontos[i].valor)} $unidade · ${dataCurta(pontos[i].quando)}", dica)
            val folga = 12.dp.toPx()
            val caixa = Size(t.size.width + 2 * folga, t.size.height + 8.dp.toPx())
            val x = (p.x - caixa.width / 2).coerceIn(0f, size.width - caixa.width)
            drawRoundRect(corTexto, Offset(x, 0f), caixa, CornerRadius(10.dp.toPx()))
            drawText(t, topLeft = Offset(x + folga, 4.dp.toPx()))
        }

        val y = size.height - 22.dp.toPx()
        val primeira = medidor.measure(dataCurta(x0), legenda)
        drawText(primeira, topLeft = Offset(lugares.first().x - if (x0 == x1) primeira.size.width / 2f else 0f, y))
        if (dataCurta(x1) != dataCurta(x0)) {
            val fim = medidor.measure(dataCurta(x1), legenda)
            drawText(fim, topLeft = Offset(lugares.last().x - fim.size.width, y))
        }
    }
}
