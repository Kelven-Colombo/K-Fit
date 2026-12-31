package com.kelven.kfit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kelven.kfit.dados.Estado
import com.kelven.kfit.dominio.Entrada
import com.kelven.kfit.dominio.Exercicio
import com.kelven.kfit.dominio.Treino
import com.kelven.kfit.dominio.animacaoDe
import com.kelven.kfit.dominio.bateuMaximo
import com.kelven.kfit.dominio.feitas
import com.kelven.kfit.dominio.qtdSeries
import com.kelven.kfit.dominio.textoFaixa
import com.kelven.kfit.dominio.textoSeries
import com.kelven.kfit.dominio.ultimaEntrada

private val LarguraFoto = 96.dp

/** Os exercícios de um treino, com o que já foi feito se ele estiver em andamento. */
@Composable
fun ListaDeExercicios(treino: Treino, estado: Estado, aoAbrir: (Int) -> Unit) {
    val ativa = estado.ativa?.takeIf { it.treino == treino.id }
    val primeiraSemana = ativa?.primeiraSemana ?: estado.config.primeiraSemana
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        treino.resolver(estado.variantes).forEachIndexed { i, ex ->
            Cartao(ex, "${treino.id}/$i", estado, primeiraSemana, ativa?.entradas?.get(ex.id)) { aoAbrir(i) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Cartao(ex: Exercicio, chave: String, estado: Estado, primeiraSemana: Boolean, entrada: Entrada?, aoAbrir: () -> Unit) {
    val animacao = animacaoDe(ex, estado.animacoes)
    val ultima = ultimaEntrada(estado.sessoes, ex)
    val total = entrada?.series?.size ?: qtdSeries(ex, primeiraSemana)
    val feitas = entrada?.feitas?.size ?: 0
    val pronto = feitas == total
    Box(Modifier.toque(encolhe = 0.98f, aoTocar = aoAbrir).fillMaxWidth().superficie()) {
        // Quem manda na altura é o texto; a foto preenche.
        Box(Modifier.matchParentSize()) {
            Box(Modifier.width(LarguraFoto).fillMaxHeight().fotoQueCresce(chave)) {
                // Sem foto, o certo ocupa o lugar do ícone de vídeo.
                if (!pronto || animacao.tem) ImagemDoExercicio(animacao, ex.nome, mini = true)
                if (pronto) {
                    Box(Modifier.fillMaxSize().background(cores.veuFoto), contentAlignment = Alignment.Center) { Desenho(Icone.Certo, tamanho = 32.dp, cor = cores.feito) }
                }
            }
        }
        Column(Modifier.padding(start = LarguraFoto).heightIn(min = LarguraFoto).alpha(if (pronto) 0.7f else 1f).padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(ex.nome, style = Letra.cartao)
            Text("$total × ${textoFaixa(ex)}", style = Letra.numero, fontWeight = FontWeight.Bold, color = area.texto)
            if (ex.dica.isNotEmpty()) Text(ex.dica, style = Letra.pequeno, color = cores.texto3)
            if (ultima != null) Text("Última: ${textoSeries(ultima)}", Modifier.padding(top = 2.dp), style = Letra.pequeno.copy(fontFeatureSettings = TABULAR), color = cores.texto2)
            val subir = bateuMaximo(ultima) && !pronto
            val comecado = feitas > 0 && !pronto
            if (!animacao.confirmada || subir || comecado) {
                FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!animacao.confirmada) Selo("conferir", TipoSelo.Conferir)
                    if (subir) Selo(if (ex.tempo) "aumenta o tempo" else "sobe o peso", TipoSelo.Subir)
                    if (comecado) Selo("$feitas de $total")
                }
            }
        }
    }
}
