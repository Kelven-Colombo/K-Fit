// IndexedDB. Só este arquivo conhece o banco.
import { openDB } from 'idb';

const banco = openDB('kfit', 1, {
  upgrade(db) {
    db.createObjectStore('sessoes', { keyPath: 'id' });
    db.createObjectStore('dados'); // config, animacoes, variantes, ativa, descanso
  },
});

export async function carregar() {
  const db = await banco;
  const [sessoes, chaves, valores] = await Promise.all([db.getAll('sessoes'), db.getAllKeys('dados'), db.getAll('dados')]);
  return { sessoes, ...Object.fromEntries(chaves.map((c, i) => [c, valores[i]])) };
}

export const gravarDado = async (chave, valor) => (await banco).put('dados', valor, chave);
export const apagarSessao = async (id) => (await banco).delete('sessoes', id);

// Uma transação só: o treino entra no histórico e deixa de estar em andamento juntos.
export async function gravarConclusao(sessao) {
  const tx = (await banco).transaction(['sessoes', 'dados'], 'readwrite');
  await Promise.all([tx.objectStore('sessoes').put(sessao), tx.objectStore('dados').put(null, 'ativa'), tx.objectStore('dados').put(null, 'descanso'), tx.done]);
}

export async function substituirTudo({ sessoes, ...dados }) {
  const tx = (await banco).transaction(['sessoes', 'dados'], 'readwrite');
  const s = tx.objectStore('sessoes');
  const d = tx.objectStore('dados');
  s.clear();
  d.clear();
  sessoes.forEach((x) => s.put(x));
  Object.entries(dados).forEach(([c, v]) => d.put(v, c));
  await tx.done;
}
