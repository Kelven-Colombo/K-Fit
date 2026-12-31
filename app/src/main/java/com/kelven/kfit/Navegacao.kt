package com.kelven.kfit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.kelven.kfit.dados.Estado
import com.kelven.kfit.dados.Recado
import com.kelven.kfit.telas.CaminhosDoEditor
import com.kelven.kfit.telas.Escolha
import com.kelven.kfit.telas.FolhaImportar
import com.kelven.kfit.telas.TelaAjustes
import com.kelven.kfit.telas.TelaBuscar
import com.kelven.kfit.telas.TelaCompartilhar
import com.kelven.kfit.telas.TelaEditarExercicio
import com.kelven.kfit.telas.TelaEditarRegras
import com.kelven.kfit.telas.TelaEditarTreino
import com.kelven.kfit.telas.TelaEscolherExercicio
import com.kelven.kfit.telas.TelaExercicio
import com.kelven.kfit.telas.TelaFim
import com.kelven.kfit.telas.TelaHistorico
import com.kelven.kfit.telas.TelaHistoricoExercicio
import com.kelven.kfit.telas.TelaInicio
import com.kelven.kfit.telas.TelaMeusTreinos
import com.kelven.kfit.telas.TelaMontarComIA
import com.kelven.kfit.telas.TelaPerguntas
import com.kelven.kfit.telas.TelaRecomendacoes
import com.kelven.kfit.telas.TelaRegra
import com.kelven.kfit.telas.TelaRegras
import com.kelven.kfit.telas.TelaSessao
import com.kelven.kfit.telas.TelaTreino
import com.kelven.kfit.telas.rememberImportar
import com.kelven.kfit.ui.Aba
import com.kelven.kfit.ui.Canto
import com.kelven.kfit.ui.Letra
import com.kelven.kfit.ui.LocalTela
import com.kelven.kfit.ui.LocalTransicao
import com.kelven.kfit.ui.Saida
import com.kelven.kfit.ui.Vazio
import com.kelven.kfit.ui.cores
import com.kelven.kfit.ui.fundoDoApp
import kotlinx.serialization.Serializable

@Serializable data object RotaInicio
@Serializable data object RotaTreino
/** `i` = posição no treino. */
@Serializable data class RotaExercicio(val treino: String, val i: Int)
@Serializable data class RotaBuscar(val treino: String, val i: Int)
@Serializable data class RotaFim(val sessao: String)
@Serializable data object RotaHistorico
@Serializable data class RotaHistoricoExercicio(val exercicio: String)
@Serializable data class RotaSessao(val sessao: String)
@Serializable data object RotaRegras
@Serializable data object RotaAjustes
@Serializable data object RotaMeusTreinos
@Serializable data class RotaEditarTreino(val treino: String)
@Serializable data class RotaEditarExercicio(val treino: String, val i: Int)
/** `i` só vale para trocar ou pôr alternativa. */
@Serializable data class RotaEscolher(val treino: String, val i: Int, val escolha: Escolha)
@Serializable data object RotaCompartilhar
@Serializable data object RotaMontarComIA
@Serializable data object RotaPerguntas
@Serializable data object RotaRecomendacoes
@Serializable data object RotaEditarRegras
@Serializable data class RotaRegra(val i: Int)

private fun <T> curva() = tween<T>(260, easing = Saida)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Navegacao(app: KFitApp, estado: Estado) {
    Box(Modifier.fillMaxSize().fundoDoApp()) {
        when {
            estado.erro != null -> Box(Modifier.safeDrawingPadding().padding(16.dp)) { Vazio(estado.erro) }
            estado.pronto -> SharedTransitionLayout {
                CompositionLocalProvider(LocalTransicao provides this) { Telas(app, estado, rememberNavController()) }
            }
        }
        Aviso(estado.recado, Modifier.align(Alignment.TopCenter))
    }
}

