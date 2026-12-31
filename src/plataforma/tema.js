// Tema claro / escuro / do sistema, igual aos outros apps da família (classe "dark" no <html>).
const CHAVE = 'kfit-tema';
export const MODOS = ['escuro', 'claro', 'sistema'];
const media = matchMedia('(prefers-color-scheme: dark)');

export function lerTema() {
  const salvo = localStorage.getItem(CHAVE);
  return MODOS.includes(salvo) ? salvo : 'escuro';
}
function aplicar(modo) {
  const escuro = modo === 'escuro' || (modo === 'sistema' && media.matches);
  document.documentElement.classList.toggle('dark', escuro);
  const cor = getComputedStyle(document.documentElement).getPropertyValue('--fundo').trim();
  if (cor) document.querySelector('meta[name="theme-color"]').content = cor;
}
export function mudarTema(modo) {
  localStorage.setItem(CHAVE, modo);
  aplicar(modo);
}
export function iniciarTema() {
  aplicar(lerTema());
  media.addEventListener('change', () => aplicar(lerTema()));
}
