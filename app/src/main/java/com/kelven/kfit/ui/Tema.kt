package com.kelven.kfit.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kelven.kfit.dados.Tema

// Cores do K-Fit. Único lugar com cor solta. Mesma paleta dos outros apps da família.

@Immutable
data class Cores(
    val escuro: Boolean,
    val fundo: Color, val cartao: Color, val cartaoInterno: Color, val poco: Color,
    val borda: Color, val bordaCartao: Color,
    val texto: Color, val texto2: Color, val texto3: Color,
    val foco: Color,
    val atencaoFundo: Color, val atencaoTexto: Color,
    val okFundo: Color, val okTexto: Color,
    val neutroFundo: Color, val neutroTexto: Color,
    val vidro: Color, val luz1: Color, val luz2: Color,
) {
    // Situação: iguais nos dois temas
    val ok = Color(0xFF00BC7D)
    val sobreOk = Color(0xFF04261B)
    val atencao = Color(0xFFFFB900)
    val sobreAtencao = Color(0xFF461901)
    val perigo = Color(0xFFD3000A)
    val brilho = Color(0xFF4CC9F0)

    /** Atrás das fotos e do "feito" por cima delas. */
    val fundoFoto = Color(0xFF0B0E13)
    val veuFoto = Color(0x990A101D)
    val feito = Color(0xFF3FE0A5)
    val anilhaFundo = Color(0x47060C20)
}

private val Claro = Cores(
    escuro = false,
    fundo = Color(0xFFF4F6FB), cartao = Color.White, cartaoInterno = Color.White, poco = Color(0xFFE9EDF5),
    borda = Color(0xFFDBE1EC), bordaCartao = Color(0xFFDBE1EC),
    texto = Color(0xFF101828), texto2 = Color(0xFF47536B), texto3 = Color(0xFF606D86),
    foco = Color(0xFF5B86E5),
    atencaoFundo = Color(0xFFFEF3C6), atencaoTexto = Color(0xFF7B3306),
    okFundo = Color(0xFFD0FAE5), okTexto = Color(0xFF006045),
    neutroFundo = Color(0xFFE9EDF5), neutroTexto = Color(0xFF47536B),
    vidro = Color(0xF0FFFFFF), luz1 = Color(0x295B86E5), luz2 = Color(0x1A4CC9F0),
)
private val Escuro = Cores(
    escuro = true,
    fundo = Color(0xFF0A101D), cartao = Color(0xFF1A2440), cartaoInterno = Color(0xFF273354), poco = Color(0xFF0D1526),
    borda = Color(0xFF3C4A73), bordaCartao = Color(0x1AFFFFFF),
    texto = Color(0xFFE9EDF5), texto2 = Color(0xFFC2CAD9), texto3 = Color(0xFFA6B3CB),
    foco = Color(0xFF4CC9F0),
    atencaoFundo = Color(0x2EFFB900), atencaoTexto = Color(0xFFFEE685),
    okFundo = Color(0x2E00BC7D), okTexto = Color(0xFFA4F4CF),
    neutroFundo = Color(0xFF3C4A73), neutroTexto = Color(0xFFE9EDF5),
    vidro = Color(0xF010182C), luz1 = Color(0x423668D6), luz2 = Color(0x174CC9F0),
)

/** Cor por área: branco lê bem nas duas pontas do degradê. `texto` é a cor da área sobre o fundo. */
@Immutable
data class Area(val cor1: Color, val cor2: Color, val texto: Color) {
    val degrade get() = Brush.linearGradient(listOf(cor1, cor2))
}

