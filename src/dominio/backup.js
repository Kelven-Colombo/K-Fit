// Formato do arquivo de backup: monta e confere antes de aceitar.
import { treinoPorId } from './plano.js';

export const ordenar = (s) => [...s].sort((a, b) => a.fim - b.fim);

const CHAVES = ['sessoes', 'ativa', 'animacoes', 'variantes', 'config'];
export function montarBackup(estado) {
  const dados = Object.fromEntries(CHAVES.map((c) => [c, estado[c]]));
  return JSON.stringify({ app: 'kfit', versao: 1, exportadoEm: new Date().toISOString(), ...dados }, null, 2);
}

const objeto = (x) => !!x && typeof x === 'object' && !Array.isArray(x);
const numeroOuNulo = (x) => x === null || Number.isFinite(x);
const entradaOk = (e) =>
  objeto(e) && typeof e.nome === 'string' && Number.isFinite(e.max) && Array.isArray(e.series) &&
  e.series.every((s) => objeto(s) && numeroOuNulo(s.carga) && numeroOuNulo(s.reps) && typeof s.feita === 'boolean');
const sessaoOk = (s) =>
  objeto(s) && typeof s.id === 'string' && typeof s.treino === 'string' && Number.isFinite(s.inicio) &&
  typeof s.obs === 'string' && objeto(s.entradas) && Object.values(s.entradas).every(entradaOk);

export function lerBackup(texto) {
  let b;
  try {
    b = JSON.parse(texto);
  } catch {
    throw new Error('Esse arquivo não é um JSON válido.');
  }
  // 'treino' era o nome do app antes de virar K-Fit.
  if (!['kfit', 'treino'].includes(b?.app) || b.versao !== 1) throw new Error('Esse arquivo não é um backup deste app.');
  const ok =
    Array.isArray(b.sessoes) && b.sessoes.every((s) => sessaoOk(s) && Number.isFinite(s.fim)) &&
    (b.ativa == null || (sessaoOk(b.ativa) && !!treinoPorId(b.ativa.treino))) &&
    objeto(b.animacoes) && Object.values(b.animacoes).every(objeto) && objeto(b.variantes) && objeto(b.config);
  if (!ok) throw new Error('O backup está incompleto ou danificado. Nada foi alterado.');
  return {
    sessoes: ordenar(b.sessoes), ativa: b.ativa ?? null, animacoes: b.animacoes, variantes: b.variantes,
    config: b.config,
  };
}
