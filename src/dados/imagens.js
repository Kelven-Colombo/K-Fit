// Fotos do Free Exercise DB e a cópia delas para uso sem internet.
const CACHE = 'kfit-banco'; // mesmo nome no vite.config.js

export const urlImagem = (id, n) => new URL(`banco/${id}/${n}.webp`, document.baseURI).href;

export async function guardarOffline(ids, aoAvancar) {
  if (!('caches' in window)) return 0;
  const cache = await caches.open(CACHE);
  const fila = [...new Set(ids.filter(Boolean))];
  const total = fila.length;
  let feitos = 0;
  let falhas = 0;
  await Promise.all(Array.from({ length: 8 }, async () => {
    for (let id; (id = fila.pop()); ) {
      for (const n of [0, 1]) {
        const url = urlImagem(id, n);
        try {
          if (await cache.match(url)) continue;
          const r = await fetch(url);
          if (r.ok) await cache.put(url, r);
          else falhas++;
        } catch {
          falhas++;
        }
      }
      aoAvancar?.(++feitos / total);
    }
  }));
  return falhas;
}
