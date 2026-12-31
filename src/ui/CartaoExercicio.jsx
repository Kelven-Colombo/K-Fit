import Animacao from './Animacao.jsx';
import Icone from './Icone.jsx';
import { useEstado } from '../dados/loja.js';
import { animacaoDe } from '../dados/preferencias.js';
import { num, textoFaixa, textoSeries } from '../dominio/formato.js';
import { bateuMaximo, qtdSeries, ultimaEntrada } from '../dominio/progressao.js';
import { ir } from './rota.js';

// Lembra qual foto "cresce" ao abrir e "encolhe" ao voltar.
let emFoco = null;

export default function CartaoExercicio({ ex, i, treinoId, primeiraSemana, entrada }) {
  const { animacoes, sessoes } = useEstado();
  const { banco, confirmado } = animacaoDe(ex, animacoes);
  const ultima = ultimaEntrada(sessoes, ex.id);
  const total = entrada?.series.length ?? qtdSeries(ex, primeiraSemana);
  const feitas = entrada?.series.filter((s) => s.feita).length ?? 0;
  const pronto = feitas === total;
  const chave = `${treinoId}/${i}`;

  const abrir = (e) => {
    document.querySelectorAll('.cartao .foto').forEach((f) => (f.style.viewTransitionName = ''));
    e.currentTarget.querySelector('.foto').style.viewTransitionName = 'foto';
    emFoco = chave;
    ir(`/ex/${chave}`);
  };
  return (
    <button className="cartao" data-pronto={pronto || undefined} onClick={abrir} style={{ '--n': i }}>
      <div className="foto" style={{ viewTransitionName: emFoco === chave ? 'foto' : undefined }}>
        <Animacao banco={banco} nome={ex.nome} mini />
        {pronto && <span className="feito"><Icone nome="certo" t={30} /></span>}
      </div>
      <div className="cartao-texto">
        <h3>{ex.nome}</h3>
        <p className="faixa">{total} × {textoFaixa(ex)}</p>
        <p className="dica">{ex.dica}</p>
        {ultima && <p className="ultima">Última: {textoSeries(ultima)}</p>}
        <div className="selos">
          {!confirmado && <span className="selo conferir">conferir</span>}
          {bateuMaximo(ultima) && !pronto && <span className="selo subir"><Icone nome="subir" t={14} />{ex.tempo ? 'aumenta o tempo' : 'sobe o peso'}</span>}
          {feitas > 0 && !pronto && <span className="selo">{num(feitas)} de {total}</span>}
        </div>
      </div>
    </button>
  );
}
