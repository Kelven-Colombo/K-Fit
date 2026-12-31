// Navegação por hash, para o botão/gesto "voltar" do Android funcionar como em app nativo.
import { useSyncExternalStore } from 'react';
import { flushSync } from 'react-dom';

const atual = () => location.hash.slice(1) || '/';
let rota = atual();
let indice = history.state?.i ?? 0;
const rolagem = new Map();
const ouvintes = new Set();

history.scrollRestoration = 'manual';
history.replaceState({ i: indice }, '');

function trocar(dir, animar = true) {
  const aplicar = () => {
    rota = atual();
    flushSync(() => ouvintes.forEach((f) => f()));
    scrollTo(0, dir === 'volta' ? (rolagem.get(rota) ?? 0) : 0);
  };
  document.documentElement.dataset.dir = dir;
  if (animar && document.startViewTransition && document.visibilityState === 'visible') {
    const t = document.startViewTransition(aplicar);
    t.ready.catch(() => {});
    t.finished.catch(() => {});
  } else aplicar();
}

export function ir(para, { trocando = false, dir = 'frente' } = {}) {
  if (para === rota) return;
  rolagem.set(rota, scrollY);
  if (!trocando) indice++;
  history[trocando ? 'replaceState' : 'pushState']({ i: indice }, '', `#${para}`);
  trocar(dir);
}
export function voltar(pai = '/') {
  if (indice > 0) history.back();
  else ir(pai, { trocando: true, dir: 'volta' });
}
addEventListener('popstate', (e) => {
  rolagem.set(rota, scrollY);
  const novo = e.state?.i ?? 0;
  const dir = novo < indice ? 'volta' : 'frente';
  indice = novo;
  if (e.state == null) history.replaceState({ i: novo }, '');
  trocar(dir, !e.hasUAVisualTransition);
});

export const useRota = () => useSyncExternalStore((f) => (ouvintes.add(f), () => ouvintes.delete(f)), () => rota);
