// Ajustes, alternativas do plano e a animação escolhida para cada exercício.
import { guardarOffline } from './imagens.js';
import { ler, salvar } from './loja.js';

export function configurar(parte) {
  if ('primeiraSemana' in parte) parte.primeiraSemanaDesde = parte.primeiraSemana ? Date.now() : null;
  salvar('config', { ...ler().config, ...parte });
}
export const escolherVariante = (slotId, id) => salvar('variantes', { ...ler().variantes, [slotId]: id });
export function escolherAnimacao(exId, status, banco = null) {
  salvar('animacoes', { ...ler().animacoes, [exId]: { status, banco } });
  if (banco) guardarOffline([banco]);
}
export function animacaoDe(ex, animacoes) {
  const a = animacoes[ex.id];
  if (a?.status === 'sem') return { banco: null, confirmado: true };
  return { banco: a?.banco ?? ex.banco ?? null, confirmado: !!a || !ex.banco };
}
