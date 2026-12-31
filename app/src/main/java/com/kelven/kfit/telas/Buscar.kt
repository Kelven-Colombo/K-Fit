package com.kelven.kfit.telas

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kelven.kfit.KFitApp
import com.kelven.kfit.LocalLoja
import com.kelven.kfit.dados.Estado
import com.kelven.kfit.dominio.Animacao
import com.kelven.kfit.dominio.ItemBanco
import com.kelven.kfit.dominio.animacaoDe
import com.kelven.kfit.plataforma.Midia
import com.kelven.kfit.ui.Botao
import com.kelven.kfit.ui.CampoTexto
import com.kelven.kfit.ui.Canto
import com.kelven.kfit.ui.Estilo
import com.kelven.kfit.ui.FotosDoExercicio
import com.kelven.kfit.ui.Grupo
import com.kelven.kfit.ui.Icone
import com.kelven.kfit.ui.ImagemDoExercicio
import com.kelven.kfit.ui.Info
import com.kelven.kfit.ui.Letra
import com.kelven.kfit.ui.Secao
import com.kelven.kfit.ui.Tela
import com.kelven.kfit.ui.Vazio
import com.kelven.kfit.ui.cores
import com.kelven.kfit.ui.superficie
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** O que mostrar no exercício: foto ou vídeo da pessoa, link, ou as fotos do banco. */
@Composable
fun TelaBuscar(app: KFitApp, treinoId: String, i: Int, estado: Estado, aoVoltar: () -> Unit) {
    val slot = estado.plano.treinoPorId(treinoId)?.exercicios?.getOrNull(i)
    if (slot == null) {
        Tela("Imagem", aoVoltar) { Vazio("Esse exercício não existe mais no plano.") }
        return
    }
    val loja = LocalLoja.current
    val ex = slot.resolver(estado.variantes)
    // O de quando a tela abriu: escolher outro não pode embaralhar a lista enquanto ela sai.
    val atual: String? = remember { animacaoDe(ex, estado.animacoes).banco }
    val link = animacaoDe(ex, estado.animacoes).link
    var texto by rememberSaveable { mutableStateOf("") }
    var ocupado by remember { mutableStateOf(false) }
    val achados by produceState<List<ItemBanco>?>(null, texto) {
        // Sem fotos de referência, começa pelo nome do exercício.
        value = withContext(Dispatchers.Default) { app.busca.buscar(texto.ifBlank { if (atual ?: ex.banco == null) ex.nome else "" }, atual ?: ex.banco) }
    }
    val lista = rememberLazyListState()
    LaunchedEffect(texto) { if (texto.isNotEmpty() && lista.firstVisibleItemIndex > 1) lista.scrollToItem(1) }

    val usar = { banco: String? ->
        loja.escolherAnimacao(ex.id, banco)
        loja.recado(if (banco != null) "Imagem trocada." else "Exercício ficou sem imagem.")
        aoVoltar()
    }
    Tela(
        "Imagem do exercício", aoVoltar, treinoId, rolagem = null,
        rodape = { Botao("Usar sem imagem", estilo = Estilo.Fraco) { usar(null) } },
    ) {
        LazyColumn(Modifier.fillMaxSize(), lista, contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Grupo("Do seu aparelho") {
                    MidiaPropria(app.midia, ocupado, aoOcupar = { ocupado = it }) { arquivo, fim ->
                        loja.usarArquivo(ex.id, arquivo, fim)
                        loja.recado("Pronto. Já aparece no exercício.")
                        aoVoltar()
                    }
                }
            }
            item {
                Grupo("Link de vídeo") {
                    CampoLink(link) { loja.mudarLink(ex.id, it); loja.recado("Link guardado. “Ver vídeo” agora abre ele.") }
                    if (link != null) Botao("Tirar link", estilo = Estilo.Texto) { loja.mudarLink(ex.id, null) }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Secao("Fotos do app")
                    CampoTexto(texto, "Buscar exercício", exemplo = "Ex.: supino, voador", icone = Icone.Buscar, mostrarRotulo = false, busca = true) { texto = it }
                }
            }
            val r = achados ?: return@LazyColumn
            if (r.isEmpty()) item { Vazio("Nada com esse nome. Tente só o músculo (“ombro”) ou o aparelho (“polia”).") }
            items(r, key = { it.id }) { Resultado(it, app.busca.nomePt(it), it.id == atual) { usar(it.id) } }
        }
    }
}

private class GravarVideo : ActivityResultContracts.CaptureVideo() {
    override fun createIntent(context: Context, input: Uri): Intent = super.createIntent(context, input).putExtra(MediaStore.EXTRA_DURATION_LIMIT, Midia.SEGUNDOS)
}

