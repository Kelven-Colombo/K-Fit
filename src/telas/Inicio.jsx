import { useState } from 'react';
import Anilha from '../ui/Anilha.jsx';
import CartaoExercicio from '../ui/CartaoExercicio.jsx';
import Chave from '../ui/Chave.jsx';
import Tela from '../ui/Tela.jsx';
import { useEstado } from '../dados/loja.js';
import { configurar } from '../dados/preferencias.js';
import { comecar } from '../dados/sessao.js';
import { dataLonga } from '../dominio/formato.js';
import { exerciciosDe, outrosTreinos, proximoTreino, treinoPorId } from '../dominio/plano.js';
import { progresso } from '../dominio/progressao.js';
import { ir } from '../ui/rota.js';

const SEMANA = 7 * 864e5;

export default function Inicio() {
  const { sessoes, ativa, variantes, config } = useEstado();
  const [escolhido, setEscolhido] = useState(null);
  const daVez = proximoTreino(sessoes);
  const treino = treinoPorId(ativa?.treino ?? escolhido) ?? daVez;
  const exercicios = exerciciosDe(treino, variantes);
  const { feito, total } = progresso(ativa ?? { primeiraSemana: config.primeiraSemana, entradas: {} }, exercicios);
  const ultima = sessoes.at(-1);
  const semanaAcabou = config.primeiraSemana && Date.now() - config.primeiraSemanaDesde > SEMANA;

  const abrir = () => {
    if (!ativa) comecar(treino.id);
    ir('/treino');
  };
  return (
    <Tela cor={treino.id} marca abas rodape={<button className="botao grande" onClick={abrir}>{ativa ? 'Continuar treino' : 'Começar treino'}</button>}>
      <section className="capa">
        <div>
          <p>{ativa ? 'Em andamento' : treino.id === daVez.id ? 'Hoje é dia de' : 'Você escolheu'}</p>
          <h1 aria-label={treino.nome}>Treino</h1>
          <p>{exercicios.length} exercícios<br />{ativa ? `${feito} de ${total} séries` : `${total} séries`}</p>
        </div>
        <Anilha key={treino.id} letra={treino.id} parte={ativa ? feito / total : 0} girar />
      </section>

      <p className="linha-info">{ultima ? `Último: ${treinoPorId(ultima.treino)?.nome ?? ultima.treino}, ${dataLonga(ultima.fim)}` : 'Seu primeiro treino. Bora começar leve.'}</p>

      {!ativa && (
        <>
          <div className="trocas">
            {treino.id !== daVez.id
              ? <button className="botao fraco" onClick={() => setEscolhido(null)}>Voltar para o {daVez.nome}</button>
              : outrosTreinos(treino.id).map((t) => <button key={t.id} className="botao fraco" onClick={() => setEscolhido(t.id)}>Fazer o {t.nome} hoje</button>)}
          </div>
          <Chave titulo="Primeira semana" texto={semanaAcabou ? 'Já passou uma semana. Pode desligar e fazer as séries completas.' : '2 séries por exercício, para o corpo acostumar'}
            ligada={config.primeiraSemana} aoMudar={(v) => configurar({ primeiraSemana: v })} />
        </>
      )}

      <h2 className="secao">Exercícios</h2>
      <div className="lista">
        {exercicios.map((ex, i) => (
          <CartaoExercicio key={ex.slotId} ex={ex} i={i} treinoId={treino.id} primeiraSemana={ativa ? ativa.primeiraSemana : config.primeiraSemana} entrada={ativa?.entradas[ex.id]} />
        ))}
      </div>
    </Tela>
  );
}
