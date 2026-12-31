import { useState } from 'react';
import { dataCurta, num } from '../dominio/formato.js';

const L = 360, A = 210, ESQ = 40, DIR = 46, TOPO = 20, BASE = 30;

function marcas(min, max) {
  if (min === max) { min -= 5; max += 5; }
  min = Math.max(0, min);
  const bruto = (max - min) / 3;
  const pot = 10 ** Math.floor(Math.log10(bruto));
  const passo = [1, 2, 2.5, 5, 10].map((m) => m * pot).find((p) => p >= bruto);
  const ini = Math.floor(min / passo) * passo;
  const r = [];
  for (let v = ini; v < max + passo * 0.999; v += passo) r.push(Math.round(v * 100) / 100);
  return r;
}

// pontos: [{ x: ms, y: carga }], em ordem de data
export default function Grafico({ pontos, unidade }) {
  const [sel, setSel] = useState(null);
  const ys = marcas(Math.min(...pontos.map((p) => p.y)), Math.max(...pontos.map((p) => p.y)));
  const [x0, x1] = [pontos[0].x, pontos.at(-1).x];
  const px = (x) => (x1 === x0 ? (ESQ + L - DIR) / 2 : ESQ + 8 + ((x - x0) / (x1 - x0)) * (L - DIR - ESQ - 8));
  const py = (y) => A - BASE - ((y - ys[0]) / (ys.at(-1) - ys[0])) * (A - BASE - TOPO);
  const linha = pontos.map((p, i) => `${i ? 'L' : 'M'}${px(p.x).toFixed(1)} ${py(p.y).toFixed(1)}`).join('');
  const fim = pontos.at(-1);
  const p = sel == null ? null : pontos[sel];

  const achar = (e) => {
    const r = e.currentTarget.getBoundingClientRect();
    const x = ((e.clientX - r.left) / r.width) * L;
    setSel(pontos.reduce((m, q, i) => (Math.abs(px(q.x) - x) < Math.abs(px(pontos[m].x) - x) ? i : m), 0));
  };
  const teclar = (e) => {
    const d = { ArrowLeft: -1, ArrowRight: 1 }[e.key];
    if (d) setSel((s) => Math.min(pontos.length - 1, Math.max(0, (s ?? pontos.length - 1) + (s == null ? 0 : d))));
  };
  return (
    <div className="grafico">
      <svg viewBox={`0 0 ${L} ${A}`} tabIndex={0} role="img" aria-label={`Carga por treino, de ${num(pontos[0].y)} a ${num(fim.y)} ${unidade}. Valores na lista abaixo.`}
        onPointerDown={achar} onPointerMove={achar} onPointerLeave={(e) => e.pointerType === 'mouse' && setSel(null)} onKeyDown={teclar} onBlur={() => setSel(null)}>
        {ys.map((y) => (
          <g key={y}>
            <line x1={ESQ} x2={L - DIR + 8} y1={py(y)} y2={py(y)} className="gr-grade" />
            <text x={ESQ - 8} y={py(y) + 4} textAnchor="end">{num(y)}</text>
          </g>
        ))}
        {pontos.length > 1 && <path d={`${linha}L${px(x1)} ${A - BASE}L${px(x0)} ${A - BASE}Z`} className="gr-area" />}
        <path d={linha} className="gr-linha" pathLength="1" />
        {p && <line x1={px(p.x)} x2={px(p.x)} y1={TOPO - 8} y2={A - BASE} className="gr-mira" />}
        <circle cx={px(fim.x)} cy={py(fim.y)} r="5" className="gr-ponto" />
        {p && <circle cx={px(p.x)} cy={py(p.y)} r="6" className="gr-ponto" />}
        {!p && <text x={px(fim.x) + 10} y={py(fim.y) + 5} className="gr-fim">{num(fim.y)}</text>}
        <text x={px(x0)} y={A - 8} textAnchor={x0 === x1 ? 'middle' : 'start'}>{dataCurta(x0)}</text>
        {x1 !== x0 && dataCurta(x1) !== dataCurta(x0) && <text x={px(x1)} y={A - 8} textAnchor="end">{dataCurta(x1)}</text>}
      </svg>
      {p && (
        <div className="gr-dica" style={{ left: `${Math.min(80, Math.max(20, (px(p.x) / L) * 100))}%` }}>
          <b>{num(p.y)} {unidade}</b> {dataCurta(p.x)}
        </div>
      )}
    </div>
  );
}
