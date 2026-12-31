import { describe, expect, it } from 'vitest';
import { textoFaixa, textoSeries } from '../src/dominio/formato.js';
import { bateuMaximo, historicoDe, maiorCarga, novaEntrada, progresso, ultimaEntrada } from '../src/dominio/progressao.js';

const ex = { id: 'supino', nome: 'Supino', tempo: false, series: 3, min: 8, max: 12 };
const prancha = { id: 'prancha', nome: 'Prancha', tempo: true, series: 3, min: 20, max: 30 };
const s = (carga, reps, feita = true) => ({ carga, reps, feita });
const entrada = (series, tempo = false, max = 12) => ({ nome: 'x', tempo, min: 8, max, series });
const sessao = (e, id = 'supino') => ({ entradas: { [id]: e } });

describe('sobe o peso', () => {
  it('só quando todas as séries foram feitas no máximo', () => {
    expect(bateuMaximo(entrada([s(40, 12), s(40, 12), s(40, 13)]))).toBe(true);
    expect(bateuMaximo(entrada([s(40, 12), s(40, 12), s(40, 11)]))).toBe(false);
    expect(bateuMaximo(entrada([s(40, 12), s(40, 12), s(40, 12, false)]))).toBe(false);
    expect(bateuMaximo(null)).toBe(false);
  });
  it('em exercício de tempo olha os segundos', () => {
    expect(bateuMaximo(entrada([s(30, null), s(30, null)], true, 30))).toBe(true);
    expect(bateuMaximo(entrada([s(30, null), s(25, null)], true, 30))).toBe(false);
  });
});

describe('valores que já vêm preenchidos', () => {
  it('primeira vez: sem carga e no mínimo da faixa', () => {
    expect(novaEntrada(ex, false, null).series).toEqual(Array(3).fill(s(null, 8, false)));
    expect(novaEntrada(prancha, false, null).series[0].carga).toBe(20);
  });
  it('repete a última sessão, série por série', () => {
    const n = novaEntrada(ex, false, entrada([s(40, 10), s(40, 9), s(35, 8)]));
    expect(n.series.map((x) => [x.carga, x.reps])).toEqual([[40, 10], [40, 9], [35, 8]]);
  });
  it('volta para o mínimo depois de bater o máximo', () => {
    expect(novaEntrada(ex, false, entrada([s(40, 12), s(40, 12), s(40, 12)])).series[0]).toEqual(s(40, 8, false));
  });
  it('primeira semana: 2 séries', () => {
    expect(novaEntrada(ex, true, null).series).toHaveLength(2);
    expect(novaEntrada({ ...ex, series: 1 }, true, null).series).toHaveLength(1);
  });
});

describe('histórico', () => {
  const sessoes = [sessao(entrada([s(40, 12)])), sessao(entrada([s(45, 10), s(50, 8, false)])), sessao(entrada([s(99, 9, false)]))];
  it('ignora séries e sessões não feitas', () => {
    expect(ultimaEntrada(sessoes, 'supino').series[0].carga).toBe(45);
    expect(historicoDe(sessoes, 'supino').map((h) => h.carga)).toEqual([40, 45]);
    expect(maiorCarga(entrada([s(null, 10)]))).toBeNull();
  });
  it('conta o progresso com séries ainda não abertas', () => {
    expect(progresso(sessao(entrada([s(40, 12), s(40, 12, false)])), [ex, prancha])).toEqual({ feito: 1, total: 5 });
  });
});

describe('textos', () => {
  it('agrupa séries com a mesma carga', () => {
    expect(textoSeries(entrada([s(40, 12), s(40, 10), s(42.5, 8)]))).toBe('40 kg × 12, 10 · 42,5 kg × 8');
    expect(textoSeries(entrada([s(null, 12)]))).toBe('sem carga × 12');
  });
  it('mostra a faixa', () => {
    expect(textoFaixa(ex)).toBe('8–12');
    expect(textoFaixa({ min: 20, max: 20, tempo: true, cadaLado: true })).toBe('20 s cada lado');
  });
});
