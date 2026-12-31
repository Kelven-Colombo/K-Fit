# K-Fit

App Android de musculação para uso pessoal e da família (Kotlin + Compose). Textos, código e conversa em pt-BR.
**O que faz, comandos, instalação, campos do plano e pastas:** `README.md`. **Decisões da migração:** `docs/PLANO-ANDROID.md`.
A branch `web` guarda a versão React, referência de comportamento. Não mexer nela.

## Arquitetura

As dependências só andam nesta direção: `telas` → `ui` → `dados` → `:dominio`.

- `:dominio` é Kotlin puro, sem Android. Regra nova de treino entra aqui, com teste.
- `dados/Loja.kt` é o estado único. Mudar estado só pelas funções dela; tela não grava direto.
- `dados/Banco.kt` é o único que conhece o Room. Mudou o formato: subir a versão, escrever a migração e guardar o
  esquema novo de `app/schemas`. Nunca usar migração destrutiva.
- O plano, as regras e as respostas da pessoa são **estado**, no banco. `plano.json` é só o modelo A/B: mudar nele não muda quem já usa.
- `dados/Trocas.kt` importa e exporta backup e treino. Arquivo de fora é desconfiado: tudo passa por `lerImportado`.
- `plataforma/` isola alarme, vibração, notificação, permissão e mídia. Foto e vídeo próprios ficam em `files/midia`.
- O descanso é alarme exato do sistema: vibra com a tela apagada ou o app fechado. Não trocar por contador do app.

## Visual

Padrão da família, com cor por treino (letras A a G; A azul, B roxo). Cor solta só em `ui/Tema.kt`. Verde, amarelo e vermelho são só de situação.
Botões grandes e ação principal embaixo: o uso é com uma mão, na academia. Conferir também em 320 dp com letra a 130%.

## Cuidados

- **Não perder o histórico do usuário.** Não mudar `applicationId` (`com.kelven.kfit`), o nome do banco nem a chave de
  assinatura. O backup antigo (`app: "treino"`) continua aceito.
- O `id` de um exercício (`plano.json`, `exercicios.json`) liga ao histórico. Não renomear.
- Treino compartilhado nunca leva histórico, cargas, regras nem respostas.
- As frases de `regras` em `plano.json` são orientações de saúde escolhidas pelo dono: não alterar sem ele pedir.
- Antes de enviar: `.\gradlew :dominio:test :app:testDebugUnitTest :app:lintDebug :app:assembleRelease`.
  A versão final passa pelo R8: mexeu em serialização, Room ou rotas, abrir o APK final e conferir. Enum usado em rota precisa de `@Keep`.
