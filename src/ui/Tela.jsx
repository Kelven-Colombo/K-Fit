import BarraDescanso from './BarraDescanso.jsx';
import Icone from './Icone.jsx';
import { useEstado } from '../dados/loja.js';
import { ir, useRota, voltar } from './rota.js';

const ABAS = [['/', 'treino', 'Treino'], ['/historico', 'historico', 'Histórico'], ['/regras', 'regras', 'Regras'], ['/ajustes', 'ajustes', 'Ajustes']];

function Abas() {
  const rota = useRota();
  const abrir = (para) => {
    if (para === rota) return;
    if (para === '/') voltar('/');
    else ir(para, { trocando: rota !== '/', dir: 'aba' });
  };
  return (
    <nav className="abas">
      {ABAS.map(([para, icone, nome]) => (
        <button key={para} aria-current={rota === para ? 'page' : undefined} onClick={() => abrir(para)}>
          <span><Icone nome={icone} /></span>{nome}
        </button>
      ))}
    </nav>
  );
}

export default function Tela({ cor, titulo, pai, direita, rodape, abas, marca, children }) {
  const { descanso } = useEstado();
  return (
    <div className="casca" data-cor={cor}>
      {(titulo || pai) && (
        <header className="topo">
          {pai && <button className="redondo" aria-label="Voltar" onClick={() => voltar(pai)}><Icone nome="voltar" /></button>}
          <h1>{titulo}</h1>
          {direita}
        </header>
      )}
      {marca && (
        <header className="topo marca">
          <img src="./icone.svg" alt="" width="34" height="34" />
          <b>K-Fit</b>
        </header>
      )}
      <main className="tela">{children}</main>
      {(rodape || abas || descanso) && (
        <footer className="rodape">
          {descanso && <BarraDescanso descanso={descanso} />}
          {rodape && <div className="acoes">{rodape}</div>}
          {abas && <Abas />}
        </footer>
      )}
    </div>
  );
}
