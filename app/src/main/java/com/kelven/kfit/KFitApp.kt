package com.kelven.kfit

import android.app.Application
import com.kelven.kfit.dados.Ajustes
import com.kelven.kfit.dados.ArmazemNoCelular
import com.kelven.kfit.dados.Banco
import com.kelven.kfit.dados.Loja
import com.kelven.kfit.dados.Trocas
import com.kelven.kfit.dominio.Busca
import com.kelven.kfit.dominio.Catalogo
import com.kelven.kfit.dominio.Plano
import com.kelven.kfit.plataforma.AlarmeDescanso
import com.kelven.kfit.plataforma.Midia
import com.kelven.kfit.plataforma.Notificacoes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Monta as peças do app, uma vez por processo. */
class KFitApp : Application() {
    private fun asset(nome: String) = assets.open(nome).bufferedReader().use { it.readText() }

    private val modelo: Plano by lazy { Plano.ler(asset("plano.json")) }

    /** Estes dois demoram um pouco na primeira vez: chamar fora da thread principal. */
    val catalogo: Catalogo by lazy { Catalogo.ler(asset("exercicios.json")) }
    val busca: Busca by lazy { Busca.ler(asset("banco.json"), catalogo.nomesDasFotos) }

    val midia: Midia by lazy { Midia(this) }
    val loja: Loja by lazy {
        val pacote = packageManager.getPackageInfo(packageName, 0)
        Loja(
            modelo, ArmazemNoCelular(Banco.abrir(this), Ajustes(this)), AlarmeDescanso(this), CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
            instalacaoNova = pacote.firstInstallTime == pacote.lastUpdateTime,
        )
    }
    val trocas: Trocas by lazy { Trocas(this, loja, midia, modelo) { catalogo } }

    override fun onCreate() {
        super.onCreate()
        Notificacoes.criarCanais(this)
    }
}
