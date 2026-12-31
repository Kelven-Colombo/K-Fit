// Busca no Free Exercise DB (nomes em inglês) aceitando termos de academia em português.
import banco from './banco.json';

export const MUSCULOS = {
  abdominals: 'abdômen', abductors: 'abdutores', adductors: 'adutores', biceps: 'bíceps', calves: 'panturrilha', chest: 'peito',
  forearms: 'antebraço', glutes: 'glúteo', hamstrings: 'posterior da coxa', lats: 'costas (dorsal)', 'lower back': 'lombar',
  'middle back': 'costas (meio)', neck: 'pescoço', quadriceps: 'quadríceps', shoulders: 'ombro', traps: 'trapézio', triceps: 'tríceps',
};
export const EQUIPAMENTOS = {
  'body only': 'peso do corpo', machine: 'aparelho', other: 'outro', 'foam roll': 'rolo', kettlebells: 'kettlebell', dumbbell: 'halteres',
  cable: 'cabo / polia', barbell: 'barra', bands: 'elástico', 'medicine ball': 'medicine ball', 'exercise ball': 'bola', 'e-z curl bar': 'barra W',
};

const TERMOS = {
  'crucifixo inverso': 'reverse fly', 'fly inverso': 'reverse fly', 'voador inverso': 'reverse fly', 'crucifixo no voador': 'butterfly',
  'elevacao lateral': 'lateral raise', 'elevacao frontal': 'front raise', 'elevacao pelvica': 'hip thrust', 'levantamento terra': 'deadlift',
  'pulley frente': 'lat pulldown', 'puxada frente': 'lat pulldown', 'puxada alta': 'lat pulldown', 'triceps pulley': 'triceps pushdown',
  'triceps corda': 'triceps pushdown rope', 'triceps testa': 'triceps lying extension', 'triceps frances': 'triceps extension',
  'cadeira extensora': 'leg extension', 'banco extensor': 'leg extension', 'mesa flexora': 'lying leg curl', 'cadeira flexora': 'seated leg curl',
  'banco flexor': 'leg curl', 'cadeira abdutora': 'abductor', 'cadeira adutora': 'adductor', 'prancha lateral': 'side bridge',
  'rosca scott': 'preacher curl', 'rosca martelo': 'hammer curl', 'rosca direta': 'barbell curl', 'rosca concentrada': 'concentration curl',
  'rosca inversa': 'reverse curl', 'remada alta': 'upright row', 'remada baixa': 'seated cable row', 'remada curvada': 'bent over row',
  'remada cavalinho': 't-bar row', 'barra fixa': 'pullup', 'barra guiada': 'smith', 'barra w': 'e-z', 'peck deck': 'butterfly', 'em pe': 'standing',
  'leg press': 'leg press', 'supino reto': 'bench press', 'agachamento hack': 'hack squat', 'peso do corpo': 'corpo', 'flexao de braco': 'pushup',
  supino: 'bench press', agachamento: 'squat', remada: 'row', puxada: 'pulldown', pulley: 'cabo', extensora: 'leg extension',
  extensor: 'leg extension', flexora: 'leg curl', flexor: 'leg curl', abdutora: 'abductor', adutora: 'adductor', crucifixo: 'fly', voador: 'butterfly',
  desenvolvimento: 'shoulder press', rosca: 'curl', prancha: 'plank', terra: 'deadlift', afundo: 'lunge', avanco: 'lunge', passada: 'lunge',
  mergulho: 'dip', paralela: 'dip', flexao: 'pushup', halter: 'dumbbell', smith: 'smith', maquina: 'aparelho', polia: 'cabo', sentado: 'seated',
  sentada: 'seated', deitado: 'lying', inclinado: 'incline', declinado: 'decline', inverso: 'reverse', invertido: 'reverse', coice: 'kickback',
  encolhimento: 'shrug', bicicleta: 'bicycl', bike: 'bicycl', esteira: 'treadmill', ponte: 'bridge', corda: 'rope', alongamento: 'stretch',
  abdominal: 'abdomen', perna: 'leg', unilateral: 'one arm', frontal: 'front', bulgaro: 'split squat',
};
const FRASES = Object.keys(TERMOS).sort((a, b) => b.length - a.length);
const VAZIAS = new Set(['de', 'do', 'da', 'no', 'na', 'com', 'o', 'a', 'em', 'para', 'e', 'reto', 'reta', 'ou']);

const simples = (t) => t.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[^a-z0-9]+/g, ' ').trim();

const indice = banco.map((e) => {
  const nome = simples(e.nome);
  return { ...e, nomeBusca: nome, junto: nome.replaceAll(' ', ''), extra: simples(`${MUSCULOS[e.musculo] ?? ''} ${EQUIPAMENTOS[e.equip] ?? ''}`) };
});
export const porId = new Map(indice.map((e) => [e.id, e]));
export const todosIds = banco.map((e) => e.id);

function traduzir(texto) {
  // plurais: flexões -> flexao, abdominais -> abdominal
  let resto = ` ${simples(texto).replace(/oes\b/g, 'ao').replace(/ais\b/g, 'al')} `;
  const palavras = [];
  for (const f of FRASES) {
    const alvo = new RegExp(` ${f}(s|es)? `);
    if (alvo.test(resto)) {
      resto = resto.replace(alvo, ' ');
      palavras.push(...simples(TERMOS[f]).split(' '));
    }
  }
  return [...new Set([...palavras, ...resto.split(' ').filter((p) => p && !VAZIAS.has(p))])];
}

export function buscar(texto, bancoAtual) {
  const palavras = traduzir(texto);
  if (!palavras.length) {
    const ref = porId.get(bancoAtual);
    if (!ref) return indice;
    // Sem texto: sugere o mesmo músculo, começando pelo mesmo tipo de equipamento.
    return indice.filter((e) => e.musculo === ref.musculo && e.id !== ref.id).sort((a, b) => (b.equip === ref.equip) - (a.equip === ref.equip));
  }
  const pontuados = indice.map((e) => {
    let achou = 0;
    let pontos = 0;
    for (const p of palavras) {
      const noNome = ` ${e.nomeBusca}`.includes(` ${p}`) || (p.length > 3 && e.junto.includes(p));
      if (noNome || ` ${e.extra}`.includes(` ${p}`)) achou++;
      if (noNome) pontos += 2;
    }
    return { e, achou, pontos };
  });
  const melhor = Math.max(...pontuados.map((x) => x.achou));
  if (!melhor) return [];
  return pontuados
    .filter((x) => x.achou === melhor)
    .sort((a, b) => b.pontos - a.pontos || a.e.nome.length - b.e.nome.length)
    .map((x) => x.e);
}
