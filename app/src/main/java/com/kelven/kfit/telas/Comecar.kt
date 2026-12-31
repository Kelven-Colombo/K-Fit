package com.kelven.kfit.telas

import androidx.compose.runtime.Composable
import com.kelven.kfit.LocalLoja
import com.kelven.kfit.plataforma.rememberPedirNotificacao

/** Começa o treino e, se a notificação do descanso está ligada, pede a permissão que faltar. Negou, desliga. */
@Composable
fun rememberComecar(): (String) -> Unit {
    val loja = LocalLoja.current
    val pedir = rememberPedirNotificacao { pode -> if (!pode) loja.mudarNotificar(false) }
    return { treino ->
        loja.comecar(treino)
        if (loja.estado.value.config.notificar) pedir()
    }
}
