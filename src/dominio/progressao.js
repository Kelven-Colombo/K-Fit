// Séries, última carga e progressão dupla. Funções puras: sem tela nem banco de dados.
export const feitas = (entrada) => entrada.series.filter((s) => s.feita);

export function ultimaEntrada(sessoes, exId) {
  for (let i = sessoes.length - 1; i >= 0; i--) {
    const e = sessoes[i].entradas[exId];
    if (e && feitas(e).length) return e;
  }
  return null;
}

// Progressão dupla: todas as séries feitas, todas no máximo da faixa.
export const bateuMaximo = (entrada) =>
  !!entrada && entrada.series.every((s) => s.feita && (entrada.tempo ? s.carga : s.reps) >= entrada.max);

export const qtdSeries = (ex, primeiraSemana) => (primeiraSemana ? Math.min(2, ex.series) : ex.series);

export function novaEntrada(ex, primeiraSemana, ultima) {
  const antes = ultima ? feitas(ultima) : [];
  const subir = bateuMaximo(ultima);
  const series = Array.from({ length: qtdSeries(ex, primeiraSemana) }, (_, i) => {
    const a = antes[i] ?? antes.at(-1);
    return ex.tempo
      ? { carga: a?.carga ?? ex.min, reps: null, feita: false }
      : { carga: a?.carga ?? null, reps: subir ? ex.min : (a?.reps ?? ex.min), feita: false };
  });
  return { nome: ex.nome, tempo: ex.tempo, min: ex.min, max: ex.max, series };
}

export const maiorCarga = (entrada) => {
  const cargas = feitas(entrada).map((s) => s.carga).filter((c) => c != null);
  return cargas.length ? Math.max(...cargas) : null;
};

// Progresso da sessão em séries, considerando só o que vale hoje no plano.
export function progresso(sessao, exercicios) {
  let feito = 0;
  let total = 0;
  for (const ex of exercicios) {
    const e = sessao?.entradas[ex.id];
    total += e ? e.series.length : qtdSeries(ex, sessao?.primeiraSemana);
    feito += e ? feitas(e).length : 0;
  }
  return { feito, total };
}

export const seriesFeitas = (sessao) => Object.values(sessao.entradas).reduce((n, e) => n + feitas(e).length, 0);

export function historicoDe(sessoes, exId) {
  return sessoes.flatMap((s) => {
    const e = s.entradas[exId];
    return e && feitas(e).length ? [{ sessao: s, entrada: e, series: feitas(e), carga: maiorCarga(e) }] : [];
  });
}
