package com.kelven.kfit.plataforma

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.kelven.kfit.MainActivity
import com.kelven.kfit.R

/** Uma notificação só: a contagem do descanso, que vira "Descanso acabou". Quem vibra é o alarme. */
object Notificacoes {
    private const val ID = 1
    private const val CONTAGEM = "descanso-contagem"
    private const val FIM = "descanso-fim"

    fun criarCanais(contexto: Context) {
        fun canal(id: String, importancia: Int, nome: String) =
            NotificationChannelCompat.Builder(id, importancia).setName(nome).setSound(null, null).setVibrationEnabled(false).setShowBadge(false).build()
        NotificationManagerCompat.from(contexto).createNotificationChannelsCompat(
            listOf(
                canal(CONTAGEM, NotificationManagerCompat.IMPORTANCE_LOW, "Contagem do descanso"),
                canal(FIM, NotificationManagerCompat.IMPORTANCE_HIGH, "Descanso acabou"),
            ),
        )
    }

    fun permitidas(contexto: Context): Boolean = NotificationManagerCompat.from(contexto).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    private fun base(contexto: Context, canal: String) = NotificationCompat.Builder(contexto, canal)
        .setSmallIcon(R.drawable.ic_notificacao)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setContentIntent(
            PendingIntent.getActivity(
                contexto, 0, Intent(contexto, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            ),
        )

    @SuppressLint("MissingPermission") // conferida em permitidas()
    private fun mostrar(contexto: Context, n: NotificationCompat.Builder) {
        if (permitidas(contexto)) NotificationManagerCompat.from(contexto).notify(ID, n.build())
    }

    fun contagem(contexto: Context, fim: Long) = mostrar(
        contexto,
        base(contexto, CONTAGEM).setContentTitle("Descanso").setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setWhen(fim).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true).setOngoing(true).setSilent(true),
    )

    fun acabou(contexto: Context) = mostrar(
        contexto,
        base(contexto, FIM).setContentTitle("Descanso acabou").setContentText("Bora pra próxima série.")
            .setCategory(NotificationCompat.CATEGORY_ALARM).setPriority(NotificationCompat.PRIORITY_HIGH).setAutoCancel(true).setTimeoutAfter(120_000),
    )

    fun limpar(contexto: Context) = NotificationManagerCompat.from(contexto).cancel(ID)
}
