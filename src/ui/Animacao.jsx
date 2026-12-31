import { useState } from 'react';
import Icone from './Icone.jsx';
import { urlImagem } from '../dados/imagens.js';

export const linkVideo = (nome) => `https://www.youtube.com/results?search_query=${encodeURIComponent(`${nome} execução correta`)}`;

export function BotaoVideo({ nome, className = 'botao fraco' }) {
  return <a className={className} href={linkVideo(nome)} target="_blank" rel="noreferrer"><Icone nome="video" />Ver vídeo</a>;
}

// Alterna as duas fotos do exercício a cada segundo.
export default function Animacao({ banco, nome, mini, preguica }) {
  const [falha, setFalha] = useState(null);
  if (!banco) return <div className="anim anim-vazia" data-mini={mini || undefined}><Icone nome="video" t={mini ? 26 : 40} /></div>;
  if (falha === banco) return <div className="anim anim-vazia" data-mini={mini || undefined}>{mini ? <Icone nome="fechar" /> : 'Imagem indisponível sem internet'}</div>;
  return (
    <div className="anim" data-mini={mini || undefined} role="img" aria-label={`Movimento: ${nome}`}>
      {[0, 1].map((n) => (
        <img key={banco + n} src={urlImagem(banco, n)} alt="" loading={preguica ? 'lazy' : 'eager'} decoding="async" draggable="false" onError={() => setFalha(banco)} />
      ))}
    </div>
  );
}
