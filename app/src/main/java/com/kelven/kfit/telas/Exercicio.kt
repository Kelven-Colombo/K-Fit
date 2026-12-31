package com.kelven.kfit.telas

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kelven.kfit.LocalLoja
import com.kelven.kfit.dados.Estado
import com.kelven.kfit.dados.Loja
import com.kelven.kfit.dominio.Entrada
import com.kelven.kfit.dominio.Exercicio
import com.kelven.kfit.dominio.Plano
import com.kelven.kfit.dominio.Serie
import com.kelven.kfit.dominio.acharLink
import com.kelven.kfit.dominio.animacaoDe
import com.kelven.kfit.dominio.bateuMaximo
import com.kelven.kfit.dominio.entradaDe
import com.kelven.kfit.dominio.maiorCarga
import com.kelven.kfit.dominio.num
import com.kelven.kfit.dominio.proximoPendente
import com.kelven.kfit.dominio.textoFaixa
import com.kelven.kfit.dominio.textoSerie
import com.kelven.kfit.dominio.textoSeries
import com.kelven.kfit.dominio.ultimaEntrada
import com.kelven.kfit.ui.Botao
import com.kelven.kfit.ui.BotaoRedondo
import com.kelven.kfit.ui.CampoTexto
import com.kelven.kfit.ui.Canto
import com.kelven.kfit.ui.CorDoTreino
import com.kelven.kfit.ui.Desenho
import com.kelven.kfit.ui.Estilo
import com.kelven.kfit.ui.Folha
import com.kelven.kfit.ui.Icone
import com.kelven.kfit.ui.ImagemDoExercicio
import com.kelven.kfit.ui.Info
import com.kelven.kfit.ui.Letra
import com.kelven.kfit.ui.LinhaMenu
import com.kelven.kfit.ui.Opcoes
import com.kelven.kfit.ui.Passo
import com.kelven.kfit.ui.Selo
import com.kelven.kfit.ui.Tela
import com.kelven.kfit.ui.TipoSelo
import com.kelven.kfit.ui.Vazio
import com.kelven.kfit.ui.area
import com.kelven.kfit.ui.cores
import com.kelven.kfit.ui.fotoQueCresce
import com.kelven.kfit.ui.superficie
import com.kelven.kfit.ui.toque

