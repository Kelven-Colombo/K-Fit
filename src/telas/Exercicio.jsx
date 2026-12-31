import { useEffect, useRef, useState } from 'react';
import Animacao, { BotaoVideo } from '../ui/Animacao.jsx';
import Icone from '../ui/Icone.jsx';
import Passo from '../ui/Passo.jsx';
import Tela from '../ui/Tela.jsx';
import { recado, useEstado } from '../dados/loja.js';
import { animacaoDe, escolherAnimacao, escolherVariante } from '../dados/preferencias.js';
import { comecar, editarSerie, entradaDe, marcarSerie, subirCarga } from '../dados/sessao.js';
import { num, textoFaixa, textoSeries } from '../dominio/formato.js';
import { exerciciosDe, resolver } from '../dominio/plano.js';
import { bateuMaximo, maiorCarga, ultimaEntrada } from '../dominio/progressao.js';
import { ir, voltar } from '../ui/rota.js';

export default function Exercicio({ treino, i }) {
  const { ativa, animacoes, variantes, sessoes } = useEstado();
  const slot = treino.exercicios[i];
  const ex = resolver(slot, variantes);
  const { banco, confirmado } = animacaoDe(ex, animacoes);
  const treinando = ativa?.treino === treino.id;
  const entrada = entradaDe(ex);
  const pendente = entrada.series.findIndex((s) => !s.feita);
  const [escolhida, setEscolhida] = useState(null);
  const sel = escolhida ?? pendente;
  const serie = entrada.series[sel];
  const ultima = ultimaEntrada(sessoes, ex.id);
  const subir = bateuMaximo(ultima);
  const nova = subir && maiorCarga(ultima) != null ? maiorCarga(ultima) + ex.passo : null;
  const jaSubiu = nova != null && entrada.series.some((s) => s.carga >= nova);
  const n = treino.exercicios.length;

  // Depois de marcar, traz a próxima série para a tela.
  const aberta = useRef();
  const primeira = useRef(true);
  useEffect(() => {
    if (primeira.current) primeira.current = false;
    else aberta.current?.scrollIntoView({ block: 'nearest', behavior: 'smooth' });
  }, [sel]);

  const valor = (s) => (ex.tempo ? `${num(s.carga)} s` : `${s.carga == null ? 'sem carga' : num(s.carga) + ' kg'} × ${s.reps}`);
  const mover = (d) => ir(`/ex/${treino.id}/${i + d}`, { trocando: true, dir: d > 0 ? 'frente' : 'volta' });
  const marcar = () => {
    if (serie.carga == null) recado('Série salva sem carga. Toque nela para anotar o peso.');
    marcarSerie(ex, sel, true);
    setEscolhida(null);
  };

  // Próximo exercício que ainda tem série por fazer.
  const lista = exerciciosDe(treino, variantes);
  const falta = (e) => !ativa?.entradas[e.id]?.series.every((s) => s.feita);
  let proximo = lista.findIndex((e, k) => k > i && falta(e));
  if (proximo < 0) proximo = lista.findIndex((e, k) => k < i && falta(e));

  let rodape;
  if (!treinando) {
    rodape = ativa ? null : <button className="botao grande" onClick={() => comecar(treino.id)}>Começar {treino.nome}</button>;
  } else if (serie?.feita) {
    rodape = (
      <>
        <button className="botao grande fraco" onClick={() => { marcarSerie(ex, sel, false); setEscolhida(null); }}>Desmarcar</button>
        <button className="botao grande" onClick={() => setEscolhida(null)}>Pronto</button>
      </>
    );
  } else if (serie) {
    rodape = <button className="botao grande" onClick={marcar}><Icone nome="certo" t={28} /><span>Marcar série {sel + 1}<small>{valor(serie)}</small></span></button>;
  } else if (proximo >= 0) {
    rodape = <button className="botao grande" onClick={() => ir(`/ex/${treino.id}/${proximo}`, { trocando: true })}>Próximo: {lista[proximo].nome}</button>;
  } else {
    rodape = <button className="botao grande" onClick={() => voltar('/treino')}>Voltar e concluir treino</button>;
  }

  return (
    <Tela cor={treino.id} pai={treinando ? '/treino' : '/'} titulo={`${i + 1} de ${n}`} rodape={rodape}
      direita={
        <>
          <button className="redondo" aria-label="Exercício anterior" disabled={i === 0} onClick={() => mover(-1)}><Icone nome="voltar" t={20} /></button>
          <button className="redondo" aria-label="Próximo exercício" disabled={i === n - 1} onClick={() => mover(1)}><Icone nome="seguir" t={20} /></button>
        </>
      }>
      {slot.alternativas && (
        <div className="opcoes" role="group" aria-label="Escolha o aparelho">
          {[slot, ...slot.alternativas].map((o) => (
            <button key={o.id} aria-pressed={ex.id === o.id} onClick={() => { setEscolhida(null); escolherVariante(slot.id, o.id); }}>{o.nome}</button>
          ))}
        </div>
      )}

      {banco ? (
        <div className="foto foto-grande" key={ex.id}>
          <Animacao banco={banco} nome={ex.nome} />
          {!confirmado && <span className="selo conferir">conferir</span>}
        </div>
      ) : (
        <div className="sem-anim"><BotaoVideo nome={ex.nome} className="botao" /></div>
      )}
      {!confirmado && (
        <div className="validar">
          <button className="botao sim" onClick={() => escolherAnimacao(ex.id, 'confirmado', banco)}><Icone nome="certo" />É esse</button>
          <button className="botao nao" onClick={() => ir(`/ex/${treino.id}/${i}/buscar`)}><Icone nome="fechar" />Não é esse</button>
        </div>
      )}
      {!confirmado && ex.avisoAnimacao && <p className="linha-info">{ex.avisoAnimacao}</p>}

      <div className="ex-cabeca">
        <h2>{ex.nome}</h2>
        {ex.tambem && <p className="tambem">também chamado de {ex.tambem}</p>}
        <p className="faixa">{entrada.series.length} × {textoFaixa(ex)}</p>
        <p className="dica">{ex.dica}</p>
      </div>

      {subir && (
        <div className="aviso-subir">
          <Icone nome="subir" t={28} />
          <div>
            <b>{ex.tempo ? 'Aumenta o tempo' : 'Sobe o peso'}</b>
            <p>Você fechou tudo no máximo da faixa na última vez.</p>
          </div>
          {treinando && nova != null && pendente >= 0 && !jaSubiu && <button onClick={() => subirCarga(ex, nova)}>Usar {num(nova)} {ex.tempo ? 's' : 'kg'}</button>}
        </div>
      )}
      <p className="ultima-grande">{ultima ? <>Última vez: <b>{textoSeries(ultima)}</b></> : `Primeira vez neste exercício. ${ex.tempo ? 'Pare quando perder a postura.' : 'Escolha uma carga leve para testar.'}`}</p>

      {treinando && (
        <section className="series">
          {entrada.series.map((s, k) => (
            <div key={k} ref={k === sel ? aberta : undefined} className="serie" data-aberta={k === sel || undefined} data-feita={s.feita || undefined}>
              <button className="serie-linha" aria-expanded={k === sel} onClick={() => setEscolhida(k === sel && s.feita ? null : k)}>
                <span className="serie-n">{s.feita ? <Icone nome="certo" t={22} /> : k + 1}</span>
                <span>Série {k + 1}</span>
                <b>{valor(s)}</b>
              </button>
              {k === sel && (
                <div className="serie-campos">
                  <Passo rotulo={ex.tempo ? 'segundos' : 'kg'} valor={s.carga} passo={ex.passo} decimal={!ex.tempo} min={ex.tempo ? 1 : 0} aoMudar={(carga) => editarSerie(ex, k, { carga })} />
                  {!ex.tempo && <Passo rotulo="reps" valor={s.reps} max={100} aoMudar={(reps) => editarSerie(ex, k, { reps })} />}
                </div>
              )}
            </div>
          ))}
        </section>
      )}
      {!treinando && ativa && <p className="linha-info">Você está com outro treino em andamento, então aqui dá só para consultar.</p>}

      <div className="rodape-ex">
        {banco && <BotaoVideo nome={ex.nome} className="botao texto" />}
        {confirmado && <button className="botao texto" onClick={() => ir(`/ex/${treino.id}/${i}/buscar`)}><Icone nome="trocar" />Trocar animação</button>}
      </div>
    </Tela>
  );
}
