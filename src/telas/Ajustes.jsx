import { useRef, useState } from 'react';
import Chave from '../ui/Chave.jsx';
import Confirmar from '../ui/Confirmar.jsx';
import Tela from '../ui/Tela.jsx';
import { guardarOffline } from '../dados/imagens.js';
import { ler, recado, useEstado } from '../dados/loja.js';
import { configurar } from '../dados/preferencias.js';
import { restaurar } from '../dados/restaurar.js';
import { lerBackup, montarBackup } from '../dominio/backup.js';
import { todosIds } from '../dominio/busca.js';
import { pedirNotificacao, salvarArquivo } from '../plataforma/index.js';
import { lerTema, MODOS, mudarTema } from '../plataforma/tema.js';

const NOMES_TEMA = { escuro: 'Escuro', claro: 'Claro', sistema: 'Do sistema' };
const TEMPOS = [60, 75, 90, 105, 120];

export default function Ajustes() {
  const { config, sessoes } = useEstado();
  const arquivo = useRef();
  const [backup, setBackup] = useState(null);
  const [tema, setTema] = useState(lerTema);
  const [baixando, setBaixando] = useState(null);

  const baixarBackup = () => {
    // sv-SE escreve a data como 2026-12-31
    salvarArquivo(`k-fit-backup-${new Date().toLocaleDateString('sv-SE')}.json`, montarBackup(ler()));
    recado('Backup salvo nos downloads.');
  };
  const abrirBackup = async (e) => {
    const f = e.target.files[0];
    e.target.value = '';
    if (!f) return;
    try {
      setBackup(lerBackup(await f.text()));
    } catch (erro) {
      recado(erro.message);
    }
  };
  const importar = async () => {
    try {
      await restaurar(backup);
      recado('Backup importado.');
    } catch {
      recado('Não consegui importar. Seus dados continuam como estavam.');
    }
  };
  const mudarNotificacao = async (ligar) => {
    if (ligar) {
      const resposta = await pedirNotificacao();
      if (resposta === 'indisponivel') return recado('Este navegador não tem notificações.');
      if (resposta === 'negada') return recado('Permita as notificações do app nas configurações do Android.');
    }
    configurar({ notificar: ligar });
  };
  const baixarBanco = async () => {
    setBaixando(0);
    const falhas = await guardarOffline(todosIds, setBaixando);
    setBaixando(null);
    recado(falhas ? `${falhas} imagens não baixaram. Tente de novo com internet.` : 'Banco completo guardado no celular.');
  };
  return (
    <Tela titulo="Ajustes" abas>
      <section className="grupo">
        <h2>Aparência</h2>
        <div className="opcoes">
          {MODOS.map((m) => <button key={m} aria-pressed={tema === m} onClick={() => { mudarTema(m); setTema(m); }}>{NOMES_TEMA[m]}</button>)}
        </div>
      </section>
      <section className="grupo">
        <h2>Descanso</h2>
        <div className="opcoes">
          {TEMPOS.map((t) => <button key={t} aria-pressed={config.descanso === t} onClick={() => configurar({ descanso: t })}>{t} s</button>)}
        </div>
        <Chave titulo="Avisar fora do app" texto="Notificação quando o descanso acaba e você está em outro app" ligada={config.notificar} aoMudar={mudarNotificacao} />
      </section>
      <section className="grupo">
        <h2>Treino</h2>
        <Chave titulo="Primeira semana" texto="2 séries por exercício. Vale a partir do próximo treino que você começar." ligada={config.primeiraSemana} aoMudar={(v) => configurar({ primeiraSemana: v })} />
      </section>
      <section className="grupo">
        <h2>Backup</h2>
        <p>Tudo fica só neste celular. Exporte de vez em quando: se você limpar os dados do navegador, o histórico some.</p>
        <button className="botao" onClick={baixarBackup}>Exportar backup</button>
        <button className="botao fraco" onClick={() => arquivo.current.click()}>Importar backup</button>
        <input ref={arquivo} type="file" accept=".json,application/json" hidden onChange={abrirBackup} />
      </section>
      <section className="grupo">
        <h2>Animações sem internet</h2>
        <p>As do seu plano já ficam guardadas. Para a busca “Não é esse” também funcionar sem internet, baixe o banco completo (cerca de 23 MB).</p>
        <button className="botao fraco" disabled={baixando != null} onClick={baixarBanco}>{baixando == null ? 'Baixar banco completo' : `Baixando ${Math.round(baixando * 100)}%`}</button>
      </section>
      <p className="linha-info">K-Fit {__VERSAO__}. Fotos: Free Exercise DB, domínio público.</p>
      {backup && (
        <Confirmar perigo titulo="Substituir seus dados?" texto={`O backup tem ${backup.sessoes.length} treinos e vai substituir os ${sessoes.length} que estão neste celular.`}
          sim="Substituir" aoSim={importar} aoFechar={() => setBackup(null)} />
      )}
    </Tela>
  );
}