@Composable
fun TelaExercicio(
    plano: Plano, treinoId: String, i: Int, estado: Estado, aoVoltar: () -> Unit, aoTrocar: (Int) -> Unit, aoBuscar: () -> Unit, aoEditar: () -> Unit, aoIrParaTreino: () -> Unit,
) {
    val treino = plano.treinoPorId(treinoId)
    val slot = treino?.exercicios?.getOrNull(i)
    if (treino == null || slot == null) {
        Tela("Exercício", aoVoltar) { Vazio("Esse exercício não existe mais no plano.") }
        return
    }
    val loja = LocalLoja.current
    val contexto = LocalContext.current
    val comecar = rememberComecar()
    val lista = treino.resolver(estado.variantes)
    val ex = lista[i]
    val ativa = estado.ativa
    val treinando = ativa?.treino == treino.id
    val animacao = animacaoDe(ex, estado.animacoes)
    val entrada = entradaDe(ativa.takeIf { treinando }, ex, estado.sessoes).let { e ->
        // Só consultando: mostra a quantidade que valeria se começasse agora.
        if (!treinando && estado.config.primeiraSemana) e.copy(series = e.series.take(2)) else e
    }
    val ultima = ultimaEntrada(estado.sessoes, ex)
    val pendente = entrada.series.indexOfFirst { !it.feita }.takeIf { it >= 0 }
    var escolhida by rememberSaveable(ex.id) { mutableStateOf<Int?>(null) }
    val aberta = escolhida ?: pendente
    val serie = aberta?.let(entrada.series::getOrNull)
    var procurando by rememberSaveable { mutableStateOf(false) }
    val verVideo = { if (animacao.link != null) abrirLink(contexto, Uri.parse(animacao.link), loja) else procurando = true }

    Tela(
        "${i + 1} de ${lista.size}", aoVoltar, treino.id,
        direita = {
            BotaoRedondo(Icone.Voltar, "Exercício anterior", i > 0) { aoTrocar(i - 1) }
            BotaoRedondo(Icone.Seguir, "Próximo exercício", i < lista.lastIndex) { aoTrocar(i + 1) }
        },
        rodape = if (!treinando && ativa != null) null else ({
            val proximo = proximoPendente(lista, i, ativa?.entradas.orEmpty())
            when {
                !treinando -> Botao("Começar ${treino.nome}", grande = true) { comecar(treino.id) }
                serie != null && serie.feita -> {
                    Botao("Desmarcar", Modifier.weight(1f), Estilo.Fraco, grande = true) { loja.marcarSerie(ex, aberta, false); escolhida = null }
                    Botao("Pronto", Modifier.weight(1f), grande = true) { escolhida = null }
                }
                serie != null -> Botao("Marcar série ${aberta + 1}", grande = true, icone = Icone.Certo, detalhe = textoSerie(serie, ex.tempo)) {
                    if (serie.carga == null) loja.recado("Série salva sem carga. Toque nela para anotar o peso.")
                    loja.marcarSerie(ex, aberta, true)
                    escolhida = null
                }
                proximo != null -> Botao("Próximo: ${lista[proximo].nome}", grande = true) { aoTrocar(proximo) }
                else -> Botao("Voltar e concluir treino", grande = true, aoTocar = aoIrParaTreino)
            }
        }),
    ) {
        if (slot.alternativas.isNotEmpty()) {
            Opcoes(listOf(slot) + slot.alternativas, (listOf(slot) + slot.alternativas).find { it.id == ex.id }, { it?.nome.orEmpty() }) { o ->
                loja.escolherVariante(ex.slotId, o?.id ?: ex.slotId)
            }
        }
        if (animacao.tem) {
            Box(Modifier.fotoQueCresce("${treino.id}/$i").fillMaxWidth().superficie()) {
                ImagemDoExercicio(animacao, ex.nome)
                if (!animacao.confirmada) Selo("conferir", TipoSelo.SobreFoto, Modifier.padding(12.dp))
            }
        } else {
            Botao("Ver vídeo", Modifier.padding(top = 20.dp), icone = Icone.Video, aoTocar = verVideo)
        }
        if (!animacao.confirmada) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Botao("É esse", Modifier.weight(1f), Estilo.Sim, icone = Icone.Certo) { loja.escolherAnimacao(ex.id, animacao.banco) }
                Botao("Não é esse", Modifier.weight(1f), Estilo.Fraco, icone = Icone.Fechar, aoTocar = aoBuscar)
            }
            ex.avisoAnimacao?.let { Info(it) }
        }
        Cabeca(ex, entrada.series.size)
        if (bateuMaximo(ultima)) AvisoSubir(ex, ultima, entrada, podeUsar = treinando && pendente != null) { loja.subirCarga(ex, it) }
        UltimaVez(ex, ultima)
        if (treinando) {
            Series(ex, entrada, aberta, aoAbrir = { k -> escolhida = if (k == aberta && entrada.series[k].feita) null else k }, loja)
        } else if (ativa != null) {
            Info("Você está com outro treino em andamento, então aqui dá só para consultar.")
        }
        Row {
            if (animacao.tem) Botao("Ver vídeo", Modifier.weight(1f), Estilo.Texto, icone = Icone.Video, aoTocar = verVideo)
            Botao(if (animacao.tem) "Trocar imagem" else "Pôr imagem", Modifier.weight(1f), Estilo.Texto, icone = Icone.Galeria, aoTocar = aoBuscar)
        }
        Botao("Editar exercício", estilo = Estilo.Texto, icone = Icone.Editar, aoTocar = aoEditar)
    }
    if (procurando) CorDoTreino(treino.id) { ProcurarVideo(ex, loja) { procurando = false } }
}

