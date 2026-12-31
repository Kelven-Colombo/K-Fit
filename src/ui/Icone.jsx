const D = {
  treino: 'M3 10v4M6 7v10M18 7v10M21 10v4M6 12h12',
  historico: 'M4 19V5M4 19h16M8 15l4-5 3 3 5-6',
  regras: 'M7 4h10a2 2 0 0 1 2 2v14l-3-2-2 2-2-2-2 2-2-2-3 2V6a2 2 0 0 1 2-2zM9 9h6M9 13h4',
  ajustes: 'M4 7h9M17 7h3M4 17h3M11 17h9M15 5v4M9 15v4',
  voltar: 'M15 5l-7 7 7 7', seguir: 'M9 5l7 7-7 7', certo: 'M5 13l4 4L19 7', fechar: 'M6 6l12 12M18 6L6 18',
  menos: 'M6 12h12', mais: 'M6 12h12M12 6v12', subir: 'M12 19V5M6 11l6-6 6 6', buscar: 'M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM16 16l4 4',
  video: 'M4 6h16v12H4zM10 9.5v5l4.5-2.5z', trocar: 'M4 8h14l-3-3M20 16H6l3 3',
};
export default function Icone({ nome, t = 24 }) {
  return (
    <svg width={t} height={t} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <path d={D[nome]} />
    </svg>
  );
}
