package com.kelven.kfit.ui

import android.content.res.AssetManager
import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.util.LruCache
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.kelven.kfit.dominio.Animacao
import com.kelven.kfit.plataforma.Midia
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** As duas fotos do exercício, lidas de assets/banco. */
private object Fotos {
    class Par(val inicio: ImageBitmap, val fim: ImageBitmap)

    private val memoria = object : LruCache<String, Par>(40 * 1024 * 1024) {
        override fun sizeOf(chave: String, par: Par) = 4 * (par.inicio.width * par.inicio.height + par.fim.width * par.fim.height)
    }

    fun prontas(banco: String): Par? = memoria.get(banco)

    suspend fun ler(assets: AssetManager, banco: String): Par? = prontas(banco) ?: withContext(Dispatchers.IO) {
        fun foto(n: Int) = assets.open("banco/$banco/$n.webp").use(BitmapFactory::decodeStream)?.asImageBitmap()
        try {
            val inicio = foto(0)
            val fim = foto(1)
            if (inicio == null || fim == null) null else Par(inicio, fim).also { memoria.put(banco, it) }
        } catch (_: IOException) {
            null // backup com foto de outra versão do banco
        }
    }
}

private sealed interface Carga {
    data object Lendo : Carga
    data object Falhou : Carga
    class Pronta(val par: Fotos.Par) : Carga
}

/** Alterna as duas fotos do exercício a cada segundo. `mini` = no cartão, preenchendo o espaço. */
@Composable
fun FotosDoExercicio(banco: String?, nome: String, modifier: Modifier = Modifier, mini: Boolean = false) {
    val tamanho = if (mini) modifier.fillMaxSize() else modifier.fillMaxWidth().aspectRatio(1.5f)
    val assets = LocalContext.current.assets
    val carga by produceState<Carga>(banco?.let(Fotos::prontas)?.let(Carga::Pronta) ?: Carga.Lendo, banco) {
        value = banco?.let { Fotos.ler(assets, it) }?.let(Carga::Pronta) ?: Carga.Falhou
    }
    when (val c = carga) {
        Carga.Lendo -> Box(tamanho.background(cores.fundoFoto))
        Carga.Falhou -> Box(tamanho.background(cores.cartaoInterno), contentAlignment = Alignment.Center) {
            if (banco == null || mini) Desenho(Icone.Video, tamanho = if (mini) 26.dp else 40.dp, cor = cores.texto3)
            else Text("Imagem indisponível", color = cores.texto3)
        }
        is Carga.Pronta -> Alternando(c.par.inicio, c.par.fim, nome, tamanho, mini)
    }
}

/** Início e fim do movimento, um segundo cada. */
@Composable
private fun Alternando(inicio: ImageBitmap, fim: ImageBitmap, nome: String, modifier: Modifier, mini: Boolean) {
    val segunda = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(880)
            segunda.animateTo(1f, tween(120))
            delay(880)
            segunda.animateTo(0f, tween(120))
        }
    }
    val escala = if (mini) ContentScale.Crop else ContentScale.Fit
    Box(modifier.background(cores.fundoFoto).semantics { contentDescription = "Movimento: $nome"; role = Role.Image }) {
        // Cada uma some para a outra aparecer: fotos próprias podem ter formatos diferentes.
        Image(inicio, null, Modifier.fillMaxSize().graphicsLayer { alpha = if (segunda.value == 1f) 0f else 1f }, contentScale = escala)
        Image(fim, null, Modifier.fillMaxSize().graphicsLayer { alpha = segunda.value }, contentScale = escala)
    }
}

/** O que a pessoa escolheu para o exercício: foto ou vídeo próprio, ou as fotos do banco. */
@Composable
fun ImagemDoExercicio(animacao: Animacao, nome: String, modifier: Modifier = Modifier, mini: Boolean = false) {
    val proprio = animacao.arquivo
    if (proprio == null) FotosDoExercicio(animacao.banco, nome, modifier, mini) else ArquivoProprio(proprio, animacao.arquivo2, nome, modifier, mini)
}