@Composable
private fun Telas(app: KFitApp, estado: Estado, nav: NavHostController) {
    val passo = with(LocalDensity.current) { 32.dp.roundToPx() }
    val voltar: () -> Unit = { if (nav.previousBackStackEntry != null) nav.popBackStack() }

    /** As abas ficam sempre um nível acima do Início: voltar leva para ele. */
    val trocarAba = { aba: Aba ->
        when (aba) {
            Aba.Treino -> nav.popBackStack(RotaInicio, inclusive = false)
            Aba.Historico -> nav.abrirAba(RotaHistorico)
            Aba.Regras -> nav.abrirAba(RotaRegras)
            Aba.Ajustes -> nav.abrirAba(RotaAjustes)
        }
        Unit
    }
    val ir = CaminhosDoEditor(
        treino = { nav.navigate(RotaEditarTreino(it)) }, exercicio = { t, i -> nav.navigate(RotaEditarExercicio(t, i)) },
        adicionar = { nav.navigate(RotaEscolher(it, -1, Escolha.Adicionar)) }, importar = rememberImportar(app),
        ia = { nav.navigate(RotaMontarComIA) }, compartilhar = { nav.navigate(RotaCompartilhar) },
    )
    val perguntas = { nav.navigate(RotaPerguntas) }
    val meusTreinos = { nav.navigate(RotaMeusTreinos) }

    // Pode chegar de fora do app, em qualquer tela.
    val pendente by app.trocas.pendente.collectAsState()
    pendente?.let { FolhaImportar(app, it, estado) { nav.popBackStack(RotaInicio, inclusive = false) } }

    NavHost(
        nav, RotaInicio, Modifier.fillMaxSize(),
        enterTransition = { fadeIn(curva()) + slideInHorizontally(curva()) { passo } },
        exitTransition = { fadeOut(tween(130)) },
        popEnterTransition = { fadeIn(curva()) + slideInHorizontally(curva()) { -passo } },
        popExitTransition = { fadeOut(tween(130)) },
    ) {
        tela<RotaInicio> {
            TelaInicio(
                estado, trocarAba, aoAbrirTreino = { nav.navigate(RotaTreino) }, aoAbrirExercicio = { treino, i -> nav.navigate(RotaExercicio(treino, i)) },
                aoTreinos = meusTreinos, aoPerguntas = perguntas, ir = ir,
            )
        }
        tela<RotaTreino> {
            TelaTreino(
                estado.plano, estado, voltar, aoAbrirExercicio = { treino, i -> nav.navigate(RotaExercicio(treino, i)) },
                aoTerminar = { id -> nav.navigate(RotaFim(id)) { popUpTo(RotaInicio) } },
            )
        }
        tela<RotaExercicio> { entrada ->
            val rota = entrada.toRoute<RotaExercicio>()
            TelaExercicio(
                estado.plano, rota.treino, rota.i, estado, voltar,
                aoTrocar = { i -> nav.navigate(RotaExercicio(rota.treino, i)) { popUpTo<RotaExercicio> { inclusive = true } } },
                aoBuscar = { nav.navigate(RotaBuscar(rota.treino, rota.i)) },
                aoEditar = { nav.navigate(RotaEditarExercicio(rota.treino, rota.i)) },
                aoIrParaTreino = { if (!nav.popBackStack(RotaTreino, inclusive = false)) nav.navigate(RotaTreino) { popUpTo(RotaInicio) } },
            )
        }
        tela<RotaBuscar> { entrada ->
            val rota = entrada.toRoute<RotaBuscar>()
            TelaBuscar(app, rota.treino, rota.i, estado, voltar)
        }
        tela<RotaFim> { entrada -> TelaFim(estado.plano, entrada.toRoute<RotaFim>().sessao, estado, voltar) }
        tela<RotaHistorico> {
            TelaHistorico(estado.plano, estado, trocarAba, { nav.navigate(RotaHistoricoExercicio(it)) }, { nav.navigate(RotaSessao(it)) })
        }
        tela<RotaHistoricoExercicio> { entrada -> TelaHistoricoExercicio(entrada.toRoute<RotaHistoricoExercicio>().exercicio, estado, voltar) }
        tela<RotaSessao> { entrada -> TelaSessao(estado.plano, entrada.toRoute<RotaSessao>().sessao, estado, voltar) }
        tela<RotaRegras> { TelaRegras(estado, trocarAba, aoEditar = { nav.navigate(RotaEditarRegras) }, aoPerguntas = perguntas) }
        tela<RotaAjustes> { TelaAjustes(app, estado, trocarAba, meusTreinos, perguntas) }

        tela<RotaMeusTreinos> { TelaMeusTreinos(estado, voltar, ir) }
        tela<RotaEditarTreino> { entrada -> TelaEditarTreino(entrada.toRoute<RotaEditarTreino>().treino, estado, voltar, ir) }
        tela<RotaEditarExercicio> { entrada ->
            val rota = entrada.toRoute<RotaEditarExercicio>()
            TelaEditarExercicio(
                rota.treino, rota.i, estado, voltar, aoImagem = { nav.navigate(RotaBuscar(rota.treino, rota.i)) },
                aoTrocar = { nav.navigate(RotaEscolher(rota.treino, rota.i, Escolha.Trocar)) },
                aoAlternativa = { nav.navigate(RotaEscolher(rota.treino, rota.i, Escolha.Alternativa)) },
            )
        }
        tela<RotaEscolher> { entrada ->
            val rota = entrada.toRoute<RotaEscolher>()
            TelaEscolherExercicio(app, rota.treino, rota.i, rota.escolha, estado, voltar) { i -> ir.exercicio(rota.treino, i) }
        }
        tela<RotaCompartilhar> { TelaCompartilhar(app, estado, voltar) }
        tela<RotaMontarComIA> { TelaMontarComIA(app, estado, voltar, perguntas) }
        tela<RotaPerguntas> { TelaPerguntas(estado, voltar) { nav.navigate(RotaRecomendacoes) } }
        tela<RotaRecomendacoes> {
            TelaRecomendacoes(estado, voltar) {
                app.loja.recado("Pronto. Veja em Regras quando quiser.")
                nav.popBackStack<RotaPerguntas>(inclusive = true)
            }
        }
        tela<RotaEditarRegras> { TelaEditarRegras(estado, voltar) { nav.navigate(RotaRegra(it)) } }
        tela<RotaRegra> { entrada -> TelaRegra(entrada.toRoute<RotaRegra>().i, estado, voltar) }
    }
}

private fun NavHostController.abrirAba(rota: Any) = navigate(rota) {
    popUpTo(RotaInicio)
    launchSingleTop = true
}

private inline fun <reified T : Any> NavGraphBuilder.tela(crossinline conteudo: @Composable (NavBackStackEntry) -> Unit) =
    composable<T> { entrada -> CompositionLocalProvider(LocalTela provides this) { conteudo(entrada) } }

/** Aviso rápido, embaixo do topo. */
@Composable
private fun Aviso(recado: Recado?, modifier: Modifier) {
    var ultimo by remember { mutableStateOf(recado) }
    if (recado != null) ultimo = recado
    AnimatedVisibility(
        recado != null, modifier.statusBarsPadding().padding(start = 12.dp, end = 12.dp, top = 74.dp),
        enter = fadeIn(curva()) + slideInVertically(curva()), exit = fadeOut(tween(150)),
    ) {
        Text(
            ultimo?.texto.orEmpty(),
            Modifier.widthIn(max = 480.dp).clip(Canto.botao).background(cores.texto).padding(horizontal = 18.dp, vertical = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
            style = Letra.forte, color = cores.fundo,
        )
    }
}
