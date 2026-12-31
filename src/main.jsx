import './estilo/index.css';
import { createRoot } from 'react-dom/client';
import { registerSW } from 'virtual:pwa-register';
import App from './App.jsx';
import { iniciar } from './dados/iniciar.js';
import { recado } from './dados/loja.js';
import { iniciarTema } from './plataforma/tema.js';

iniciarTema();
createRoot(document.getElementById('root')).render(<App />);
iniciar();

// Versão nova só entra quando você tocar: nunca recarrega no meio do treino.
const atualizar = registerSW({
  onNeedRefresh: () => recado('Tem uma versão nova do K-Fit.', { rotulo: 'Atualizar', fazer: () => atualizar(true) }),
});
