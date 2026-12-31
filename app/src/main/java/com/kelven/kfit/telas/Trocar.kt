package com.kelven.kfit.telas

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kelven.kfit.KFitApp
import com.kelven.kfit.LocalLoja
import com.kelven.kfit.dados.Estado
import com.kelven.kfit.dominio.Importado
import com.kelven.kfit.dominio.TreinosDeFora
import com.kelven.kfit.dominio.pedidoParaIA
import com.kelven.kfit.ui.Botao
import com.kelven.kfit.ui.CampoTexto
import com.kelven.kfit.ui.Chave
import com.kelven.kfit.ui.Confirmar
import com.kelven.kfit.ui.Estilo
import com.kelven.kfit.ui.Folha
import com.kelven.kfit.ui.Grupo
import com.kelven.kfit.ui.Icone
import com.kelven.kfit.ui.Info
import com.kelven.kfit.ui.Letra
import com.kelven.kfit.ui.LinhaMenu
import com.kelven.kfit.ui.Tela
import com.kelven.kfit.ui.cores
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Abre o seletor de arquivos. Serve para backup e para treino: o app descobre qual é. */
@Composable
fun rememberImportar(app: KFitApp): () -> Unit {
    val loja = LocalLoja.current
    val escopo = rememberCoroutineScope()
    val abrir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) escopo.launch { app.trocas.abrir(uri)?.let(loja::recado) }
    }
    // Qualquer tipo: nem todo gerenciador de arquivos reconhece .json.
    return { abrir.launch(arrayOf("*/*")) }
}

private fun treinosFeitos(n: Int) = if (n == 1) "1 treino feito" else "$n treinos feitos"

/** Aparece por cima de qualquer tela quando chega um arquivo ou uma resposta de IA. */
@Composable
fun FolhaImportar(app: KFitApp, pendente: Importado, estado: Estado, aoReceber: () -> Unit) {
    val loja = LocalLoja.current
    val escopo = rememberCoroutineScope()
    val fechar = app.trocas::esquecer
    when (pendente) {
        is Importado.Backup -> Confirmar(
            "Substituir seus dados?",
            "É um backup com ${treinosFeitos(pendente.dados.sessoes.size)}. Ele substitui tudo deste celular: ${treinosFeitos(estado.sessoes.size)}, seus treinos montados e ajustes.",
            "Substituir", perigo = true, aoFechar = fechar,
            aoSim = {
                escopo.launch { loja.recado(if (loja.restaurar(pendente.dados)) "Backup importado." else "Não consegui importar. Seus dados continuam como estavam.") }
                aoReceber()
            },
        )
        is Importado.Treinos -> ReceberTreinos(pendente.treinos, estado.plano.treinos.isEmpty(), estado.ativa != null, fechar) { trocar ->
            val erro = loja.receberTreinos(pendente.treinos, trocar)
            loja.recado(erro ?: "Pronto, treino importado.")
            if (erro == null) aoReceber()
        }
    }
}

@Composable
private fun ReceberTreinos(t: TreinosDeFora, vazio: Boolean, treinando: Boolean, aoFechar: () -> Unit, aoReceber: (Boolean) -> Unit) = Folha("Importar treino", aoFechar) { fechar ->
    for (x in t.treinos) {
        Text(x.nome, style = Letra.cartao)
        Text(x.exercicios.joinToString { it.nome.orEmpty() }, style = Letra.pequeno, color = cores.texto2)
    }
    Info("Confira antes de treinar, principalmente se veio de uma IA. Seu histórico não muda.")
    if (vazio) Botao("Usar este treino") { fechar { aoReceber(true) } }
    else {
        Botao("Adicionar aos meus") { fechar { aoReceber(false) } }
        if (treinando) Info("Para trocar os seus, conclua ou descarte antes o treino em andamento.")
        Botao("Trocar todos os meus", estilo = Estilo.Fraco, ligado = !treinando) { fechar { aoReceber(true) } }
    }
    Botao("Cancelar", estilo = Estilo.Texto) { fechar {} }
}

private fun enviar(contexto: Context, intencao: Intent, titulo: String) = try {
    contexto.startActivity(Intent.createChooser(intencao, titulo))
} catch (_: ActivityNotFoundException) {
}

