import * as db from './db.js';
import { guardarOffline } from './imagens.js';
import { ler, mudar, PADRAO } from './loja.js';
import { ordenar } from '../dominio/backup.js';
import { treinoPorId } from '../dominio/plano.js';

export async function iniciar() {
  try {
    const d = await db.carregar();
    let ativa = d.ativa ?? null;
    if (ativa && !treinoPorId(ativa.treino)) ativa = null;
    mudar({
      ...PADRAO, ...d, ativa,
      config: { ...PADRAO.config, ...d.config },
      sessoes: ordenar(d.sessoes),
      pronto: true,
    });
    navigator.storage?.persist?.().catch(() => {});
    guardarOffline(Object.values(ler().animacoes).map((a) => a.banco));
  } catch (e) {
    console.error(e);
    mudar({ erro: 'Não consegui abrir os dados salvos neste navegador.' });
  }
}