private val quadros = object : LruCache<String, ImageBitmap>(30 * 1024 * 1024) {
    override fun sizeOf(chave: String, valor: ImageBitmap) = 4 * valor.width * valor.height
}

/** No cartão, um quadro parado; na tela do exercício, o vídeo roda sem som e sem parar. */
@Composable
private fun ArquivoProprio(arquivo: String, fim: String?, nome: String, modifier: Modifier, mini: Boolean) {
    val midia = LocalMidia.current
    val q = lerQuadro(arquivo)
    val q2 = fim?.let { lerQuadro(it) }
    // Vídeo em pé ocuparia a tela toda: a altura para no quadrado.
    val formato = if (q == null) 1.5f else (q.width.toFloat() / q.height).coerceIn(1f, 2f)
    val tamanho = if (mini) modifier.fillMaxSize() else modifier.fillMaxWidth().aspectRatio(formato)
    if (q != null && q2 != null) return Alternando(q, q2, nome, tamanho, mini)
    Box(tamanho.background(cores.fundoFoto).semantics { contentDescription = "Movimento: $nome"; role = Role.Image }) {
        if (q != null) Image(q, null, Modifier.fillMaxSize(), contentScale = if (mini) ContentScale.Crop else ContentScale.Fit)
        if (!mini && q != null && Midia.ehVideo(arquivo)) midia.arquivo(arquivo)?.let { Video(it.path, q.width.toFloat() / q.height, Modifier.align(Alignment.Center)) }
    }
}

@Composable
private fun lerQuadro(arquivo: String): ImageBitmap? {
    val midia = LocalMidia.current
    val quadro by produceState(quadros.get(arquivo), arquivo) {
        if (value == null) value = withContext(Dispatchers.IO) { midia.quadro(arquivo)?.asImageBitmap()?.also { quadros.put(arquivo, it) } }
    }
    return quadro
}

@Composable
private fun Video(caminho: String, formato: Float, modifier: Modifier) {
    val tocador = remember(caminho) { MediaPlayer() }
    DisposableEffect(tocador) { onDispose { tocador.release() } }
    LifecycleResumeEffect(tocador) {
        runCatching { tocador.start() }
        onPauseOrDispose { runCatching { tocador.pause() } }
    }
    AndroidView(
        factory = { contexto ->
            TextureView(contexto).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(superficie: SurfaceTexture, largura: Int, altura: Int) {
                        // Arquivo ruim: fica o quadro parado que está atrás.
                        runCatching {
                            tocador.setSurface(Surface(superficie))
                            tocador.setDataSource(caminho)
                            tocador.isLooping = true
                            tocador.setVolume(0f, 0f)
                            tocador.setOnPreparedListener { it.start() }
                            tocador.setOnErrorListener { _, _, _ -> true }
                            tocador.prepareAsync()
                        }
                    }
                    override fun onSurfaceTextureSizeChanged(superficie: SurfaceTexture, largura: Int, altura: Int) = Unit
                    override fun onSurfaceTextureDestroyed(superficie: SurfaceTexture) = true
                    override fun onSurfaceTextureUpdated(superficie: SurfaceTexture) = Unit
                }
                isOpaque = false
            }
        },
        modifier = modifier.fillMaxSize().wrapContentSize().aspectRatio(formato, matchHeightConstraintsFirst = formato < 1f),
    )
}

val LocalMidia = staticCompositionLocalOf<Midia> { error("sem Midia") }

// ---------- A foto do cartão cresce ao abrir o exercício e encolhe ao voltar ----------

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalTransicao = compositionLocalOf<SharedTransitionScope?> { null }
val LocalTela = compositionLocalOf<AnimatedVisibilityScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.fotoQueCresce(chave: String): Modifier {
    val transicao = LocalTransicao.current ?: return this
    val tela = LocalTela.current ?: return this
    return with(transicao) { this@fotoQueCresce.sharedBounds(rememberSharedContentState("foto/$chave"), tela) }
}
