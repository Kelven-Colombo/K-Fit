package com.kelven.kfit.plataforma

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.kelven.kfit.dados.Alarme
import com.kelven.kfit.dominio.Descanso
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val NOTIFICAR = "notificar"

/** Alarme exato do Android: toca com a tela apagada e com o app fechado. */
class AlarmeDescanso(private val contexto: Context) : Alarme {
    private val alarmes = contexto.getSystemService(AlarmManager::class.java)

    private fun aviso(notificar: Boolean) = PendingIntent.getBroadcast(
        contexto, 0, Intent(contexto, FimDoDescanso::class.java).putExtra(NOTIFICAR, notificar),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    override fun marcar(descanso: Descanso, notificar: Boolean) {
        val exato = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmes.canScheduleExactAlarms()
        if (exato) alarmes.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, descanso.fim, aviso(notificar))
        else alarmes.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, descanso.fim, aviso(notificar))
        if (notificar) Notificacoes.contagem(contexto, descanso.fim) else Notificacoes.limpar(contexto)
    }

    override fun cancelar() {
        alarmes.cancel(aviso(false))
        Notificacoes.limpar(contexto)
    }
}

class FimDoDescanso : BroadcastReceiver() {
    override fun onReceive(contexto: Context, intent: Intent) {
        vibrar(contexto, FIM_DO_DESCANSO)
        if (intent.getBooleanExtra(NOTIFICAR, false) && !AppNaTela.visivel) Notificacoes.acabou(contexto) else Notificacoes.limpar(contexto)
        // Segura o celular acordado até a vibração terminar.
        val pendente = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            delay(FIM_DO_DESCANSO.sum())
            pendente.finish()
        }
    }
}

/** Com o app na tela, a barra de descanso já avisa. */
object AppNaTela {
    @Volatile var visivel = false
}
