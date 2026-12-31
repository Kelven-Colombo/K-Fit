import { useEffect, useRef } from 'react';

// <dialog> nativo: o gesto de voltar do Android já fecha.
export default function Confirmar({ titulo, texto, sim, perigo, aoSim, aoFechar }) {
  const ref = useRef();
  useEffect(() => { ref.current.showModal(); }, []);
  return (
    <dialog ref={ref} className="folha" onClose={aoFechar} onClick={(e) => e.target === ref.current && ref.current.close()}>
      <div>
        <h2>{titulo}</h2>
        <p>{texto}</p>
        <button className={`botao ${perigo ? 'perigo' : ''}`} onClick={() => { ref.current.close(); aoSim(); }}>{sim}</button>
        <button className="botao fraco" onClick={() => ref.current.close()}>Cancelar</button>
      </div>
    </dialog>
  );
}
