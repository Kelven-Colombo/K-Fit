import { useEffect, useRef, useState } from 'react';
import Icone from './Icone.jsx';
import { num } from '../dominio/formato.js';

// Número grande com − e +. Segurar o botão repete; tocar no número abre o teclado.
export default function Passo({ rotulo, valor, passo = 1, min = 0, max = 999, decimal, aoMudar }) {
  const [texto, setTexto] = useState(null);
  const ref = useRef();
  ref.current = { valor, aoMudar };
  const relogio = useRef();
  const parar = () => clearTimeout(relogio.current);
  useEffect(() => parar, []);

  const andar = (sinal) => {
    const { valor: v, aoMudar: f } = ref.current;
    const novo = Math.min(max, Math.max(min, Math.round(((v ?? 0) + sinal * passo) * 100) / 100));
    if (novo !== v) f(novo);
  };
  const segurar = (sinal) => {
    parar();
    const repetir = (espera) => {
      relogio.current = setTimeout(() => { andar(sinal); repetir(110); }, espera);
    };
    repetir(450);
  };
  const digitar = (t) => {
    setTexto(t);
    const n = Number(t.replace(',', '.'));
    if (t.trim() === '') { if (decimal) aoMudar(null); }
    else if (Number.isFinite(n) && n >= min && n <= max) aoMudar(decimal ? n : Math.round(n));
  };
  const botao = (sinal, icone, nome) => (
    <button type="button" aria-label={`${nome} ${rotulo}`} onClick={() => andar(sinal)} onPointerDown={() => segurar(sinal)}
      onPointerUp={parar} onPointerLeave={parar} onPointerCancel={parar} onContextMenu={(e) => e.preventDefault()}>
      <Icone nome={icone} t={28} />
    </button>
  );
  return (
    <div className="passo">
      {botao(-1, 'menos', 'Diminuir')}
      <label>
        <input inputMode={decimal ? 'decimal' : 'numeric'} enterKeyHint="done" value={texto ?? (valor == null ? '' : num(valor))} placeholder="–"
          onFocus={(e) => e.target.select()} onChange={(e) => digitar(e.target.value)} onBlur={() => setTexto(null)}
          onKeyDown={(e) => e.key === 'Enter' && e.target.blur()} />
        <span>{rotulo}</span>
      </label>
      {botao(1, 'mais', 'Aumentar')}
    </div>
  );
}
