import { existsSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
import { exerciciosDe, plano, proximoTreino, resolver, treinoPorId } from '../src/dominio/plano.js';
import { validarPlano } from '../src/dominio/validarPlano.js';

const feito = (treino) => ({ treino });

describe('sequência A/B', () => {
  it('começa no A e alterna a partir do último concluído', () => {
    expect(proximoTreino([]).id).toBe('A');
    expect(proximoTreino([feito('A')]).id).toBe('B');
    expect(proximoTreino([feito('A'), feito('B')]).id).toBe('A');
    expect(proximoTreino([feito('A'), feito('A')]).id).toBe('B');
  });
  it('volta ao começo se o último treino saiu do plano', () => {
    expect(proximoTreino([feito('Z')]).id).toBe('A');
  });
});

describe('alternativas', () => {
  const slot = treinoPorId('B').exercicios.find((e) => e.id === 'elevacao-pelvica');
  it('usa o principal sem escolha e troca faixa, id e fotos com escolha', () => {
    expect(resolver(slot, {})).toMatchObject({ id: 'elevacao-pelvica', min: 10, max: 12 });
    expect(resolver(slot, { 'elevacao-pelvica': 'cadeira-abdutora' })).toMatchObject({ id: 'cadeira-abdutora', slotId: 'elevacao-pelvica', min: 12, max: 15, series: 3, banco: 'Thigh_Abductor' });
  });
});

describe('plano.json', () => {
  const temFoto = (id) => existsSync(`public/banco/${id}/0.webp`) && existsSync(`public/banco/${id}/1.webp`);
  it('é válido e tem todas as fotos', () => {
    expect(validarPlano(plano, temFoto).length).toBeGreaterThan(0);
    expect(plano.treinos.map((t) => exerciciosDe(t, {}).length)).toEqual([7, 9]);
  });
  it.each([
    ['foto inexistente', { banco: 'Nao_Existe' }, /não existe "Nao_Existe"/],
    ['faixa invertida', { reps: [12, 8] }, /mínimo, máximo/],
    ['id repetido', { id: 'supino-aparelho' }, /repetido/],
  ])('recusa %s', (_, mudanca, erro) => {
    const ruim = structuredClone(plano);
    Object.assign(ruim.treinos[0].exercicios[0], mudanca);
    expect(() => validarPlano(ruim, temFoto)).toThrow(erro);
  });
});
