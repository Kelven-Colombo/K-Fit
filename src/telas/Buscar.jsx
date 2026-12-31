import { useDeferredValue, useMemo, useState } from 'react';
import Animacao from '../ui/Animacao.jsx';
import Icone from '../ui/Icone.jsx';
import Tela from '../ui/Tela.jsx';
import { recado, useEstado } from '../dados/loja.js';
import { animacaoDe, escolherAnimacao } from '../dados/preferencias.js';
import { buscar, EQUIPAMENTOS, MUSCULOS } from '../dominio/busca.js';
import { resolver } from '../dominio/plano.js';
import { voltar } from '../ui/rota.js';

export default function Buscar({ treino, i }) {
  const { variantes, animacoes } = useEstado();
  const ex = resolver(treino.exercicios[i], variantes);
  const atual = animacaoDe(ex, animacoes).banco;
  const [texto, setTexto] = useState('');
  const [limite, setLimite] = useState(20);
  const procurado = useDeferredValue(texto);
  const achados = useMemo(() => buscar(procurado, atual ?? ex.banco), [procurado, atual, ex.banco]);
  const pai = `/ex/${treino.id}/${i}`;

  const usar = (id) => {
    escolherAnimacao(ex.id, id ? 'confirmado' : 'sem', id);
    recado(id ? 'Animação trocada.' : 'Exercício ficou sem animação.');
    voltar(pai);
  };
  return (
    <Tela cor={treino.id} pai={pai} titulo="Qual é o certo?" rodape={<button className="botao fraco" onClick={() => usar(null)}>Não achei: usar sem animação</button>}>
      <p className="linha-info">Procurando a animação de <b>{ex.nome}</b>. O banco é em inglês, mas pode escrever em português.</p>
      <label className="busca">
        <Icone nome="buscar" />
        <input type="search" enterKeyHint="search" value={texto} placeholder="Ex.: supino, cadeira extensora, glúteo" aria-label="Buscar exercício"
          onChange={(e) => { setTexto(e.target.value); setLimite(20); }} onKeyDown={(e) => e.key === 'Enter' && e.target.blur()} />
      </label>
      <h2 className="secao">{procurado.trim() ? `${achados.length} resultado${achados.length === 1 ? '' : 's'}` : 'Sugestões do mesmo músculo'}</h2>
      {!achados.length && <p className="vazio">Nada com esse nome. Tente só o músculo (“ombro”) ou o aparelho (“polia”).</p>}
      <div className="resultados">
        {achados.slice(0, limite).map((e) => (
          <article key={e.id}>
            <Animacao banco={e.id} nome={e.nome} preguica />
            <div>
              <h3 lang="en">{e.nome}</h3>
              <p>{[MUSCULOS[e.musculo], EQUIPAMENTOS[e.equip]].filter(Boolean).join(', ')}</p>
              <button className="botao" onClick={() => usar(e.id)} aria-label={`Usar ${e.nome}`}>{e.id === atual ? 'É esse mesmo' : 'Usar este'}</button>
            </div>
          </article>
        ))}
      </div>
      {achados.length > limite && <button className="botao fraco" onClick={() => setLimite(limite + 20)}>Mostrar mais</button>}
    </Tela>
  );
}
