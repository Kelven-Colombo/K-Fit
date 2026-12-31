package com.kelven.kfit.dados

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kelven.kfit.dominio.Config
import kotlinx.coroutines.flow.first

enum class Tema(val nome: String) { ESCURO("Escuro"), CLARO("Claro"), SISTEMA("Do sistema") }

private val Context.ajustes by preferencesDataStore("ajustes")

/** Ajustes no DataStore. O tema fica fora do backup, como na versão web. */
class Ajustes(private val contexto: Context) {
    private val descanso = intPreferencesKey("descanso")
    private val primeiraSemana = booleanPreferencesKey("primeiraSemana")
    private val primeiraSemanaDesde = longPreferencesKey("primeiraSemanaDesde")
    private val notificar = booleanPreferencesKey("notificar")
    private val tema = stringPreferencesKey("tema")

    suspend fun ler(): Pair<Config, Tema> {
        val p = contexto.ajustes.data.first()
        val padrao = Config()
        val config = Config(
            descanso = p[descanso] ?: padrao.descanso,
            primeiraSemana = p[primeiraSemana] ?: padrao.primeiraSemana,
            primeiraSemanaDesde = p[primeiraSemanaDesde],
            notificar = p[notificar] ?: padrao.notificar,
        )
        return config to (Tema.entries.find { it.name == p[tema] } ?: Tema.ESCURO)
    }

    suspend fun gravar(c: Config) {
        contexto.ajustes.edit { p ->
            p[descanso] = c.descanso
            p[primeiraSemana] = c.primeiraSemana
            c.primeiraSemanaDesde?.let { p[primeiraSemanaDesde] = it } ?: p.remove(primeiraSemanaDesde)
            p[notificar] = c.notificar
        }
    }

    suspend fun gravar(t: Tema) {
        contexto.ajustes.edit { it[tema] = t.name }
    }
}