@Composable
private fun Cabeca(ex: Exercicio, series: Int) = Column {
    Text(ex.nome, style = Letra.grande)
    if (ex.tambem != null) Text("também chamado de ${ex.tambem}", style = Letra.pequeno, color = cores.texto3)
    Text("$series × ${textoFaixa(ex)}", Modifier.padding(top = 2.dp, bottom = 4.dp), style = Letra.numero, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = area.texto)
    if (ex.dica.isNotEmpty()) Text(ex.dica, color = cores.texto3)
}

@Composable
private fun AvisoSubir(ex: Exercicio, ultima: Entrada?, entrada: Entrada, podeUsar: Boolean, aoUsar: (Double) -> Unit) {
    val nova = ultima?.let(::maiorCarga)?.plus(ex.passo)
    val jaSubiu = nova != null && entrada.series.any { (it.carga ?: 0.0) >= nova }
    Row(
        Modifier.fillMaxWidth().clip(Canto.cartao).background(cores.okFundo).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Desenho(Icone.Subir, tamanho = 24.dp, cor = cores.okTexto)
        Column(Modifier.weight(1f)) {
            Text(if (ex.tempo) "Aumenta o tempo" else "Sobe o peso", style = Letra.cartao, color = cores.okTexto)
            Text("Você fechou tudo no máximo da faixa na última vez.", style = Letra.pequeno, color = cores.okTexto)
        }
        if (podeUsar && nova != null && !jaSubiu) {
            Box(
                Modifier.toque { aoUsar(nova) }.clip(Canto.botao).background(cores.ok).heightIn(min = 44.dp).padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Usar ${num(nova)} ${if (ex.tempo) "s" else "kg"}", fontWeight = FontWeight.Bold, color = cores.sobreOk) }
        }
    }
}

@Composable
private fun UltimaVez(ex: Exercicio, ultima: Entrada?) {
    val forte = SpanStyle(fontWeight = FontWeight.SemiBold, color = cores.texto)
    Text(
        buildAnnotatedString {
            if (ultima != null) {
                append("Última vez: ")
                withStyle(forte) { append(textoSeries(ultima)) }
            } else {
                append("Primeira vez neste exercício. ")
                append(if (ex.tempo) "Pare quando perder a postura." else "Escolha uma carga leve para testar.")
            }
        },
        style = Letra.numero, color = cores.texto3,
    )
}

@Composable
private fun Series(ex: Exercicio, entrada: Entrada, aberta: Int?, aoAbrir: (Int) -> Unit, loja: Loja) {
    // Depois de marcar, traz a próxima série para a tela.
    val aVista = remember { BringIntoViewRequester() }
    var primeira by remember { mutableStateOf(true) }
    LaunchedEffect(aberta) {
        if (primeira) primeira = false else if (aberta != null) aVista.bringIntoView()
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        entrada.series.forEachIndexed { k, s ->
            val selecionada = k == aberta
            Column(
                Modifier.then(if (selecionada) Modifier.bringIntoViewRequester(aVista) else Modifier).fillMaxWidth().superficie()
                    .then(if (selecionada) Modifier.border(2.dp, area.texto.copy(alpha = 0.55f), Canto.cartao) else Modifier),
            ) {
                LinhaDaSerie(k, s, ex.tempo, selecionada) { aoAbrir(k) }
                AnimatedVisibility(selecionada) {
                    Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Passo(if (ex.tempo) "segundos" else "kg", s.carga, ex.passo, decimal = !ex.tempo, min = if (ex.tempo) 1.0 else 0.0) { loja.mudarCarga(ex, k, it) }
                        if (!ex.tempo) Passo("reps", s.reps?.toDouble(), 1.0, decimal = false, max = 100.0) { if (it != null) loja.mudarReps(ex, k, it.toInt()) }
                    }
                }
            }
        }
    }
}

