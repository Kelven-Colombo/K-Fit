// Confere o plano.json. Usado no build (para falhar aqui, e não na academia) e nos testes.
// existeBanco(id): diz se há fotos daquele exercício. Devolve os ids de fotos usados no plano.
export function validarPlano(plano, existeBanco) {
  const ids = new Set();
  const bancos = new Set();
  for (const t of plano.treinos)
    for (const e of t.exercicios)
      for (const x of [e, ...(e.alternativas ?? []).map((a) => ({ ...e, ...a }))]) {
        const onde = `plano.json, ${t.nome}, "${x.nome}"`;
        const faixa = x.tipo === 'tempo' ? x.segundos : x.reps;
        if (!x.id || ids.has(x.id)) throw new Error(`${onde}: "id" faltando ou repetido (${x.id}).`);
        if (!(x.series >= 1)) throw new Error(`${onde}: "series" precisa ser um número.`);
        if (!Array.isArray(faixa) || faixa.length !== 2 || !(faixa[0] <= faixa[1]))
          throw new Error(`${onde}: use "reps": [mínimo, máximo] (ou "segundos" quando "tipo" for "tempo").`);
        if (x.banco && !existeBanco(x.banco))
          throw new Error(`${onde}: não existe "${x.banco}" em public/banco.`);
        ids.add(x.id);
        if (x.banco) bancos.add(x.banco);
      }
  return [...bancos];
}
