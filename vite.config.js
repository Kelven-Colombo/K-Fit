import { existsSync, readFileSync } from 'node:fs';
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import { VitePWA } from 'vite-plugin-pwa';
import { validarPlano } from './src/dominio/validarPlano.js';

const lerJson = (arquivo) => JSON.parse(readFileSync(new URL(arquivo, import.meta.url), 'utf8'));

export default defineConfig(() => {
  const bancos = validarPlano(lerJson('plano.json'), (id) => existsSync(new URL(`public/banco/${id}/0.webp`, import.meta.url)));
  return {
    base: './', // funciona em qualquer endereço ou subpasta
    define: { __VERSAO__: JSON.stringify(lerJson('package.json').version) },
    test: { include: ['testes/**/*.test.js'] },
    plugins: [
      react(),
      VitePWA({
        registerType: 'prompt',
        includeAssets: [],
        manifest: {
          id: './',
          name: 'K-Fit',
          short_name: 'K-Fit',
          description: 'Meu treino A/B, com carga, descanso e histórico.',
          lang: 'pt-BR',
          start_url: './',
          scope: './',
          display: 'standalone',
          orientation: 'portrait',
          background_color: '#0a101d',
          theme_color: '#0a101d',
          icons: [
            { src: 'icone-192.png', sizes: '192x192', type: 'image/png' },
            { src: 'icone-512.png', sizes: '512x512', type: 'image/png' },
            { src: 'icone-mascara.png', sizes: '512x512', type: 'image/png', purpose: 'maskable' },
          ],
        },
        workbox: {
          clientsClaim: true,
          // Guarda na instalação: o app e as imagens dos exercícios do plano.
          globPatterns: ['**/*.{js,css,html,svg,png}', ...bancos.map((b) => `banco/${b}/*.webp`)],
          // O resto do banco é guardado conforme aparece na busca.
          runtimeCaching: [
            {
              urlPattern: ({ url }) => url.pathname.includes('/banco/'),
              handler: 'CacheFirst',
              options: { cacheName: 'kfit-banco', cacheableResponse: { statuses: [200] } },
            },
          ],
        },
      }),
    ],
  };
});
