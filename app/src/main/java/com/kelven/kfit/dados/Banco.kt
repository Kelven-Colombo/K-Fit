package com.kelven.kfit.dados

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// Room. Mudou uma tabela: subir a versão e escrever a migração. Nunca apagar o banco para "resolver".

@Entity(tableName = "sessoes")
data class LinhaSessao(
    @PrimaryKey val id: String,
    val treino: String,
    val inicio: Long,
    val fim: Long,
    val primeiraSemana: Boolean,
    val cardio: Boolean,
    val obs: String,
    /** Exercícios e séries em JSON, no formato do backup. */
    val entradas: String,
    val nomeTreino: String? = null,
)

/** O que não é histórico, um valor em JSON por chave: plano, perfil, treino em andamento, descanso, animações e alternativas. */
@Entity(tableName = "dados")
data class LinhaDado(@PrimaryKey val chave: String, val valor: String)

@Dao
abstract class Tabelas {
    @Query("SELECT * FROM sessoes ORDER BY fim") abstract suspend fun sessoes(): List<LinhaSessao>
    @Query("SELECT * FROM dados") abstract suspend fun dados(): List<LinhaDado>
    @Upsert abstract suspend fun gravar(linha: LinhaDado)
    @Upsert abstract suspend fun gravar(linha: LinhaSessao)
    @Upsert abstract suspend fun gravarSessoes(linhas: List<LinhaSessao>)
    @Upsert abstract suspend fun gravarDados(linhas: List<LinhaDado>)
    @Query("DELETE FROM dados WHERE chave IN (:chaves)") abstract suspend fun apagarDados(chaves: List<String>)
    @Query("DELETE FROM sessoes WHERE id = :id") abstract suspend fun apagarSessao(id: String)
    @Query("DELETE FROM sessoes") abstract suspend fun limparSessoes()
    @Query("DELETE FROM dados") abstract suspend fun limparDados()

    /** O treino entra no histórico e deixa de estar em andamento juntos, ou nada muda. */
    @Transaction
    open suspend fun concluir(sessao: LinhaSessao, chaves: List<String>) {
        gravar(sessao)
        apagarDados(chaves)
    }

    @Transaction
    open suspend fun substituir(sessoes: List<LinhaSessao>, dados: List<LinhaDado>) {
        limparSessoes()
        limparDados()
        gravarSessoes(sessoes)
        gravarDados(dados)
    }
}

@Database(entities = [LinhaSessao::class, LinhaDado::class], version = 2)
abstract class Banco : RoomDatabase() {
    abstract fun tabelas(): Tabelas

    companion object {
        private val DE_1_PARA_2 = object : Migration(1, 2) {
            override fun migrate(connection: SupportSQLiteDatabase) = connection.execSQL("ALTER TABLE sessoes ADD COLUMN nomeTreino TEXT")
        }

        fun abrir(contexto: Context): Banco = Room.databaseBuilder(contexto, Banco::class.java, "kfit.db").addMigrations(DE_1_PARA_2).build()
    }
}
