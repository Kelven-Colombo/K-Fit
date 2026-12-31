# K-Fit nativo: plano

Decidido com o dono em 31/12/2026: o K-Fit será um app **só Android**, em Kotlin. A versão web (React) está pronta,
testada e guardada na branch `web`. Ela é a referência de comportamento e de visual; não será publicada.

**Situação:** app feito e conferido no emulador (Android 17), incluindo o descanso com a tela apagada.
Falta o teste no celular do dono. O código web saiu da `main` e continua na branch `web`, onde estão os caminhos `src/` e `public/` citados abaixo.

## Decisões
- Kotlin + Jetpack Compose, Room no histórico, DataStore nos ajustes. Sem WebView nem Capacitor.
- `dominio` em Kotlin puro (módulo sem Android), como hoje em `src/dominio`.
- Uso pessoal, instalado por APK. Sem login, servidor ou Firebase (e nada em comum com o MC-Hub).
- `applicationId`: `com.kelven.kfit`, escolhido pelo dono. Não pode mudar depois do primeiro uso.
- Chave de assinatura: a `debug.keystore` do PC, como no Arpeggi. O dono guarda uma cópia fora do PC. Nunca vai para o git.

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

## O que ficou diferente da web
- A notificação do descanso vem ligada; negar a permissão desliga. A vibração não depende dela.
- A tela pode apagar durante o treino: o alarme avisa do mesmo jeito.
- As fotos vão todas no APK, então saiu a opção "Animações sem internet".
- O histórico também entra no backup automático do Android, se ele estiver ligado no celular.

## Versão 1.1: para mais gente usar
Pedido do dono, para a mãe e outras pessoas usarem. As fotos do banco nem sempre são do aparelho certo (só há leg press 45°, por exemplo).
- Cada pessoa começa do zero; quem já tinha dados fica com o A/B.
- Nomes brasileiros numa lista própria (`exercicios.json`, 151 itens, 16 sem foto por não haver uma certa).
- Foto ou vídeo próprio e link por exercício. Busca no YouTube e no TikTok.
- Busca no TikTok: tenta o app pelo endereço normal, depois por um interno sem documentação (`snssdk1233://search`), e por fim o
  navegador. Abriu certo no celular do dono em 31/12/2026.
- Versão 1.2: telas mais compactas, "Primeira semana" só nos Ajustes e duas fotos por exercício (início e fim).
- Compartilhar treino em arquivo e pedido pronto para qualquer IA. Sem servidor: a pessoa copia e cola.
- Regras editáveis e perguntas opcionais. Recomendação nunca troca uma regra escrita pela pessoa sem ela marcar.
- Vídeo encolhido para 540p, 15 s, sem som (uns 3 MB). Se o celular não converter, corta sem converter (até 40 MB).
- O mesmo exercício em dois treinos divide o histórico.

## Ordem
1. Projeto, tema, ícone e CI (testes + APK).
2. Domínio com testes.
3. Banco de dados, treino em andamento e backup.
4. Telas: início, treino, exercício, busca, histórico, regras, ajustes, fim.
5. Descanso com alarme e notificação. **Falta testar no celular com a tela apagada.**
6. Tirar o código web da `main` e atualizar `README.md` e `CLAUDE.md`.
