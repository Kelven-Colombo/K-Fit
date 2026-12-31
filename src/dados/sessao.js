// Treino em andamento, descanso e histórico.
import * as db from './db.js';
import { falhou, ler, mudar, salvar } from './loja.js';
import { ordenar } from '../dominio/backup.js';
import { novaEntrada, seriesFeitas, ultimaEntrada } from '../dominio/progressao.js';

export function comecar(treinoId) {
  salvar('ativa', { id: crypto.randomUUID?.() ?? String(Date.now()), treino: treinoId, inicio: Date.now(), primeiraSemana: ler().config.primeiraSemana, entradas: {}, cardio: false, obs: '' });
}
export const editarAtiva = (parte) => ler().ativa && salvar('ativa', { ...ler().ativa, ...parte });
export function descartar() {
  salvar('ativa', null);
  salvar('descanso', null);
}

export const entradaDe = (ex) =>
  ler().ativa?.entradas[ex.id] ?? novaEntrada(ex, ler().ativa?.primeiraSemana, ultimaEntrada(ler().sessoes, ex.id));

function salvarSeries(ex, series) {
  editarAtiva({ entradas: { ...ler().ativa.entradas, [ex.id]: { ...entradaDe(ex), series } } });
}

// A carga nova vale também para as próximas séries ainda não feitas.
export function editarSerie(ex, i, parte) {
  salvarSeries(ex, entradaDe(ex).series.map((s, k) => {
    if (k === i) return { ...s, ...parte };
    return 'carga' in parte && k > i && !s.feita ? { ...s, carga: parte.carga } : s;
  }));
}
export function subirCarga(ex, carga) {
  salvarSeries(ex, entradaDe(ex).series.map((s) => (s.feita ? s : { ...s, carga, reps: ex.tempo ? null : ex.min })));
}
export function marcarSerie(ex, i, feita) {
  salvarSeries(ex, entradaDe(ex).series.map((s, k) => (k === i ? { ...s, feita } : s)));
  if (feita) {
    editarAtiva({ ultimaSerie: Date.now() });
    const total = ler().config.descanso;
    salvar('descanso', { fim: Date.now() + total * 1000, total });
  } else salvar('descanso', null);
}
export const pararDescanso = () => salvar('descanso', null);
export function ajustarDescanso(seg) {
  const d = ler().descanso;
  if (!d) return;
  const resta = Math.min(120, Math.max(1, (d.fim - Date.now()) / 1000 + seg));
  salvar('descanso', { fim: Date.now() + resta * 1000, total: Math.max(d.total, Math.ceil(resta)) });
}

export async function concluir() {
  const a = ler().ativa;
  const entradas = Object.fromEntries(Object.entries(a.entradas).filter(([, e]) => e.series.some((s) => s.feita)));
  // Esqueceu de concluir e voltou horas depois? Vale o horário da última série.
  const esquecido = a.ultimaSerie && Date.now() - a.ultimaSerie > 3 * 36e5;
  const sessao = { ...a, entradas, obs: a.obs.trim(), fim: esquecido ? a.ultimaSerie : Date.now() };
  if (!seriesFeitas(sessao)) return null;
  try {
    await db.gravarConclusao(sessao);
  } catch (e) {
    falhou(e);
    return null;
  }
  mudar({ sessoes: ordenar([...ler().sessoes, sessao]), ativa: null, descanso: null });
  return sessao.id;
}
export async function apagarSessao(id) {
  try {
    await db.apagarSessao(id);
    mudar({ sessoes: ler().sessoes.filter((s) => s.id !== id) });
  } catch (e) {
    falhou(e);
  }
}
