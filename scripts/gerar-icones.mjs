// Gera os PNGs do app a partir de public/icone.svg: npm run icones
import { readFileSync } from 'node:fs';
import sharp from 'sharp';

const svg = readFileSync('public/icone.svg', 'utf8');
// Versão "mascarável": fundo até a borda e desenho menor, porque o Android recorta em círculo.
const mascara = svg
  .replace(/<rect x="2" y="2".*\n/, '')
  .replace('rx="56"', '')
  .replace('id="desenho" transform="', 'transform="translate(33 33) scale(.742) ');
const gerar = (texto, lado, nome) => sharp(Buffer.from(texto), { density: 300 }).resize(lado, lado).png().toFile(`public/${nome}`);
await Promise.all([gerar(svg, 192, 'icone-192.png'), gerar(svg, 512, 'icone-512.png'), gerar(mascara, 512, 'icone-mascara.png')]);
