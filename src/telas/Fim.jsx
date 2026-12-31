import Anilha from '../ui/Anilha.jsx';
import Icone from '../ui/Icone.jsx';
import Tela from '../ui/Tela.jsx';
import { useEstado } from '../dados/loja.js';
import { textoQtd } from '../dominio/formato.js';
import { proximoTreino } from '../dominio/plano.js';
import { bateuMaximo, seriesFeitas } from '../dominio/progressao.js';
import { voltar } from '../ui/rota.js';

export default function Fim({ id }) {
  const { sessoes } = useEstado();
  const s = sessoes.find((x) => x.id === id);
  if (!s) return <Tela pai="/" titulo="Treino"><p className="vazio">Esse treino não existe mais.</p></Tela>;
  const subir = Object.values(s.entradas).filter(bateuMaximo);
  return (
    <Tela cor={s.treino} rodape={<button className="botao grande" onClick={() => voltar('/')}>Fechar</button>}>
      <section className="fim">
        <Anilha letra={s.treino} parte={1} girar />
        <h1>Treino feito</h1>
        <p>{textoQtd(seriesFeitas(s))} em {Math.max(1, Math.round((s.fim - s.inicio) / 60000))} min{s.cardio ? ', com cardio' : ''}</p>
        <p>Da próxima vez: <b>{proximoTreino(sessoes).nome}</b></p>
        <p>Beba água e levante devagar.</p>
      </section>
      {subir.length > 0 && (
        <section className="fim-subir">
          <h2 className="secao">Bateu o máximo da faixa</h2>
          {subir.map((e) => <p key={e.nome}><Icone nome="subir" t={20} /><b>{e.nome}</b>{e.tempo ? 'aumenta o tempo' : 'sobe o peso'}</p>)}
        </section>
      )}
    </Tela>
  );
}
