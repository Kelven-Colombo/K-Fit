package com.kelven.kfit.plataforma

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

/** Pede a permissão de notificar, se faltar, e responde se pode. Negada duas vezes, o Android responde "não" sem perguntar. */
@Composable
fun rememberPedirNotificacao(aoResponder: (Boolean) -> Unit): () -> Unit {
    val contexto = LocalContext.current.applicationContext
    val responder by rememberUpdatedState(aoResponder)
    val pedido = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { responder(Notificacoes.permitidas(contexto)) }
    return remember(pedido) {
        {
            if (Notificacoes.permitidas(contexto) || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) responder(Notificacoes.permitidas(contexto))
            else pedido.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
