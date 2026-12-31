package com.kelven.kfit.telas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kelven.kfit.dados.Estado
import com.kelven.kfit.dominio.Plano
import com.kelven.kfit.dominio.bateuMaximo
import com.kelven.kfit.dominio.minutos
import com.kelven.kfit.dominio.seriesFeitas
import com.kelven.kfit.dominio.textoQtd
import com.kelven.kfit.ui.Anilha
import com.kelven.kfit.ui.Botao
import com.kelven.kfit.ui.Desenho
import com.kelven.kfit.ui.Icone
import com.kelven.kfit.ui.Letra
import com.kelven.kfit.ui.Secao
import com.kelven.kfit.ui.Tela
import com.kelven.kfit.ui.Vazio
import com.kelven.kfit.ui.cores

@Composable
fun TelaFim(plano: Plano, id: String, estado: Estado, aoVoltar: () -> Unit) {
    val s = estado.sessoes.find { it.id == id }
    if (s == null) {
        Tela("Treino", aoVoltar) { Vazio("Esse treino não existe mais.") }
        return
    }
    val subir = s.entradas.values.filter(::bateuMaximo)
    Tela(cor = s.treino, rodape = { Botao("Fechar", grande = true, aoTocar = aoVoltar) }) {
        Column(Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Anilha(s.treino, 1f, Modifier.padding(bottom = 28.dp).width(210.dp))
            Text("Treino feito", Modifier.padding(bottom = 6.dp), style = Letra.grande, fontSize = 28.sp)
            Text("${textoQtd(s.seriesFeitas)} em ${minutos(s)} min${if (s.cardio) ", com cardio" else ""}", color = cores.texto3)
            plano.proximoTreino(estado.sessoes)?.let { proximo ->
                Text(
                    buildAnnotatedString {
                        append("Da próxima vez: ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = cores.texto)) { append(proximo.nome) }
                    },
                    color = cores.texto3,
                )
            }
            Text("Beba água e levante devagar.", color = cores.texto3)
        }
        if (subir.isNotEmpty()) {
            Secao("Bateu o máximo da faixa")
            for (e in subir) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Desenho(Icone.Subir, tamanho = 20.dp, cor = cores.ok)
                    Text(e.nome, Modifier.weight(1f), style = Letra.forte)
                    Text(if (e.tempo) "aumenta o tempo" else "sobe o peso", color = cores.texto3)
                }
            }
        }
    }
}
