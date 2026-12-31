package com.kelven.kfit.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Ícones de traço, numa família só: grade 24, traço 1,8. */
enum class Icone(desenho: String) {
    Treino("M3 10v4M6 7v10M18 7v10M21 10v4M6 12h12"),
    Historico("M4 19V5M4 19h16M8 15l4-5 3 3 5-6"),
    Regras("M7 4h10a2 2 0 0 1 2 2v14l-3-2-2 2-2-2-2 2-2-2-3 2V6a2 2 0 0 1 2-2zM9 9h6M9 13h4"),
    Ajustes("M4 7h9M17 7h3M4 17h3M11 17h9M15 5v4M9 15v4"),
    Voltar("M15 5l-7 7 7 7"),
    Seguir("M9 5l7 7-7 7"),
    Certo("M5 13l4 4L19 7"),
    Fechar("M6 6l12 12M18 6L6 18"),
    Menos("M6 12h12"),
    Mais("M6 12h12M12 6v12"),
    Subir("M12 19V5M6 11l6-6 6 6"),
    Buscar("M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM16 16l4 4"),
    Video("M4 6h16v12H4zM10 9.5v5l4.5-2.5z"),
    Trocar("M4 8h14l-3-3M20 16H6l3 3"),
    Descer("M12 5v14M6 13l6 6 6-6"),
    Editar("M4 20l1-4L16 5l3 3L8 19zM14 7l3 3"),
    Lixeira("M5 7h14M10 4h4M7 7l1 13h8l1-13M10 11v5M14 11v5"),
    Camera("M4 8h3l2-3h6l2 3h3v11H4zM12 10a3 3 0 1 0 0 6 3 3 0 0 0 0-6z"),
    Galeria("M4 5h16v14H4zM4 16l5-5 4 4 2-2 5 5M15 8.5v.5"),
    Enviar("M12 15V4M8 8l4-4 4 4M5 13v7h14v-7"),
    Receber("M12 4v11M8 11l4 4 4-4M5 15v5h14v-5"),
    Link("M10 14a4 4 0 0 0 6 0l3-3a4 4 0 0 0-6-6l-1 1M14 10a4 4 0 0 0-6 0l-3 3a4 4 0 0 0 6 6l1-1"),
    Copiar("M9 9h11v11H9zM5 15H4V4h11v1"),
    Ideia("M12 3l2 6 6 2-6 2-2 6-2-6-6-2 6-2zM19 17v4M17 19h4"),
    Perguntas("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM9.5 9.5a2.5 2.5 0 1 1 3.5 2.5c-.7.3-1 .8-1 1.5M12 16.5v.5");

    val vetor: ImageVector by lazy {
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
            addPathNodes(desenho), stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ).build()
    }
}

/** Sempre decorativo: o nome para leitor de tela fica no botão. */
@Composable
fun Desenho(icone: Icone, modifier: Modifier = Modifier, tamanho: Dp = 24.dp, cor: Color = LocalContentColor.current) =
    Icon(icone.vetor, contentDescription = null, modifier = modifier.size(tamanho), tint = cor)
