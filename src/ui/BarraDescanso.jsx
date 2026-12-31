import { useEffect, useState } from 'react';
import Icone from './Icone.jsx';
import { ajustarDescanso, pararDescanso } from '../dados/sessao.js';

export default function BarraDescanso({ descanso }) {
  const [agora, setAgora] = useState(Date.now());
  useEffect(() => {
    setAgora(Date.now());
    const t = setInterval(() => setAgora(Date.now()), 200);
    return () => clearInterval(t);
  }, [descanso]);
  const falta = Math.min(descanso.total, Math.max(0, Math.ceil((descanso.fim - agora) / 1000)));
  const acabou = falta === 0;
  const parte = Math.min(1, Math.max(0, (descanso.fim - agora) / 1000 / descanso.total));
  return (
    <div className="descanso" data-fim={acabou || undefined}>
      <svg viewBox="0 0 56 56" className="descanso-anel" aria-hidden="true">
        <circle cx="28" cy="28" r="23" />
        <circle cx="28" cy="28" r="23" pathLength="1" strokeDasharray={`${parte} 1`} />
      </svg>
      <div className="descanso-tempo" role="timer">
        <strong>{acabou ? 'Bora!' : `${Math.floor(falta / 60)}:${String(falta % 60).padStart(2, '0')}`}</strong>
        <span>{acabou ? 'próxima série' : 'descanso'}</span>
      </div>
      {!acabou && <button onClick={() => ajustarDescanso(-15)} aria-label="Menos 15 segundos">−15</button>}
      {!acabou && <button onClick={() => ajustarDescanso(15)} aria-label="Mais 15 segundos">+15</button>}
      <button onClick={pararDescanso} aria-label={acabou ? 'Fechar' : 'Pular descanso'}><Icone nome="fechar" t={20} /></button>
    </div>
  );
}
