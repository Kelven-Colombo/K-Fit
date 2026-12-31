# K-Fit

> **Em migração para Android nativo (Kotlin + Compose).** Leia `docs/PLANO-ANDROID.md` antes de tudo.
> O texto abaixo descreve a versão web, que é a referência.

PWA de treino A/B para uso pessoal no Android (React + Vite, JavaScript). Textos, código e conversa em pt-BR.
**O que faz, comandos, campos do plano e pastas:** `README.md`.

## Arquitetura

As dependências só andam nesta direção: `telas` → `ui` → `dados` → `dominio`.

- `dominio/` não importa React, navegador nem banco. Regra nova de treino entra aqui, com teste.
- `dados/loja.js` é o estado único. Mudar estado só pelas funções de `dados/`; tela não grava direto.
- `dados/db.js` é o único que conhece o IndexedDB. Mudou o formato: subir a versão em `openDB` e migrar.
- `plataforma/` isola o aparelho. Se virar app nativo (Capacitor), troca-se só esta pasta.
- Navegação por hash (`ui/rota.js`), para o voltar do Android funcionar e o app rodar em qualquer subpasta.

## Visual

Padrão da família (mesma paleta de `web/src/theme.css` do Downme), com cor por área como no FotoPrint:
A azul, B roxo. Cor solta só em `estilo/tema.css`. Verde, amarelo e vermelho são só de situação.
Botões grandes e ação principal embaixo: o uso é com uma mão, na academia.

## Cuidados

- **Não perder o histórico do usuário.** Os dados ficam no celular, presos ao endereço do site: não mudar o nome do
  banco (`kfit`), o nome do repositório nem o domínio sem plano de migração. O backup antigo (`app: "treino"`) continua aceito.
- `kelven-colombo.github.io` é dividido com outros projetos: chaves e caches sempre com prefixo `kfit`.
- O `id` de um exercício em `plano.json` liga ao histórico. Não renomear.
- As frases de `regras` em `plano.json` são orientações de saúde escolhidas pelo dono: não alterar sem ele pedir.
- Antes de enviar: `npm run lint`, `npm test` e `npm run build`.