@Composable
fun TelaCompartilhar(app: KFitApp, estado: Estado, aoVoltar: () -> Unit) {
    val loja = LocalLoja.current
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    val treinos = estado.plano.treinos.filter { it.exercicios.isNotEmpty() }
    var fora by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var ocupado by rememberSaveable { mutableStateOf(false) }
    val escolhidos = treinos.map { it.id } - fora.toSet()
    Tela(
        "Compartilhar treino", aoVoltar,
        rodape = {
            Botao(if (ocupado) "Preparando…" else "Enviar", grande = true, icone = Icone.Enviar, ligado = escolhidos.isNotEmpty() && !ocupado) {
                ocupado = true
                escopo.launch {
                    val uri: Uri? = app.trocas.compartilhar(escolhidos.toSet())
                    ocupado = false
                    if (uri == null) loja.recado("Não consegui montar o arquivo. Confira o espaço livre do celular.")
                    else enviar(contexto, Intent(Intent.ACTION_SEND).setType(contexto.contentResolver.getType(uri) ?: "application/octet-stream").putExtra(Intent.EXTRA_STREAM, uri)
                        .apply { clipData = ClipData.newRawUri(null, uri) }.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Enviar treino")
                }
            }
        },
    ) {
        Info("Vão os exercícios, as dicas e as suas fotos, vídeos e links. Seu histórico, suas cargas, regras e respostas não vão.")
        Grupo("Quais treinos") {
            for (t in treinos) Chave(t.nome, exercicios(t.exercicios.size), t.id !in fora) { ligado -> fora = if (ligado) fora - t.id else fora + t.id }
        }
        Info("Quem receber precisa ter o K-Fit. É só tocar no arquivo e escolher o K-Fit, ou importar em Ajustes, Meus treinos.")
    }
}

@Composable
fun TelaMontarComIA(app: KFitApp, estado: Estado, aoVoltar: () -> Unit, aoPerguntas: () -> Unit) {
    val loja = LocalLoja.current
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    var comPerfil by rememberSaveable { mutableStateOf(true) }
    var resposta by rememberSaveable { mutableStateOf("") }
    val perfil = estado.perfil.takeIf { comPerfil && !it.vazio }
    val pedido by produceState<String?>(null, perfil) { value = withContext(Dispatchers.Default) { pedidoParaIA(perfil, app.catalogo) } }
    val area = contexto.getSystemService(ClipboardManager::class.java)

    Tela("Montar com uma IA", aoVoltar) {
        Grupo("1. Mande o pedido") {
            Info("Serve ChatGPT, Gemini, Claude ou a que você preferir. O K-Fit não se conecta a nenhuma: você copia e cola.")
            if (estado.perfil.vazio) LinhaMenu(Icone.Perguntas, "Responder perguntas antes", "Opcional. Sem isso, a IA pergunta para você", aoTocar = aoPerguntas)
            else Chave("Incluir minhas respostas", "Objetivo, idade e cuidados vão no texto que você colar", comPerfil) { comPerfil = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Botao("Copiar", Modifier.weight(1f), icone = Icone.Copiar, ligado = pedido != null) {
                    area.setPrimaryClip(ClipData.newPlainText("Pedido de treino", pedido))
                    loja.recado("Pedido copiado. Cole na IA.")
                }
                Botao("Enviar", Modifier.weight(1f), Estilo.Fraco, icone = Icone.Enviar, ligado = pedido != null) {
                    enviar(contexto, Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, pedido), "Enviar pedido para")
                }
            }
        }
        Grupo("2. Traga a resposta") {
            Info("Copie a resposta inteira da IA e cole aqui. Não precisa limpar o texto.")
            Botao("Colar", estilo = Estilo.Fraco, icone = Icone.Copiar) {
                val copiado = area.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(contexto)?.toString().orEmpty()
                if (copiado.isBlank()) loja.recado("Não há texto copiado.") else resposta = copiado
            }
            CampoTexto(resposta, "Resposta da IA", exemplo = "{ \"treinos\": [ …", linhas = 4, maxLinhas = 8, mostrarRotulo = false) { resposta = it }
            Botao("Ler treino", ligado = resposta.isNotBlank()) { escopo.launch { app.trocas.abrirTexto(resposta)?.let(loja::recado) } }
        }
    }
}
