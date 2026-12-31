import * as db from './db.js';
import { guardarOffline } from './imagens.js';
import { mudar, PADRAO } from './loja.js';

export async function restaurar(backup) {
  const dados = { ...backup, config: { ...PADRAO.config, ...backup.config }, descanso: null };
  await db.substituirTudo(dados);
  mudar(dados);
  guardarOffline(Object.values(dados.animacoes).map((a) => a.banco));
}
