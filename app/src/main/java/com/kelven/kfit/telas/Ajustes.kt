package com.kelven.kfit.telas

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.kelven.kfit.BuildConfig
import com.kelven.kfit.KFitApp
import com.kelven.kfit.LocalLoja
import com.kelven.kfit.dados.Estado
import com.kelven.kfit.dados.Tema
import com.kelven.kfit.plataforma.rememberPedirNotificacao
import com.kelven.kfit.ui.Aba
import com.kelven.kfit.ui.Botao
import com.kelven.kfit.ui.Chave
import com.kelven.kfit.ui.Estilo
import com.kelven.kfit.ui.Grupo
import com.kelven.kfit.ui.Icone
import com.kelven.kfit.ui.Info
import com.kelven.kfit.ui.Letra
import com.kelven.kfit.ui.LinhaMenu
import com.kelven.kfit.ui.Opcoes
import com.kelven.kfit.ui.Tela
import com.kelven.kfit.ui.cores
import java.time.LocalDate
import kotlinx.coroutines.launch

private val TEMPOS = listOf(60, 75, 90, 105, 120)

@Composable
fun TelaAjustes(app: KFitApp, estado: Estado, aoTrocarAba: (Aba) -> Unit, aoTreinos: () -> Unit, aoPerguntas: () -> Unit) {
    val loja = LocalLoja.current
    val escopo = rememberCoroutineScope()

    val pedirNotificacao = rememberPedirNotificacao { pode ->
        if (pode) loja.mudarNotificar(true) else loja.recado("Permita as notificações do K-Fit nas configurações do Android.")
    }
    val exportar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        if (uri != null) escopo.launch {
            loja.recado(if (app.trocas.exportarBackup(uri)) "Backup salvo." else "Não consegui salvar o backup nesse lugar.")
        }
    }
    val importar = rememberImportar(app)

    Tela("Ajustes", aba = Aba.Ajustes, aoTrocarAba = aoTrocarAba) {
        LinhaMenu(Icone.Treino, "Meus treinos", "Criar, mudar, importar e compartilhar", aoTocar = aoTreinos)
        LinhaMenu(Icone.Perguntas, "Sobre você", "Respostas opcionais que viram recomendações", aoTocar = aoPerguntas)
        Grupo("Aparência") { Opcoes(Tema.entries, estado.tema, { it.nome }, aoEscolher = loja::mudarTema) }
        Grupo("Descanso") {
            Opcoes(TEMPOS, estado.config.descanso, { "$it s" }, aoEscolher = loja::mudarDescanso)
            Chave("Notificação do descanso", "Mostra a contagem fora do app e avisa quando acaba. A vibração funciona mesmo desligada.", estado.config.notificar) { ligar ->
                if (ligar) pedirNotificacao() else loja.mudarNotificar(false)
            }
        }
        Grupo("Treino") {
            Chave("Primeira semana", "Até 2 séries por exercício. Vale a partir do próximo treino que você começar.", estado.config.primeiraSemana, loja::mudarPrimeiraSemana)
        }
        Grupo("Backup") {
            Text("Histórico, treinos, fotos e vídeos ficam neste celular. Exporte de vez em quando e guarde o arquivo no Drive: desinstalar o app apaga tudo.", style = Letra.pequeno, color = cores.texto3)
            Botao("Exportar backup") { exportar.launch(app.trocas.nomeDoBackup("${LocalDate.now()}")) }
            Botao("Importar backup", estilo = Estilo.Fraco) { importar() }
        }
        Info("K-Fit ${BuildConfig.VERSION_NAME}. Fotos: Free Exercise DB, domínio público.")
    }
}
