package com.kelven.kfit.dados

import android.content.Context
import android.net.Uri
import com.kelven.kfit.dominio.Catalogo
import com.kelven.kfit.dominio.EscolhaAnimacao
import com.kelven.kfit.dominio.ImportacaoInvalida
import com.kelven.kfit.dominio.Importado
import com.kelven.kfit.dominio.Plano
import com.kelven.kfit.dominio.lerImportado
import com.kelven.kfit.dominio.montarBackup
import com.kelven.kfit.dominio.montarCompartilhado
import com.kelven.kfit.plataforma.Midia
import java.io.BufferedInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Entrada e saída de arquivos: backup e treinos compartilhados.
 * Sem foto ou vídeo próprio, é um JSON simples; com eles, um ZIP com o JSON e a pasta "midia".
 */
class Trocas(private val contexto: Context, private val loja: Loja, private val midia: Midia, private val modelo: Plano, private val catalogo: () -> Catalogo) {
    private val _pendente = MutableStateFlow<Importado?>(null)

    /** Lido e conferido, esperando a pessoa decidir o que fazer. */
    val pendente: StateFlow<Importado?> = _pendente.asStateFlow()
    fun esquecer() { _pendente.value = null }

    // ---------- Sair ----------

    private fun arquivosDe(animacoes: Map<String, EscolhaAnimacao>): List<File> = animacoes.values.flatMap { it.arquivos }.distinct().mapNotNull(midia::arquivo)

    fun nomeDoBackup(data: String): String = "k-fit-backup-$data" + if (arquivosDe(loja.dados().animacoes).isEmpty()) ".json" else ".zip"

    suspend fun exportarBackup(destino: Uri): Boolean = withContext(Dispatchers.IO) {
        val dados = loja.dados()
        try {
            // "wt" apaga o conteúdo antigo ao gravar por cima de um arquivo maior.
            contexto.contentResolver.openOutputStream(destino, "wt")!!.use { escrever(it, montarBackup(dados, Instant.now()), arquivosDe(dados.animacoes)) }
            true
        } catch (_: Exception) { // cada provedor (Drive, arquivos) falha de um jeito
            false
        }
    }

    /** Monta o arquivo dos treinos escolhidos e devolve o endereço para enviar. */
    suspend fun compartilhar(treinos: Set<String>): Uri? = withContext(Dispatchers.IO) {
        val e = loja.estado.value
        val escolhidos = e.plano.treinos.filter { it.id in treinos }
        val ids = escolhidos.flatMap { t -> t.exercicios.flatMap { x -> listOf(x.id) + x.alternativas.map { it.id } } }.toSet()
        val arquivos = arquivosDe(e.animacoes.filterKeys { it in ids })
        try {
            val pasta = midia.pastaTemporaria("enviar").apply { listFiles()?.forEach { it.delete() } }
            val arquivo = File(pasta, "treino-k-fit" + if (arquivos.isEmpty()) ".json" else ".zip")
            arquivo.outputStream().use { escrever(it, montarCompartilhado(escolhidos, e.animacoes), arquivos) }
            midia.paraEnviar(arquivo)
        } catch (_: IOException) {
            null
        }
    }

    private fun escrever(saida: OutputStream, texto: String, arquivos: List<File>) {
        if (arquivos.isEmpty()) return saida.write(texto.toByteArray())
        ZipOutputStream(saida.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(DADOS))
            zip.write(texto.toByteArray())
            for (a in arquivos) {
                zip.putNextEntry(ZipEntry(PASTA + a.name))
                a.inputStream().use { it.copyTo(zip) }
            }
        }
    }

    // ---------- Entrar ----------

    /** Devolve o erro para mostrar, ou null se ficou em [pendente]. */
    suspend fun abrir(origem: Uri): String? = ler {
        val entrada = contexto.contentResolver.openInputStream(origem) ?: throw IOException("sem conteúdo")
        BufferedInputStream(entrada).use { e ->
            e.mark(4)
            val zip = e.read() == 'P'.code && e.read() == 'K'.code
            e.reset()
            if (zip) lerZip(e) else e.lerAte(MAX_TEXTO).decodeToString() to emptyMap()
        }
    }

    suspend fun abrirTexto(texto: String): String? = ler { texto to emptyMap() }

    private suspend fun ler(origem: () -> Pair<String, Map<String, String>>): String? = withContext(Dispatchers.IO) {
        try {
            val (texto, arquivos) = origem()
            _pendente.value = when (val i = lerImportado(texto, modelo, catalogo())) {
                is Importado.Backup -> i.copy(dados = i.dados.copy(animacoes = trocarNomes(i.dados.animacoes, arquivos)))
                is Importado.Treinos -> i.copy(treinos = i.treinos.copy(animacoes = trocarNomes(i.treinos.animacoes, arquivos)))
            }
            null
        } catch (e: ImportacaoInvalida) {
            e.message
        } catch (_: IOException) {
            "Não consegui abrir esse arquivo."
        } catch (_: SecurityException) {
            "Não consegui abrir esse arquivo."
        } catch (_: IllegalArgumentException) { // nome estranho dentro do zip
            "Esse arquivo está danificado."
        }
    }

    /** Os arquivos entram com nome novo, para nunca escrever por cima dos que já existem. */
    private fun trocarNomes(animacoes: Map<String, EscolhaAnimacao>, nomes: Map<String, String>) = animacoes.mapValues { (_, a) ->
        val novo = nomes[a.arquivo]
        when {
            a.arquivo == null -> a
            novo != null -> a.copy(arquivo = novo, arquivo2 = nomes[a.arquivo2])
            else -> a.copy(arquivo = null, arquivo2 = null, status = if (a.banco == null) EscolhaAnimacao.PADRAO else a.status)
        }
    }

    private fun lerZip(entrada: InputStream): Pair<String, Map<String, String>> {
        var texto: String? = null
        val nomes = mutableMapOf<String, String>()
        ZipInputStream(entrada).use { zip ->
            var item = zip.nextEntry
            while (item != null) {
                val nome = item.name.removePrefix(PASTA)
                if (item.name == DADOS) texto = zip.lerAte(MAX_TEXTO).decodeToString()
                else if (item.name != nome && Midia.nomeValido(nome) && nomes.size < MAX_ARQUIVOS) {
                    val destino = midia.novo(Midia.ehVideo(nome))
                    destino.outputStream().use { zip.copiarAte(MAX_ARQUIVO, it) }
                    nomes[nome] = destino.name
                }
                item = zip.nextEntry
            }
        }
        return (texto ?: throw ImportacaoInvalida("Esse arquivo não é do K-Fit.")) to nomes
    }

    private fun InputStream.lerAte(limite: Int) = java.io.ByteArrayOutputStream().also { copiarAte(limite, it) }.toByteArray()

    private fun InputStream.copiarAte(limite: Int, saida: OutputStream) {
        val parte = ByteArray(64 * 1024)
        var total = 0
        while (true) {
            val n = read(parte)
            if (n < 0) return
            total += n
            if (total > limite) throw ImportacaoInvalida("Esse arquivo é grande demais.")
            saida.write(parte, 0, n)
        }
    }

    private companion object {
        const val DADOS = "dados.json"
        const val PASTA = "midia/"
        const val MAX_TEXTO = 20 * 1024 * 1024
        const val MAX_ARQUIVO = 60 * 1024 * 1024
        const val MAX_ARQUIVOS = 300
    }
}
