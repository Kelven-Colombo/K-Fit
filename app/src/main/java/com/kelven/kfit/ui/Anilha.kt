package com.kelven.kfit.ui

import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private const val GRAVADO = "TREINO %s  •  "

/** Anilha na cor da área do treino. O anel de fora é o progresso. Entra rolando na primeira vez. */
@Composable
fun Anilha(letra: String, parte: Float, modifier: Modifier = Modifier) {
    var jaEntrou by rememberSaveable(letra) { mutableStateOf(false) }
    val chegada = remember(letra) { Animatable(if (jaEntrou) 1f else 0f) }
    val giro = remember(letra) { Animatable(if (jaEntrou) 0f else 200f) }
    LaunchedEffect(letra) {
        jaEntrou = true
        launch { chegada.animateTo(1f, tween(600, easing = Saida)) }
        giro.animateTo(0f, tween(1000, easing = Saida))
    }
    val anel by animateFloatAsState(parte, tween(500, easing = Saida), label = "progresso")

    val (cor1, cor2) = area
    val trilho = cores.bordaCartao
    val feito = cores.ok
    val fundo = cores.anilhaFundo
    val gravado = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 14f; typeface = Typeface.DEFAULT_BOLD; color = 0xB8FFFFFF.toInt() }
    }
    val grande = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 86f; typeface = Typeface.create("sans-serif-black", Typeface.NORMAL); color = 0xFFFFFFFF.toInt(); textAlign = Paint.Align.CENTER
        }
    }
    // Raio 70, começando embaixo.
    val volta = remember { Path().apply { addArc(RectF(-70f, -70f, 70f, 70f), 90f, 359.9f) } }

    // Desenho numa grade de 220, com o centro no zero.
    Canvas(modifier.aspectRatio(1f).graphicsLayer { translationX = (1 - chegada.value) * 110.dp.toPx(); alpha = chegada.value }) {
        val u = size.width / 220f
        withTransform({ translate(size.width / 2, size.height / 2); scale(u, u, Offset.Zero) }) {
            val zero = Offset.Zero
            drawCircle(Brush.radialGradient(0.7f to cor1.copy(alpha = 0.35f), 1f to Color.Transparent, center = Offset(0f, 14f), radius = 128f), 128f, Offset(0f, 14f))
            drawCircle(trilho, 105f, zero, style = Stroke(5f))
            if (anel > 0) {
                drawArc(feito, -90f, 360f * anel, false, Offset(-105f, -105f), Size(210f, 210f), style = Stroke(5f, cap = StrokeCap.Round))
            }
            rotate(giro.value, zero) {
                drawCircle(Brush.linearGradient(listOf(cor1, cor2), Offset(-98f, -98f), Offset(98f, 98f)), 98f, zero)
                drawCircle(Color(0x47FFFFFF), 97f, zero, style = Stroke(1.5f))
                drawCircle(Color(0x29FFFFFF), 91f, zero, style = Stroke(2f))
                drawCircle(fundo, 61f, zero)
                val frase = GRAVADO.format(letra).repeat(4)
                gravado.letterSpacing = 0f
                gravado.letterSpacing = ((436f - gravado.measureText(frase)) / frase.length / gravado.textSize).coerceAtLeast(0f)
                drawContext.canvas.nativeCanvas.drawTextOnPath(frase, volta, 0f, 0f, gravado)
            }
            drawContext.canvas.nativeCanvas.drawText(letra, 0f, 31f, grande)
        }
    }
}
