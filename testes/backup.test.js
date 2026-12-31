import { describe, expect, it } from 'vitest';
import { lerBackup, montarBackup } from '../src/dominio/backup.js';

const serie = { carga: 40, reps: 12, feita: true };
const sessao = (id, fim) => ({ id, treino: 'A', inicio: fim - 1000, fim, obs: '', cardio: true, entradas: { 'leg-press': { nome: 'Leg press', tempo: false, min: 10, max: 12, series: [serie] } } });
const estado = { sessoes: [sessao('1', 5000), sessao('2', 9000)], ativa: null, animacoes: { prancha: { status: 'sem', banco: null } }, variantes: {}, config: { descanso: 90 }, recado: 'não vai junto' };

describe('backup', () => {
  it('importa o que exportou', () => {
    const dados = { ...estado };
    delete dados.recado;
    expect(lerBackup(montarBackup(estado))).toEqual(dados);
  });
  it('aceita backup do app antigo e põe os treinos em ordem', () => {
    const antigo = { ...JSON.parse(montarBackup(estado)), app: 'treino', sessoes: [sessao('2', 9000), sessao('1', 5000)] };
    expect(lerBackup(JSON.stringify(antigo)).sessoes.map((s) => s.id)).toEqual(['1', '2']);
  });
  it.each([
    ['texto solto', 'oi', /JSON/],
    ['outro app', '{"app":"x","versao":1}', /não é um backup/],
    ['faltando partes', '{"app":"kfit","versao":1}', /incompleto/],
    ['série estragada', montarBackup(estado).replace('"carga": 40', '"carga": "muito"'), /incompleto/],
  ])('recusa %s', (_, texto, erro) => expect(() => lerBackup(texto)).toThrow(erro));
});
