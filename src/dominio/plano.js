// O plano (plano.json) e a sequência dos treinos.
import plano from '../../plano.json';

export { plano };
export const treinoPorId = (id) => plano.treinos.find((t) => t.id === id);

// Exercício que vale para aquela posição do plano, já com a alternativa escolhida.
export function resolver(slot, variantes) {
  const alt = slot.alternativas?.find((a) => a.id === variantes[slot.id]);
  const e = { ...slot, ...alt };
  if (alt) {
    e.tambem = alt.tambem;
    e.avisoAnimacao = alt.avisoAnimacao;
  }
  const [min, max] = e.tipo === 'tempo' ? e.segundos : e.reps;
  return { ...e, slotId: slot.id, tempo: e.tipo === 'tempo', min, max, passo: e.passo ?? 2.5 };
}
export const exerciciosDe = (treino, variantes) => treino.exercicios.map((s) => resolver(s, variantes));

// A, B, A, B... sempre a partir do último treino concluído, não do dia da semana.
export function proximoTreino(sessoes) {
  const i = plano.treinos.findIndex((t) => t.id === sessoes.at(-1)?.treino);
  return plano.treinos[(i + 1) % plano.treinos.length];
}
export const outrosTreinos = (id) => plano.treinos.filter((t) => t.id !== id);