/** Uma cor por letra. São sete, o limite de treinos. */
private fun area(treino: String?, escuro: Boolean) = when (treino) {
    "A" -> Area(Color(0xFF1D5FD6), Color(0xFF0A7AA9), if (escuro) Color(0xFF6CC4F5) else Color(0xFF1A56C4))
    "B" -> Area(Color(0xFF7130D8), Color(0xFFA438C9), if (escuro) Color(0xFFCFA3FF) else Color(0xFF7130D8))
    "C" -> Area(Color(0xFF0B756C), Color(0xFF0A7A91), if (escuro) Color(0xFF5FD6C8) else Color(0xFF0B756C))
    "D" -> Area(Color(0xFFB01F86), Color(0xFFCD3D66), if (escuro) Color(0xFFFFA3DC) else Color(0xFFB01F86))
    "E" -> Area(Color(0xFFA04A0C), Color(0xFFB05F0A), if (escuro) Color(0xFFFFB98A) else Color(0xFFA04A0C))
    "F" -> Area(Color(0xFF4B44D6), Color(0xFF6F5AE0), if (escuro) Color(0xFFB4B0FF) else Color(0xFF4B44D6))
    "G" -> Area(Color(0xFF33608F), Color(0xFF2F7D97), if (escuro) Color(0xFFA3C8EC) else Color(0xFF33608F))
    else -> Area(Color(0xFF2F62D0), Color(0xFF2753B8), if (escuro) Color(0xFF8FB0F5) else Color(0xFF2753B8))
}

private val LocalCores = staticCompositionLocalOf { Escuro }
private val LocalArea = staticCompositionLocalOf { area(null, true) }

val cores: Cores @Composable get() = LocalCores.current
val area: Area @Composable get() = LocalArea.current

object Canto {
    val pequeno = RoundedCornerShape(10.dp)
    val botao = RoundedCornerShape(14.dp)
    val cartao = RoundedCornerShape(20.dp)
    val janela = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val pilula = RoundedCornerShape(percent = 50)
}

/** Sai rápido e pousa devagar. */
val Saida = CubicBezierEasing(0.2f, 0.8f, 0.3f, 1f)

private val base = TextStyle(fontSize = 15.sp, lineHeight = 1.4.em, letterSpacing = 0.sp)

/** Algarismos de largura igual, para o número não dançar. */
const val TABULAR = "tnum"

object Letra {
    val texto = base
    val numero = base.copy(fontFeatureSettings = TABULAR)
    val pequeno = base.copy(fontSize = 13.sp, lineHeight = 1.35.em)
    val legenda = base.copy(fontSize = 12.sp, lineHeight = 1.35.em)
    val forte = base.copy(fontWeight = FontWeight.SemiBold, lineHeight = 1.25.em)
    val cartao = base.copy(fontSize = 15.5.sp, fontWeight = FontWeight.Bold, lineHeight = 1.2.em, letterSpacing = (-0.01).em)
    val secao = cartao.copy(fontSize = 16.sp)
    val titulo = cartao.copy(fontSize = 19.sp)
    val grande = cartao.copy(fontSize = 21.sp)
}

fun Tema.escuro(sistema: Boolean) = this == Tema.ESCURO || (this == Tema.SISTEMA && sistema)

@Composable
fun TemaKFit(tema: Tema, conteudo: @Composable () -> Unit) {
    val c = if (tema.escuro(isSystemInDarkTheme())) Escuro else Claro
    val esquema = (if (c.escuro) darkColorScheme() else lightColorScheme()).copy(
        primary = c.foco, background = c.fundo, onBackground = c.texto, surface = c.cartao, onSurface = c.texto, surfaceContainerLow = c.cartao,
    )
    MaterialTheme(colorScheme = esquema) {
        CompositionLocalProvider(
            LocalCores provides c, LocalArea provides area(null, c.escuro), LocalContentColor provides c.texto, LocalTextStyle provides base,
            content = conteudo,
        )
    }
}

/** Pinta este pedaço da tela com a cor do treino. */
@Composable
fun CorDoTreino(treino: String?, conteudo: @Composable () -> Unit) =
    CompositionLocalProvider(LocalArea provides area(treino, cores.escuro), content = conteudo)
