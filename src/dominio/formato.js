// Como números, séries e datas aparecem na tela.
import { feitas } from './progressao.js';

export const num = (n) => (n == null ? '–' : n.toLocaleString('pt-BR', { maximumFractionDigits: 2 }));
export const textoFaixa = (ex) =>
  (ex.min === ex.max ? `${ex.max}` : `${ex.min}–${ex.max}`) + (ex.tempo ? ' s' : '') + (ex.cadaLado ? ' cada lado' : '');

// "40 kg × 12, 12, 10" ou, se a carga mudou no meio, "40 kg × 12 · 45 kg × 10"
export function textoSeries(entrada) {
  const s = feitas(entrada);
  if (entrada.tempo) return s.map((x) => num(x.carga)).join(', ') + ' s';
  const grupos = [];
  for (const x of s) {
    const g = grupos.at(-1);
    if (g && g.carga === x.carga) g.reps.push(x.reps);
    else grupos.push({ carga: x.carga, reps: [x.reps] });
  }
  return grupos.map((g) => `${g.carga == null ? 'sem carga' : num(g.carga) + ' kg'} × ${g.reps.join(', ')}`).join(' · ');
}

export const dataCurta = (ms) => new Date(ms).toLocaleDateString('pt-BR', { day: 'numeric', month: 'short' }).replace('.', '').replace(' de ', ' ');
export const dataLonga = (ms) => new Date(ms).toLocaleDateString('pt-BR', { weekday: 'long', day: 'numeric', month: 'long' });
export const textoQtd = (n) => `${n} ${n === 1 ? 'série' : 'séries'}`;
export const minutos = (sessao) => Math.max(1, Math.round((sessao.fim - sessao.inicio) / 60000));
