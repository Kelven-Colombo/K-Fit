import { expect, it } from 'vitest';
import { buscar } from '../src/dominio/busca.js';

it.each([
  ['supino', 'Bench Press'], ['cadeira extensora', 'Leg Extension'], ['flexões', 'Push'], ['elevação pélvica', 'Hip Thrust'],
  ['panturrilha sentado', 'Seated Calf'], ['bíceps halteres', 'Dumbbell'], ['ombro aparelho', 'Machine'],
])('"%s" acha %s', (texto, esperado) => expect(buscar(texto)[0].nome).toContain(esperado));

it('sem resultado devolve lista vazia', () => expect(buscar('xyzq')).toEqual([]));
it('sem texto sugere o mesmo músculo, sem repetir o atual', () => {
  const r = buscar('', 'Machine_Bench_Press');
  expect(r.every((e) => e.musculo === 'chest' && e.id !== 'Machine_Bench_Press')).toBe(true);
});
