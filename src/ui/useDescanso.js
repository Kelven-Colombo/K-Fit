import { useEffect } from 'react';
import { ler } from '../dados/loja.js';
import { pararDescanso } from '../dados/sessao.js';
import { manterTelaLigada, notificar, vibrar, visivel } from '../plataforma/index.js';

const PADRAO = [400, 150, 400, 150, 700];

// Conta por horário de término, então continua certo mesmo se o app ficar em segundo plano.
export function useDescanso(descanso, avisarFora) {
  useEffect(() => {
    if (!descanso) return;
    let relogio;
    const conferir = () => {
      const falta = descanso.fim - Date.now();
      if (falta > 0) {
        relogio = setTimeout(conferir, falta);
        return;
      }
      if (falta < -10000) {
        pararDescanso();
        return;
      }
      if (visivel()) vibrar(PADRAO);
      else if (avisarFora) notificar('Descanso acabou', 'Bora pra próxima série.', PADRAO);
      relogio = setTimeout(() => ler().descanso?.fim === descanso.fim && pararDescanso(), 4000);
    };
    conferir();
    return () => clearTimeout(relogio);
  }, [descanso, avisarFora]);
}

// Com a tela apagada o Android não deixa um app web vibrar.
export function useTelaLigada(ligada) {
  useEffect(() => (ligada ? manterTelaLigada() : undefined), [ligada]);
}
