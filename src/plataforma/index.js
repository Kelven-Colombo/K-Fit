// Tudo o que depende do aparelho passa por aqui. Para virar app nativo (Capacitor),
// basta trocar estas funções: o resto do app não sabe onde está rodando.

export const vibrar = (padrao) => navigator.vibrate?.(padrao);

export const visivel = () => document.visibilityState === 'visible';

export async function pedirNotificacao() {
  if (!('Notification' in window)) return 'indisponivel';
  return (await Notification.requestPermission()) === 'granted' ? 'ok' : 'negada';
}

export async function notificar(titulo, corpo, padrao) {
  if (!('Notification' in window) || Notification.permission !== 'granted') return;
  try {
    const registro = await navigator.serviceWorker?.getRegistration();
    await registro?.showNotification(titulo, { body: corpo, vibrate: padrao, tag: 'descanso', renotify: true, icon: 'icone-192.png' });
  } catch (e) {
    console.warn('Notificação não saiu:', e);
  }
}

// Mantém a tela acesa até a função devolvida ser chamada.
export function manterTelaLigada() {
  if (!navigator.wakeLock) return () => {};
  let trava;
  let vivo = true;
  const pedir = async () => {
    if (!visivel()) return;
    try {
      const nova = await navigator.wakeLock.request('screen');
      if (vivo) trava = nova;
      else nova.release();
    } catch {
      /* bateria fraca: segue sem */
    }
  };
  pedir();
  document.addEventListener('visibilitychange', pedir);
  return () => {
    vivo = false;
    document.removeEventListener('visibilitychange', pedir);
    trava?.release();
  };
}

export function salvarArquivo(nome, texto) {
  const url = URL.createObjectURL(new Blob([texto], { type: 'application/json' }));
  const a = document.createElement('a');
  a.href = url;
  a.download = nome;
  a.click();
  setTimeout(() => URL.revokeObjectURL(url), 10000);
}
