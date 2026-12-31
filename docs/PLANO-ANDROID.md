# K-Fit nativo: plano

Decidido com o dono em 31/12/2026: o K-Fit será um app **só Android**, em Kotlin. A versão web (React) está pronta,
testada e guardada na branch `web`. Ela é a referência de comportamento e de visual; não será publicada.

**Situação:** nada do Android foi escrito ainda. O código em `src/` é o da web e sai da `main` quando tudo for portado.

## Decisões
- Kotlin + Jetpack Compose, Room no histórico, DataStore nos ajustes. Sem WebView nem Capacitor.
- `dominio` em Kotlin puro (módulo sem Android), como hoje em `src/dominio`.
- Uso pessoal, instalado por APK. Sem login, servidor ou Firebase (e nada em comum com o MC-Hub).
- `applicationId` não pode mudar depois do primeiro uso. Confirmar com o dono antes de criar.
- Chave de assinatura: o dono guarda uma cópia fora do PC. Nunca vai para o git.
- Antes de criar o projeto, olhar o Arppegi no PC do dono (app Android dele) e seguir o que servir de padrão.

## O que se aproveita
| Da web | No Android |
|---|---|
| `plano.json` | asset, mesmo formato; validar em teste (`validarPlano.js`) |
| `public/banco/` (23 MB) e `src/dominio/banco.json` | assets |
| `src/dominio/*.js` e `testes/` | portar regra por regra, com os mesmos casos de teste |
| `src/dominio/busca.js` | glossário português-inglês da busca |
| `src/dominio/backup.js` | mesmo JSON: importar `app: "kfit"` e `"treino"` |
| `src/estilo/tema.css` | cores claro/escuro e cor por área (A azul, B roxo) |
| `public/icone.svg` | ícone adaptativo |

## Comportamentos fáceis de esquecer
- Próximo treino = o seguinte ao último **concluído**. Concluir incompleto conta; sem nenhuma série, não conclui.
- "Sobe o peso": todas as séries da última sessão feitas e no máximo da faixa. O próximo começa no mínimo de reps.
  Em exercício de tempo, olha os segundos e o texto é "aumenta o tempo".
- Mudar a carga vale para as próximas séries ainda não feitas.
- Alternativas (leg press ou agachamento guiado) têm `id` e histórico próprios.
- Treino em andamento sobrevive a fechar o app. Esquecido por mais de 3 h: termina no horário da última série.
- Primeira semana: até 2 séries; vale para o treino que começar com ela ligada.
- Animação: "É esse", "Não é esse" (busca) ou "Sem animação" (só "Ver vídeo"). Sem confirmação, selo "conferir".
  Dá para conferir pela tela inicial, sem começar o treino.
- Elevação lateral: as fotos são com halteres, e a tela avisa.

## O que melhora no nativo
- Descanso (90 s, até 120 s): alarme exato do Android, que vibra com a tela apagada, e notificação com contagem.
  Conferir na documentação atual as permissões de alarme exato e de notificação para a versão do Android do celular.

## Ordem
1. Projeto, tema, ícone e CI (testes + APK).
2. Domínio com testes.
3. Banco de dados, treino em andamento e backup.
4. Telas: início, treino, exercício, busca, histórico, regras, ajustes, fim.
5. Descanso com alarme e notificação. **Testar no celular com a tela apagada.**
6. Tirar o código web da `main` e atualizar `README.md` e `CLAUDE.md`.
