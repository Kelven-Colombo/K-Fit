import { useState } from 'react';
import Confirmar from '../ui/Confirmar.jsx';
import Grafico from '../ui/Grafico.jsx';
import Icone from '../ui/Icone.jsx';
import Tela from '../ui/Tela.jsx';
import { useEstado } from '../dados/loja.js';
import { apagarSessao } from '../dados/sessao.js';
import { dataCurta, dataLonga, textoQtd, textoSeries } from '../dominio/formato.js';
import { treinoPorId } from '../dominio/plano.js';
import { historicoDe, seriesFeitas } from '../dominio/progressao.js';
import { ir, voltar } from '../ui/rota.js';

let abaAberta = 'exercicios';

export default function Historico() {
  const { sessoes } = useEstado();
  const [aba, setAba] = useState(abaAberta);
  const mudarAba = (a) => { abaAberta = a; setAba(a); };
  const recentes = [...sessoes].reverse();
  const exercicios = new Map();
  for (const s of recentes) for (const [id, e] of Object.entries(s.entradas)) if (!exercicios.has(id)) exercicios.set(id, { ...e, treino: s.treino, fim: s.fim });
  const nome = (s) => treinoPorId(s.treino)?.nome ?? `Treino ${s.treino}`;

  return (
    <Tela titulo="Histórico" abas>
      {!sessoes.length ? <p className="vazio">Nada por aqui ainda. Conclua um treino e ele aparece nesta tela, com o gráfico de cada exercício.</p> : (
        <>
          <div className="opcoes">
            <button aria-pressed={aba === 'exercicios'} onClick={() => mudarAba('exercicios')}>Exercícios</button>
            <button aria-pressed={aba === 'treinos'} onClick={() => mudarAba('treinos')}>Treinos</button>
          </div>
          <div className="linhas">
            {aba === 'exercicios'
              ? [...exercicios].map(([id, e]) => (
                <button key={id} data-cor={e.treino} onClick={() => ir(`/historico/${id}`)}>
                  <i className="letra">{e.treino}</i>
                  <span><b>{e.nome}</b><small>{dataCurta(e.fim)}: {textoSeries(e)}</small></span>
                  <Icone nome="seguir" t={20} />
                </button>
              ))
              : recentes.map((s) => (
                <button key={s.id} data-cor={s.treino} onClick={() => ir(`/historico/sessao/${s.id}`)}>
                  <i className="letra">{s.treino}</i>
                  <span><b>{nome(s)}, {dataCurta(s.fim)}</b><small>{textoQtd(seriesFeitas(s))}{s.cardio ? ', cardio' : ''}{s.obs ? `. ${s.obs}` : ''}</small></span>
                  <Icone nome="seguir" t={20} />
                </button>
              ))}
          </div>
        </>
      )}
    </Tela>
  );
}

export function HistoricoExercicio({ id }) {
  const { sessoes } = useEstado();
  const h = historicoDe(sessoes, id);
  const ultimo = h.at(-1);
  if (!ultimo) return <Tela pai="/historico" titulo="Histórico"><p className="vazio">Sem registros deste exercício.</p></Tela>;
  const unidade = ultimo.entrada.tempo ? 's' : 'kg';
  const pontos = h.filter((x) => x.carga != null).map((x) => ({ x: x.sessao.fim, y: x.carga }));
  return (
    <Tela pai="/historico" titulo={ultimo.entrada.nome} cor={ultimo.sessao.treino}>
      {pontos.length > 0 ? (
        <section className="quadro">
          <h2>{ultimo.entrada.tempo ? 'Maior tempo por treino (s)' : 'Maior carga por treino (kg)'}</h2>
          <Grafico pontos={pontos} unidade={unidade} />
          {pontos.length === 1 && <p className="linha-info">A linha aparece a partir do segundo registro.</p>}
        </section>
      ) : <p className="linha-info">Nenhuma carga anotada até agora.</p>}
      <h2 className="secao">Registros</h2>
      <ul className="registros">
        {[...h].reverse().map((x) => <li key={x.sessao.id}><span>{dataCurta(x.sessao.fim)}</span><b>{textoSeries(x.entrada)}</b></li>)}
      </ul>
    </Tela>
  );
}

export function Sessao({ id }) {
  const { sessoes } = useEstado();
  const [apagando, setApagando] = useState(false);
  const s = sessoes.find((x) => x.id === id);
  if (!s) return <Tela pai="/historico" titulo="Treino"><p className="vazio">Esse treino foi apagado.</p></Tela>;
  return (
    <Tela pai="/historico" titulo={treinoPorId(s.treino)?.nome ?? `Treino ${s.treino}`} cor={s.treino}>
      <p className="linha-info">{dataLonga(s.fim)}, {Math.max(1, Math.round((s.fim - s.inicio) / 60000))} min{s.primeiraSemana ? ', primeira semana' : ''}</p>
      <ul className="registros">
        {Object.entries(s.entradas).map(([exId, e]) => <li key={exId}><span>{e.nome}</span><b>{textoSeries(e)}</b></li>)}
        <li><span>Cardio</span><b>{s.cardio ? 'feito' : 'não feito'}</b></li>
      </ul>
      {s.obs && <section className="quadro"><h2>Observação</h2><p className="obs">{s.obs}</p></section>}
      <button className="botao texto" onClick={() => setApagando(true)}>Apagar este treino</button>
      {apagando && <Confirmar perigo titulo="Apagar treino?" texto="Ele sai do histórico e dos gráficos. A sequência A/B é recalculada pelo treino anterior." sim="Apagar"
        aoSim={async () => { await apagarSessao(s.id); voltar('/historico'); }} aoFechar={() => setApagando(false)} />}
    </Tela>
  );
}
