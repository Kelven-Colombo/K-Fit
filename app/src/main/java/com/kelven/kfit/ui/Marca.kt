package com.kelven.kfit.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.painter.Painter

/** O ícone do app (o mesmo de res/drawable/ic_launcher_*) desenhado para o topo da tela, numa grade de 256. */
val MarcaKFit = object : Painter() {
    override val intrinsicSize = Size(256f, 256f)

    override fun DrawScope.onDraw() = scale(size.width / 256f, Offset.Zero) {
        fun faixa(y: Float, altura: Float) = Brush.verticalGradient(listOf(Color(0xFF62DDF7), Color(0xFF2E7BDA)), y, y + altura)
        fun placa(x: Float, y: Float, l: Float, a: Float, raio: Float, cor: Brush) = drawRoundRect(cor, Offset(x, y), Size(l, a), CornerRadius(raio))
        val branco = Brush.verticalGradient(listOf(Color.White, Color.White))
        placa(0f, 0f, 256f, 256f, 56f, Brush.verticalGradient(listOf(Color(0xFF1F2A3F), Color(0xFF0B111D)), 0f, 256f))
        rotate(-40f, Offset(128f, 128f)) {
            placa(94f, 112f, 68f, 32f, 0f, faixa(112f, 32f))
            placa(68f, 66f, 32f, 124f, 13f, branco)
            placa(156f, 66f, 32f, 124f, 13f, branco)
            placa(40f, 92f, 22f, 72f, 10f, faixa(92f, 72f))
            placa(194f, 92f, 22f, 72f, 10f, faixa(92f, 72f))
        }
    }
}
