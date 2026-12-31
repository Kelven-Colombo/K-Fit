import Tela from '../ui/Tela.jsx';
import { plano } from '../dominio/plano.js';

export default function Regras() {
  return (
    <Tela titulo="Regras" abas>
      <dl className="regras">
        {plano.regras.map((r) => (
          <div key={r.titulo} data-nivel={r.nivel}>
            <dt>{r.titulo}</dt>
            <dd>{r.texto}</dd>
          </div>
        ))}
      </dl>
    </Tela>
  );
}
