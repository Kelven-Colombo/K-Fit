import { useId } from 'react';

// Anilha na cor da área do treino. O anel de fora é o progresso.
export default function Anilha({ letra, parte = 0, girar }) {
  const id = useId();
  return (
    <svg className="anilha" viewBox="-110 -110 220 220" data-girar={girar || undefined} aria-hidden="true">
      <linearGradient id={`${id}cor`} x1="0" y1="0" x2="1" y2="1">
        <stop offset="0" className="an-cor-1" />
        <stop offset="1" className="an-cor-2" />
      </linearGradient>
      <circle r="105" className="an-trilho" />
      {parte > 0 && <circle r="105" className="an-parte" pathLength="1" strokeDasharray={`${parte} 1`} transform="rotate(-90)" />}
      <g className="an-disco">
        <circle r="98" fill={`url(#${id}cor)`} />
        <circle r="97" className="an-luz" />
        <circle r="91" className="an-sulco" />
        <circle r="61" className="an-fundo" />
        <path id={id} d="M0 70 A70 70 0 1 1 0.1 70" fill="none" />
        <text className="an-gravado"><textPath href={`#${id}`} textLength="432">{`TREINO ${letra}  •  `.repeat(4)}</textPath></text>
      </g>
      <text className="an-letra" y="31" textAnchor="middle">{letra}</text>
    </svg>
  );
}
