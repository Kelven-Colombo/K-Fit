import { useState } from 'react';
import CartaoExercicio from '../ui/CartaoExercicio.jsx';
import Confirmar from '../ui/Confirmar.jsx';
import Icone from '../ui/Icone.jsx';
import Tela from '../ui/Tela.jsx';
import { recado, useEstado } from '../dados/loja.js';
import { concluir, descartar, editarAtiva } from '../dados/sessao.js';
import { exerciciosDe, treinoPorId } from '../dominio/plano.js';
import { progresso } from '../dominio/progressao.js';
import { ir, voltar } from '../ui/rota.js';

export default function Treino() {
  const { ativa, variantes } = useEstado();
  const [pergunta, setPergunta] = useState(null);
  const treino = treinoPorId(ativa.treino);
  const exercicios = exerciciosDe(treino, variantes);
  const { feito, total } = progresso(ativa, exercicios);

  const terminar = async () => {
    const id = await concluir();
    if (id) ir(`/fim/${id}`, { trocando: true });
  };
  const pedirFim = () => {
    if (feito === 0) recado('Marque pelo menos uma série antes de concluir.');
    else if (feito < total) setPergunta('fim');
    else terminar();
  };
  return (
    <Tela cor={treino.id} pai="/" titulo={treino.nome} direita={<span className="contagem">{feito}/{total}</span>}
      rodape={<button className={`botao grande ${feito < total ? 'fraco' : ''}`} onClick={pedirFim}>Concluir treino</button>}>
      <div className="barra" role="progressbar" aria-valuenow={feito} aria-valuemax={total} aria-label="Séries feitas"><i style={{ transform: `scaleX(${feito / total})` }} /></div>
      {ativa.primeiraSemana && <p className="linha-info">Primeira semana: 2 séries por exercício.</p>}
      <div className="lista">
        {exercicios.map((ex, i) => (
          <CartaoExercicio key={ex.slotId} ex={ex} i={i} treinoId={treino.id} primeiraSemana={ativa.primeiraSemana} entrada={ativa.entradas[ex.id]} />
        ))}
      </div>
      <label className="cardio">
        <input type="checkbox" checked={ativa.cardio} onChange={(e) => editarAtiva({ cardio: e.target.checked })} />
        <i aria-hidden="true"><Icone nome="certo" t={26} /></i>
        <span><b>{treino.cardio}</b><small>Cardio</small></span>
      </label>
      <label className="campo">
        <span>Observação do treino</span>
        <textarea rows={3} value={ativa.obs} placeholder="Ex.: senti enjoo, lombar incomodou" onChange={(e) => editarAtiva({ obs: e.target.value })} />
      </label>
      <button className="botao texto" onClick={() => setPergunta('descartar')}>Descartar este treino</button>

      {pergunta === 'fim' && (
        <Confirmar titulo="Concluir assim mesmo?" texto={`Você fez ${feito} de ${total} séries. O que foi marcado fica salvo, e o próximo treino passa a ser o seguinte da sequência.`}
          sim="Concluir treino" aoSim={terminar} aoFechar={() => setPergunta(null)} />
      )}
      {pergunta === 'descartar' && (
        <Confirmar perigo titulo="Descartar treino?" texto="As séries marcadas hoje serão apagadas e a sequência não muda." sim="Descartar"
          aoSim={() => { descartar(); voltar('/'); }} aoFechar={() => setPergunta(null)} />
      )}
    </Tela>
  );
}
