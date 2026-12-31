package com.kelven.kfit

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import com.kelven.kfit.dados.Loja
import com.kelven.kfit.plataforma.AppNaTela
import com.kelven.kfit.ui.LocalMidia
import com.kelven.kfit.ui.TemaKFit
import com.kelven.kfit.ui.escuro
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

val LocalLoja = staticCompositionLocalOf<Loja> { error("sem Loja") }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        val app = application as KFitApp
        segurarAbertura(app.loja)
        if (savedInstanceState == null) {
            receber(intent)
            lifecycleScope.launch {
                val pronto = app.loja.estado.first { it.pronto }
                app.midia.limpar(pronto.animacoes.values.flatMap { it.arquivos }.toSet())
            }
        }
        setContent {
            val estado by app.loja.estado.collectAsState()
            val escuro = estado.tema.escuro(isSystemInDarkTheme())
            LaunchedEffect(escuro) {
                val barra = if (escuro) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(barra, barra)
            }
            CompositionLocalProvider(LocalLoja provides app.loja, LocalMidia provides app.midia) {
                TemaKFit(estado.tema) { Navegacao(app, estado) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receber(intent)
    }

    /** Treino ou backup aberto por outro app: arquivo ou texto. */
    private fun receber(intencao: Intent) {
        if (intencao.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return // voltou pelos recentes: já foi lido
        val arquivo = when (intencao.action) {
            Intent.ACTION_VIEW -> intencao.data
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intencao, Intent.EXTRA_STREAM, Uri::class.java)
            else -> return
        }
        val texto = intencao.getStringExtra(Intent.EXTRA_TEXT)
        val app = application as KFitApp
        lifecycleScope.launch {
            // Só endereço de conteúdo: "file:" poderia apontar para os dados do próprio app.
            val erro = when {
                arquivo?.scheme == "content" -> app.trocas.abrir(arquivo)
                texto != null -> app.trocas.abrirTexto(texto)
                else -> "Não consegui abrir esse arquivo."
            }
            erro?.let(app.loja::recado)
        }
    }

    /** Só desenha com os dados lidos, para não piscar no tema errado. Se demorar, a tela aparece assim mesmo. */
    private fun segurarAbertura(loja: Loja) {
        if (loja.estado.value.pronto) return
        val limite = SystemClock.uptimeMillis() + 1500
        val raiz = window.decorView
        raiz.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                val pode = loja.estado.value.run { pronto || erro != null } || SystemClock.uptimeMillis() > limite
                if (pode) raiz.viewTreeObserver.removeOnPreDrawListener(this) else raiz.postInvalidateOnAnimation()
                return pode
            }
        })
    }

    override fun onStart() {
        super.onStart()
        AppNaTela.visivel = true
    }

    override fun onStop() {
        AppNaTela.visivel = false
        super.onStop()
    }
}
