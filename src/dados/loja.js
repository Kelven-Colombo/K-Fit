// Estado único do app. Tudo o que muda passa por mudar() (só tela) ou salvar() (tela + IndexedDB).
import { useSyncExternalStore } from 'react';
import * as db from './db.js';

export const PADRAO = {
  sessoes: [],
  ativa: null,
  descanso: null, // { fim, total }
  animacoes: {}, // exId -> { status: 'confirmado' | 'sem', banco }
  variantes: {}, // slotId -> id da alternativa escolhida
  config: { descanso: 90, primeiraSemana: false, primeiraSemanaDesde: null, notificar: false },
};

let estado = { ...PADRAO, pronto: false, erro: null, recado: null };
const ouvintes = new Set();
const avisar = () => ouvintes.forEach((f) => f());
export const mudar = (parte) => {
  estado = { ...estado, ...parte };
  avisar();
};
export const ler = () => estado;
export const useEstado = () => useSyncExternalStore((f) => (ouvintes.add(f), () => ouvintes.delete(f)), ler);

let relogioRecado;
export function recado(texto, acao) {
  clearTimeout(relogioRecado);
  mudar({ recado: { texto, acao, id: Date.now() } });
  if (!acao) relogioRecado = setTimeout(() => mudar({ recado: null }), 3500);
}
export const fecharRecado = () => mudar({ recado: null });

export const falhou = (e) => {
  console.error(e);
  recado('Não consegui salvar. Confira o espaço livre do celular.');
};
export function salvar(chave, valor) {
  mudar({ [chave]: valor });
  db.gravarDado(chave, valor).catch(falhou);
}
