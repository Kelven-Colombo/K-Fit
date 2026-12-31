package com.kelven.kfit.telas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kelven.kfit.LocalLoja
import com.kelven.kfit.dados.Estado
import com.kelven.kfit.dominio.dataLonga
import com.kelven.kfit.dominio.progresso
import com.kelven.kfit.ui.Aba
import com.kelven.kfit.ui.Anilha
import com.kelven.kfit.ui.Botao
import com.kelven.kfit.ui.Chave
import com.kelven.kfit.ui.Estilo
import com.kelven.kfit.ui.Ficha
import com.kelven.kfit.ui.Fichas
import com.kelven.kfit.ui.Icone
import com.kelven.kfit.ui.Info
import com.kelven.kfit.ui.Letra
import com.kelven.kfit.ui.LinhaMenu
import com.kelven.kfit.ui.ListaDeExercicios
import com.kelven.kfit.ui.Secao
import com.kelven.kfit.ui.Tela
import com.kelven.kfit.ui.area
import com.kelven.kfit.ui.cores

private const val SEMANA = 7 * 86_400_000L

@Composable
fun TelaInicio(
    estado: Estado, aoTrocarAba: (Aba) -> Unit, aoAbrirTreino: () -> Unit, aoAbrirExercicio: (String, Int) -> Unit, aoTreinos: () -> Unit, aoPerguntas: () -> Unit,
    ir: CaminhosDoEditor,
) {
    val plano = estado.plano
    val loja = LocalLoja.current
    val comecar = rememberComecar()
    var escolhido by rememberSaveable { mutableStateOf<String?>(null) }
    val (ativa, config) = estado.ativa to estado.config
    val daVez = plano.proximoTreino(estado.sessoes)
    if (daVez == null) {
        BoasVindas(estado, aoTrocarAba, aoTreinos, aoPerguntas, ir)
        return
    }
    val treino = plano.treinoPorId(ativa?.treino ?: escolhido) ?: daVez
    val exercicios = treino.resolver(estado.variantes)
    val p = progresso(ativa?.entradas.orEmpty(), ativa?.primeiraSemana ?: config.primeiraSemana, exercicios)
    val ultima = estado.sessoes.lastOrNull()

    Tela(
        marca = true, cor = treino.id, aba = Aba.Treino, aoTrocarAba = aoTrocarAba,
        rodape = {
            if (exercicios.isEmpty()) Botao("Adicionar exercícios", grande = true, icone = Icone.Mais) { ir.treino(treino.id) }
            else Botao(if (ativa != null) "Continuar treino" else "Começar treino", grande = true) {
                if (ativa == null) comecar(treino.id)
                escolhido = null
                aoAbrirTreino()
            }
        },
    ) {
        // Tela estreita ou letra grande: a anilha recua mais para não ficar atrás do texto.
        val recuo = (240 + 150 * LocalDensity.current.fontScale - LocalConfiguration.current.screenWidthDp).coerceIn(28f, 130f).dp
        Box(Modifier.fillMaxWidth().height(212.dp)) {
            // Vaza um pouco pela direita da tela.
            Box(Modifier.align(Alignment.CenterEnd).offset(x = recuo).requiredSize(200.dp)) { Anilha(treino.id, if (ativa != null) p.parte else 0f) }
            Column(Modifier.align(Alignment.CenterStart)) {
                Text(if (ativa != null) "Em andamento" else if (treino.id == daVez.id) "Hoje é dia de" else "Você escolheu", color = cores.texto3)
                // "Treino A" já está na anilha. Nome próprio aparece aqui.
                if (treino.nome != "Treino ${treino.id}") Text(treino.nome, Modifier.widthIn(max = 150.dp), style = Letra.cartao, color = area.texto, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("Treino", fontSize = 36.sp, lineHeight = 40.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.035).em)
                Text(exercicios(exercicios.size) + "\n" + if (ativa != null) "${p.feito} de ${p.total} séries" else "${p.total} séries", color = cores.texto3)
            }
        }
        Info(if (ultima == null) "Seu primeiro treino. Bora começar leve." else "Último: ${plano.nomeDo(ultima)}, ${dataLonga(ultima.quando)}")

        if (ativa == null) {
            val outros = plano.outrosTreinos(treino.id)
            when {
                treino.id != daVez.id -> Ficha("Voltar para ${daVez.nome}", false) { escolhido = null }
                outros.size == 1 -> Ficha("Fazer ${outros[0].nome} hoje", false) { escolhido = outros[0].id }
                outros.isNotEmpty() -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Info("Ou faça outro hoje:")
                    Fichas(outros, emptySet(), { it.nome }) { escolhido = it.id }
                }
            }
            // Liga e desliga nos Ajustes. Aqui só lembra quando já dá para desligar.
            val passou = config.primeiraSemana && config.primeiraSemanaDesde.let { it != null && System.currentTimeMillis() - it > SEMANA }
            if (passou) Chave("Primeira semana", "Já passou uma semana. Pode desligar e fazer as séries completas.", true, loja::mudarPrimeiraSemana)
        }
        Secao("Exercícios")
        ListaDeExercicios(treino, estado) { aoAbrirExercicio(treino.id, it) }
        Row {
            Botao("Editar treino", Modifier.weight(1f), Estilo.Texto, icone = Icone.Editar) { ir.treino(treino.id) }
            Botao("Meus treinos", Modifier.weight(1f), Estilo.Texto, icone = Icone.Treino, aoTocar = aoTreinos)
        }
    }
}

/** Primeira vez: ninguém começa com o treino de outra pessoa. */
@Composable
private fun BoasVindas(estado: Estado, aoTrocarAba: (Aba) -> Unit, aoTreinos: () -> Unit, aoPerguntas: () -> Unit, ir: CaminhosDoEditor) {
    val loja = LocalLoja.current
    Tela(marca = true, aba = Aba.Treino, aoTrocarAba = aoTrocarAba) {
        Text("Vamos montar seu treino", Modifier.padding(top = 12.dp), style = Letra.grande, fontSize = 25.sp)
        Info("Escolha um jeito de começar. Dá para mudar tudo depois.")
        LinhaMenu(
            if (estado.perfil.vazio) Icone.Perguntas else Icone.Certo, "Contar sobre você", "Opcional. O app recomenda cuidados e ajustes pelas suas respostas", aoTocar = aoPerguntas,
        )
        LinhaMenu(Icone.Ideia, "Montar com uma IA", "Copie o pedido, cole na IA que você usa e traga a resposta", aoTocar = ir.ia)
        LinhaMenu(Icone.Editar, "Montar do zero", "Escolha os exercícios de uma lista", aoTocar = aoTreinos)
        LinhaMenu(Icone.Receber, "Já tenho um arquivo", "Treino que alguém mandou ou backup do K-Fit", aoTocar = ir.importar)
        Botao("Usar o treino A/B que vem no app", estilo = Estilo.Texto) { loja.usarModelo() }
    }
}
