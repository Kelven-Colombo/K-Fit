package com.kelven.kfit.plataforma

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import java.io.File
import java.nio.ByteBuffer
import java.util.UUID
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** Fotos e vídeos que a pessoa põe nos exercícios. Ficam numa pasta do app; o resto do app só conhece o nome do arquivo. */
class Midia(private val contexto: Context) {
    private val pasta = File(contexto.filesDir, "midia").apply { mkdirs() }

    /** O nome pode vir de um arquivo importado: só aceita os que o próprio app cria. */
    fun arquivo(nome: String): File? = if (NOME.matches(nome)) File(pasta, nome).takeIf { it.isFile } else null

    fun novo(video: Boolean) = File(pasta, UUID.randomUUID().toString() + if (video) VIDEO else FOTO)

    /** Onde a câmera grava, antes de encolher. */
    fun paraCamera(video: Boolean): Uri = paraEnviar(File(pastaTemporaria("camera"), "captura" + if (video) VIDEO else FOTO))

    fun pastaTemporaria(nome: String) = File(contexto.cacheDir, nome).apply { mkdirs() }
    fun paraEnviar(arquivo: File): Uri = FileProvider.getUriForFile(contexto, "${contexto.packageName}.arquivos", arquivo)

    /** Copia a foto já virada e com no máximo 1280 de lado. Null se não der para ler. */
    suspend fun guardarFoto(origem: Uri): String? = tentar { destino ->
        withContext(Dispatchers.IO) {
            val medida = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            abrir(origem) { BitmapFactory.decodeStream(it, null, medida) }
            var reduz = 1
            while (maxOf(medida.outWidth, medida.outHeight) / (reduz * 2) >= LADO) reduz *= 2
            val lida = abrir(origem) { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = reduz }) } ?: return@withContext false
            val giro = when (abrir(origem) { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 0) }) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            val escala = (LADO.toFloat() / maxOf(lida.width, lida.height)).coerceAtMost(1f)
            val pronta = Bitmap.createBitmap(lida, 0, 0, lida.width, lida.height, Matrix().apply { postScale(escala, escala); postRotate(giro) }, true)
            destino.outputStream().use { pronta.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        }
    }(false)

    /** Guarda os primeiros 15 s, sem som e em tamanho de celular (uns 3 MB). */
    suspend fun guardarVideo(origem: Uri): String? = tentar { destino ->
        withContext(Dispatchers.Main) { encolher(origem, destino) } || withContext(Dispatchers.IO) { cortar(origem, destino) }
    }(true)

    private fun tentar(gravar: suspend (File) -> Boolean): suspend (Boolean) -> String? = { video ->
        val destino = novo(video)
        val deuCerto = try {
            gravar(destino)
        } catch (e: CancellationException) {
            destino.delete()
            throw e
        } catch (e: Exception) { // galeria, nuvem e formatos falham cada um de um jeito
            Log.w("K-Fit", "Mídia não lida", e)
            false
        }
        if (deuCerto) destino.name else null.also { destino.delete() }
    }

    private fun <T> abrir(uri: Uri, ler: (java.io.InputStream) -> T): T? = contexto.contentResolver.openInputStream(uri)?.use(ler)

    @OptIn(UnstableApi::class)
    private suspend fun encolher(origem: Uri, destino: File): Boolean = suspendCancellableCoroutine { espera ->
        val item = MediaItem.Builder().setUri(origem)
            .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setEndPositionMs(SEGUNDOS * 1000L).build()).build()
        val editado = EditedMediaItem.Builder(item).setRemoveAudio(true).setEffects(Effects(emptyList(), listOf(Presentation.createForShortSide(540)))).build()
        val composicao = Composition.Builder(EditedMediaItemSequence.withVideoFrom(listOf(editado)))
            .setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL).build()
        val codificador = DefaultEncoderFactory.Builder(contexto).setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(1_600_000).build()).build()
        val transformador = Transformer.Builder(contexto).setVideoMimeType(MimeTypes.VIDEO_H264).setEncoderFactory(codificador)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) = espera.resume(true)
                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                    Log.w("K-Fit", "Vídeo não convertido", exportException)
                    espera.resume(false)
                }
            }).build()
        espera.invokeOnCancellation { transformador.cancel() }
        transformador.start(composicao, destino.path)
    }

    /** Quando o celular não consegue converter: copia só a imagem dos primeiros 15 s, do jeito que foi gravada. */
    private fun cortar(origem: Uri, destino: File): Boolean {
        val leitor = MediaExtractor()
        val saida = MediaMuxer(destino.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        try {
            leitor.setDataSource(contexto, origem, null)
            val faixa = (0 until leitor.trackCount).firstOrNull { leitor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true } ?: return false
            val formato = leitor.getTrackFormat(faixa)
            leitor.selectTrack(faixa)
            if (formato.containsKey(MediaFormat.KEY_ROTATION)) saida.setOrientationHint(formato.getInteger(MediaFormat.KEY_ROTATION))
            val copia = saida.addTrack(formato)
            saida.start()
            val espaco = ByteBuffer.allocate(if (formato.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) formato.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE) else 4 * 1024 * 1024)
            val quadro = MediaCodec.BufferInfo()
            var total = 0L
            while (true) {
                val lidos = leitor.readSampleData(espaco, 0)
                if (lidos < 0 || leitor.sampleTime > SEGUNDOS * 1_000_000L) break
                total += lidos
                if (total > MAIOR_COPIA) return false
                quadro.set(0, lidos, leitor.sampleTime, if (leitor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
                saida.writeSampleData(copia, espaco, quadro)
                leitor.advance()
            }
            if (total == 0L) return false
            saida.stop()
            return true
        } finally {
            leitor.release()
            saida.release()
        }
    }

    /** Para o cartão: a foto, ou um quadro do meio do vídeo. */
    fun quadro(nome: String): Bitmap? {
        val a = arquivo(nome) ?: return null
        if (!nome.endsWith(VIDEO)) return BitmapFactory.decodeFile(a.path)
        val leitor = MediaMetadataRetriever()
        return try {
            leitor.setDataSource(a.path)
            val duracao = leitor.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0
            leitor.getFrameAtTime(duracao * 500)
        } catch (_: RuntimeException) {
            null
        } finally {
            leitor.release()
        }
    }

    /** Apaga o que nenhum exercício usa mais. Espera um dia, porque pode ser de uma importação ainda aberta. */
    suspend fun limpar(usados: Set<String>) = withContext(Dispatchers.IO) {
        pasta.listFiles().orEmpty().filter { it.name !in usados && System.currentTimeMillis() - it.lastModified() > 86_400_000 }.forEach { it.delete() }
    }

    companion object {
        const val SEGUNDOS = 15
        private const val LADO = 1280
        private const val MAIOR_COPIA = 40L * 1024 * 1024
        private const val FOTO = ".jpg"
        private const val VIDEO = ".mp4"
        private val NOME = Regex("[a-z0-9-]+\\.(jpg|mp4)")

        fun ehVideo(nome: String) = nome.endsWith(VIDEO)
        fun nomeValido(nome: String) = NOME.matches(nome)
    }
}
