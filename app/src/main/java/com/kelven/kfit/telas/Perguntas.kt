package com.kelven.kfit.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kelven.kfit.LocalLoja
import com.kelven.kfit.dados.Estado
import com.kelven.kfit.dominio.Cuidado
import com.kelven.kfit.dominio.Experiencia
import com.kelven.kfit.dominio.Idade
import com.kelven.kfit.dominio.Local
import com.kelven.kfit.dominio.Objetivo
import com.kelven.kfit.dominio.Perfil
import com.kelven.kfit.dominio.Regra
import com.kelven.kfit.dominio.juntarRegras
import com.kelven.kfit.dominio.recomendar
import com.kelven.kfit.ui.Botao
import com.kelven.kfit.ui.Canto
import com.kelven.kfit.ui.Chave
import com.kelven.kfit.ui.Desenho
import com.kelven.kfit.ui.Estilo
import com.kelven.kfit.ui.Fichas
import com.kelven.kfit.ui.Grupo
import com.kelven.kfit.ui.Icone
import com.kelven.kfit.ui.Info
import com.kelven.kfit.ui.Letra
import com.kelven.kfit.ui.Tela
import com.kelven.kfit.ui.cores
import com.kelven.kfit.ui.superficie

/** Tudo opcional: tocar de novo tira a resposta, e dá para seguir sem nenhuma. */
@Composable
fun TelaPerguntas(estado: Estado, aoVoltar: () -> Unit, aoVer: () -> Unit) {
    val loja = LocalLoja.current
    val p = estado.perfil
    val mudar = { novo: Perfil -> loja.mudarPerfil(novo) }

    @Composable
    fun <T> Pergunta(titulo: String, opcoes: List<T>, atual: T?, nome: (T) -> String, aoMudar: (T?) -> Unit) =
        Grupo(titulo) { Fichas(opcoes, setOfNotNull(atual), nome) { aoMudar(it.takeIf { it != atual }) } }

    Tela("Sobre você", aoVoltar, rodape = { Botao("Ver recomendações", grande = true, aoTocar = aoVer) }) {
        Info("Responda só o que quiser. Fica neste celular e no seu backup; só sai daqui se você mandar no pedido para uma IA.")
        Pergunta("O que você quer?", Objetivo.entries, p.objetivo, { it.nome }) { mudar(p.copy(objetivo = it)) }
        Pergunta("Já treinou?", Experiencia.entries, p.experiencia, { it.nome }) { mudar(p.copy(experiencia = it)) }
        Pergunta("Sua idade", Idade.entries, p.idade, { it.nome }) { mudar(p.copy(idade = it)) }
        Pergunta("Quantos dias por semana?", (1..6).toList(), p.dias, { "$it" }) { mudar(p.copy(dias = it)) }
        Pergunta("Onde treina?", Local.entries, p.local, { it.nome }) { mudar(p.copy(local = it)) }
        Grupo("Algum cuidado?") {
            Fichas(Cuidado.entries, p.cuidados, { it.nome }) { mudar(p.copy(cuidados = if (it in p.cuidados) p.cuidados - it else p.cuidados + it)) }
        }
        if (!p.vazio) Botao("Limpar respostas", estilo = Estilo.Texto) { mudar(Perfil()) }
    }
}

/** Textos do próprio app: estes podem ser trocados sem perguntar. O que a pessoa escreveu, não. */
private val DO_APP: Set<String> = listOf(Perfil(), Perfil(experiencia = Experiencia.NUNCA)).flatMap { recomendar(it).regras }.map { it.texto }.toSet()

@Composable
fun TelaRecomendacoes(estado: Estado, aoVoltar: () -> Unit, aoUsar: () -> Unit) {
    val loja = LocalLoja.current
    val r = remember(estado.perfil) { recomendar(estado.perfil) }
    // As de quando a tela abriu: ao usar, a lista não pode sumir enquanto a tela sai.
    val atuais = remember { estado.plano.regras.associateBy { it.titulo.lowercase() } }
    val novas = remember(r) { r.regras.filter { atuais[it.titulo.lowercase()]?.texto != it.texto } }
    var fora by rememberSaveable { mutableStateOf(novas.filter { n -> atuais[n.titulo.lowercase()]?.let { it.texto !in DO_APP } == true }.map { it.titulo }) }
    var ajustar by rememberSaveable { mutableStateOf(true) }
    val descanso = r.descanso?.takeIf { it != estado.config.descanso }
    val semana = r.primeiraSemana == true && !estado.config.primeiraSemana
    val temAjuste = descanso != null || semana

    Tela(
        "Recomendações", aoVoltar,
        rodape = {
            Botao(if (novas.isEmpty() && !temAjuste) "Pronto" else "Usar as marcadas", grande = true) {
                loja.mudarRegras(juntarRegras(estado.plano.regras, novas.filter { it.titulo !in fora }))
                if (ajustar) {
                    descanso?.let(loja::mudarDescanso)
                    if (semana) loja.mudarPrimeiraSemana(true)
                }
                aoUsar()
            }
        },
    ) {
        Info("São orientações gerais, montadas pelas suas respostas. Não substituem médico nem professor.")
        if (novas.isEmpty()) Info("Suas regras já têm todas as recomendações.")
        for (n in novas) Escolhivel(n, trocaAtual = n.titulo.lowercase() in atuais, marcada = n.titulo !in fora) { fora = if (it) fora - n.titulo else fora + n.titulo }
        if (temAjuste) Grupo("Ajustes do app") {
            val partes = listOfNotNull(descanso?.let { "descanso de $it s" }, "primeira semana com 2 séries".takeIf { semana })
            Chave("Aplicar também", partes.joinToString(" e ").replaceFirstChar(Char::uppercase), ajustar) { ajustar = it }
        }
    }
}

@Composable
private fun Escolhivel(r: Regra, trocaAtual: Boolean, marcada: Boolean, aoMudar: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().superficie().toggleable(marcada, role = Role.Checkbox, onValueChange = aoMudar).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(28.dp).clip(Canto.pequeno).background(if (marcada) cores.ok else Color.Transparent).border(2.dp, if (marcada) cores.ok else cores.texto3, Canto.pequeno),
            contentAlignment = Alignment.Center,
        ) { if (marcada) Desenho(Icone.Certo, tamanho = 18.dp, cor = cores.sobreOk) }
        Column(Modifier.weight(1f)) {
            Text(r.titulo, style = Letra.cartao)
            Text(r.texto, color = cores.texto2)
            if (trocaAtual) Text("Troca a sua regra com esse título", Modifier.padding(top = 4.dp), style = Letra.legenda, color = cores.texto3)
        }
    }
}
