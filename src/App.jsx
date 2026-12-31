import { useDescanso, useTelaLigada } from './ui/useDescanso.js';
import Inicio from './telas/Inicio.jsx';
import Treino from './telas/Treino.jsx';
import Exercicio from './telas/Exercicio.jsx';
import Buscar from './telas/Buscar.jsx';
import Fim from './telas/Fim.jsx';
import Historico, { HistoricoExercicio, Sessao } from './telas/Historico.jsx';
import Regras from './telas/Regras.jsx';
import Ajustes from './telas/Ajustes.jsx';
import { fecharRecado, useEstado } from './dados/loja.js';
import { treinoPorId } from './dominio/plano.js';
import { useRota } from './ui/rota.js';

// Rotas: /, /treino, /ex/:treino/:n[/buscar], /fim/:id, /historico[/:ex | /sessao/:id], /regras, /ajustes
function escolherTela(rota, estado) {
  const [tela, a, b, c] = rota.split('/').slice(1);
  const slot = tela === 'ex' && treinoPorId(a)?.exercicios[Number(b)];
  if (slot && c === 'buscar') return <Buscar key={rota} treino={treinoPorId(a)} i={Number(b)} />;
  if (slot) return <Exercicio key={rota} treino={treinoPorId(a)} i={Number(b)} />;
  if (tela === 'treino' && estado.ativa) return <Treino />;
  if (tela === 'fim') return <Fim id={a} />;
  if (tela === 'historico' && a === 'sessao') return <Sessao id={b} />;
  if (tela === 'historico' && a) return <HistoricoExercicio key={a} id={a} />;
  if (tela === 'historico') return <Historico />;
  if (tela === 'regras') return <Regras />;
  if (tela === 'ajustes') return <Ajustes />;
  return <Inicio />;
}

export default function App() {
  const estado = useEstado();
  const rota = useRota();
  useDescanso(estado.descanso, estado.config.notificar);
  useTelaLigada(!!estado.ativa);
  const { recado } = estado;

  if (estado.erro) return <main className="tela"><p className="vazio">{estado.erro}</p></main>;
  if (!estado.pronto) return null;
  return (
    <>
      {escolherTela(rota, estado)}
      <div className="recado-area" role="status">
        {recado && (
          <div className="recado" key={recado.id}>
            <span>{recado.texto}</span>
            {recado.acao && <button onClick={() => { fecharRecado(); recado.acao.fazer(); }}>{recado.acao.rotulo}</button>}
            {recado.acao && <button className="quieto" onClick={fecharRecado}>Depois</button>}
          </div>
        )}
      </div>
    </>
  );
}
