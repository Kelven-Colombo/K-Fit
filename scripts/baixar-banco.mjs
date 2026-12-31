// Baixa o Free Exercise DB e gera:
//   public/banco/<id>/0.webp e 1.webp   (imagens reduzidas, para uso offline)
//   src/dominio/banco.json                      (índice usado na busca)
// Só precisa rodar de novo se quiser atualizar o banco: npm run banco
// Aceita uma cópia já clonada: npm run banco -- /caminho/free-exercise-db
import { execFileSync } from 'node:child_process';
import { existsSync, mkdirSync, mkdtempSync, readFileSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import sharp from 'sharp';

const raiz = join(dirname(fileURLToPath(import.meta.url)), '..');
let origem = process.argv[2];
if (!origem) {
  origem = join(mkdtempSync(join(tmpdir(), 'banco-')), 'db');
  console.log('Clonando o Free Exercise DB...');
  execFileSync('git', ['clone', '--depth', '1', 'https://github.com/yuhonas/free-exercise-db.git', origem], { stdio: 'inherit' });
}

const todos = JSON.parse(readFileSync(join(origem, 'dist/exercises.json'), 'utf8'));
const validos = todos.filter(
  (e) => /^[\w.,'()-]+$/.test(e.id) && e.images.length === 2 && e.images.every((i) => existsSync(join(origem, 'exercises', i))),
);

const fila = [...validos];
let feitos = 0;
await Promise.all(
  Array.from({ length: 8 }, async () => {
    for (let e; (e = fila.pop()); ) {
      const destino = join(raiz, 'public/banco', e.id);
      mkdirSync(destino, { recursive: true });
      for (const n of [0, 1]) {
        await sharp(join(origem, 'exercises', e.images[n]))
          .resize({ width: 560, withoutEnlargement: true })
          .webp({ quality: 55, effort: 5 })
          .toFile(join(destino, `${n}.webp`));
      }
      if (++feitos % 100 === 0) console.log(`${feitos}/${validos.length}`);
    }
  }),
);
writeFileSync(
  join(raiz, 'src/dominio/banco.json'),
  JSON.stringify(validos.map((e) => ({ id: e.id, nome: e.name, musculo: e.primaryMuscles[0] ?? '', equip: e.equipment ?? '' }))),
);

console.log(`Pronto: ${validos.length} exercícios.`);