@Composable
private fun LinhaDaSerie(k: Int, s: Serie, tempo: Boolean, aberta: Boolean, aoTocar: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = aoTocar)
            .semantics { stateDescription = (if (s.feita) "feita" else "por fazer") + if (aberta) ", aberta" else "" }
            .heightIn(min = 48.dp).padding(start = 12.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(if (s.feita) cores.ok else cores.neutroFundo), contentAlignment = Alignment.Center) {
            if (s.feita) Desenho(Icone.Certo, tamanho = 18.dp, cor = cores.sobreOk)
            else Text("${k + 1}", fontWeight = FontWeight.Bold, color = cores.neutroTexto)
        }
        Text("Série ${k + 1}", Modifier.weight(1f))
        Text(textoSerie(s, tempo), style = Letra.numero, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

private enum class Site(val nome: String, val endereco: String, val campo: String) {
    YouTube("Procurar no YouTube", "https://www.youtube.com/results", "search_query"),
    TikTok("Procurar no TikTok", "https://www.tiktok.com/search", "q"),
}

@Composable
private fun ProcurarVideo(ex: Exercicio, loja: Loja, aoFechar: () -> Unit) = Folha("Ver vídeo", aoFechar) { fechar ->
    val contexto = LocalContext.current
    for (site in Site.entries) {
        LinhaMenu(if (site == Site.YouTube) Icone.Video else Icone.Buscar, site.nome) {
            fechar {
                val busca = "${ex.nome} execução correta"
                val link = Uri.parse(site.endereco).buildUpon().appendQueryParameter(site.campo, busca).build()
                if (site == Site.TikTok) buscarNoTikTok(contexto, busca, link, loja) else abrirLink(contexto, link, loja)
            }
        }
    }
    CampoLink(null) { link -> fechar { loja.mudarLink(ex.id, link); loja.recado("Link guardado. “Ver vídeo” agora abre ele.") } }
}

/** Fixa um vídeo no exercício. Aceita o texto que o TikTok e o YouTube copiam junto com o link. */
@Composable
fun CampoLink(atual: String?, aoGuardar: (String) -> Unit) {
    var texto by rememberSaveable(atual) { mutableStateOf(atual.orEmpty()) }
    val link = acharLink(texto)
    CampoTexto(texto, "Achou um bom? Cole o link", exemplo = "https://", icone = Icone.Link) { texto = it }
    if (texto.isNotBlank() && link == null) Info("O link precisa começar com https://")
    Botao("Guardar link", estilo = Estilo.Fraco, ligado = link != null && link != atual) { aoGuardar(link!!) }
}

/** O normal, o de parte da Ásia e o Lite. */
private val TIKTOK = listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go")

/** Abre direto no app, mesmo que o Android prefira o navegador. Falso se nenhum aceitar esse endereço. */
private fun abrirNoTikTok(contexto: Context, link: Uri): Boolean = TIKTOK.any { pacote ->
    try {
        contexto.startActivity(Intent(Intent.ACTION_VIEW, link).setPackage(pacote))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) { // tela interna do app
        false
    }
}

private fun buscarNoTikTok(contexto: Context, busca: String, link: Uri, loja: Loja) {
    if (abrirNoTikTok(contexto, link)) return
    // O TikTok não documenta este endereço e pode ignorar a busca: o texto vai copiado, pronto para colar.
    if (abrirNoTikTok(contexto, Uri.Builder().scheme("snssdk1233").authority("search").appendQueryParameter("keyword", busca).build())) {
        contexto.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Busca", busca))
        loja.recado("Busca copiada, se precisar colar no TikTok.")
    } else abrirLink(contexto, link, loja)
}

private fun abrirLink(contexto: Context, link: Uri, loja: Loja) {
    val host = link.host.orEmpty()
    if ((host == "tiktok.com" || host.endsWith(".tiktok.com")) && abrirNoTikTok(contexto, link)) return
    try {
        contexto.startActivity(Intent(Intent.ACTION_VIEW, link))
    } catch (_: ActivityNotFoundException) {
        loja.recado("Não achei um app para abrir o vídeo.")
    }
}
