package com.kelven.kfit.plataforma

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator

/** Espera, vibra, espera, vibra... em milissegundos. */
val FIM_DO_DESCANSO = longArrayOf(0, 400, 150, 400, 150, 700)

/** Uso de alarme: o Android só deixa vibrar em segundo plano assim, e também vibra no modo silencioso. */
fun vibrar(contexto: Context, padrao: LongArray) {
    val vibrador = contexto.getSystemService(Vibrator::class.java) ?: return
    val efeito = VibrationEffect.createWaveform(padrao, -1)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        vibrador.vibrate(efeito, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
    } else {
        @Suppress("DEPRECATION")
        vibrador.vibrate(efeito, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
    }
}