/** Um vídeo, uma foto, ou duas: início e fim do movimento. */
@Composable
private fun MidiaPropria(midia: Midia, ocupado: Boolean, aoOcupar: (Boolean) -> Unit, aoPronto: (String, String?) -> Unit) {
    val loja = LocalLoja.current
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    /** Foto do início já tirada, esperando a do fim. */
    var inicio by rememberSaveable { mutableStateOf<String?>(null) }

    /** Guarda o que veio e só segue se tudo deu certo. */
    fun guardar(origens: List<Uri>, video: Boolean, depois: (List<String>) -> Unit) {
        aoOcupar(true)
        escopo.launch {
            val nomes = origens.map { if (video) midia.guardarVideo(it) else midia.guardarFoto(it) }
            aoOcupar(false)
            if (null !in nomes) depois(nomes.filterNotNull())
            else loja.recado(if (video) "Não consegui usar esse vídeo. Tente gravar outro." else "Não consegui abrir essa foto.")
        }
    }
    // O endereço da captura é sempre o mesmo, então vale mesmo se o Android fechar o app enquanto a câmera está aberta.
    val foto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { tirou ->
        if (tirou) guardar(listOf(midia.paraCamera(false)), false) { (nova) ->
            val antes = inicio
            if (antes == null) inicio = nova else aoPronto(antes, nova)
        }
    }
    val video = rememberLauncherForActivityResult(remember { GravarVideo() }) { if (it) guardar(listOf(midia.paraCamera(true)), true) { (novo) -> aoPronto(novo, null) } }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(2)) { escolhidas ->
        val filme = escolhidas.find { contexto.contentResolver.getType(it)?.startsWith("video") == true }
        // Dois itens com um vídeo no meio: fica o vídeo, que mostra mais.
        if (filme != null) guardar(listOf(filme), true) { (novo) -> aoPronto(novo, null) }
        else if (escolhidas.isNotEmpty()) guardar(escolhidas.take(2), false) { aoPronto(it[0], it.getOrNull(1)) }
    }
    val abrir = { acao: () -> Unit ->
        try {
            acao()
        } catch (_: ActivityNotFoundException) {
            loja.recado("Não achei um app de câmera ou galeria.")
        }
    }
    val tirar = { abrir { foto.launch(midia.paraCamera(false)) } }
    val primeira = inicio
    if (ocupado) Info("Preparando… leva alguns segundos.")
    else if (primeira == null) Info("Filme até ${Midia.SEGUNDOS} s, sem som, ou tire duas fotos: uma do início e outra do fim do movimento.")

    if (primeira != null) {
        ImagemDoExercicio(Animacao(null, true, primeira), "início", Modifier.clip(Canto.botao))
        Info("Agora a do fim do movimento. Tente ficar no mesmo lugar.")
        Botao("Tirar a do fim", icone = Icone.Camera, ligado = !ocupado, aoTocar = tirar)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Botao("Usar só esta", Modifier.weight(1f), Estilo.Fraco, ligado = !ocupado) { aoPronto(primeira, null) }
            Botao("Refazer", Modifier.weight(1f), Estilo.Fraco, ligado = !ocupado) { inicio = null; tirar() }
        }
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Botao("Filmar", Modifier.weight(1f), icone = Icone.Video, ligado = !ocupado) { abrir { video.launch(midia.paraCamera(true)) } }
        Botao("Fotos", Modifier.weight(1f), Estilo.Fraco, icone = Icone.Camera, ligado = !ocupado, aoTocar = tirar)
    }
    Botao("Escolher da galeria", estilo = Estilo.Fraco, icone = Icone.Galeria, ligado = !ocupado) {
        abrir {
            galeria.launch(PickVisualMediaRequest.Builder().setMediaType(ActivityResultContracts.PickVisualMedia.ImageAndVideo).setOrderedSelection(true).build())
        }
    }
}

@Composable
private fun Resultado(item: ItemBanco, nomePt: String?, atual: Boolean, aoUsar: () -> Unit) {
    Column(Modifier.fillMaxWidth().superficie()) {
        FotosDoExercicio(item.id, nomePt ?: item.nome)
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp)) {
            Text(nomePt ?: item.nome, style = Letra.cartao)
            Text(listOfNotNull(item.nome.takeIf { nomePt != null }, item.descricao).joinToString(" · "), Modifier.padding(top = 2.dp, bottom = 10.dp), style = Letra.pequeno, color = cores.texto3)
            Botao(if (atual) "É esse mesmo" else "Usar este", estilo = Estilo.Fraco, aoTocar = aoUsar)
        }
    }
}
