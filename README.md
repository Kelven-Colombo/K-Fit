# K-Fit

App Android de musculação para uso pessoal e da família: monta e compartilha treinos, guarda carga e repetições por
série, vibra no fim do descanso com a tela apagada, sugere quando subir o peso e mostra o histórico em gráfico.
Funciona sem internet e sem conta.

Kotlin + Jetpack Compose, Android 8 ou mais novo. A versão web (React), de onde este app veio, está
guardada na branch `web` e não é mais mantida.

## Rodar no computador

Abra a pasta no Android Studio e aperte Run, ou use o terminal (precisa do Java que vem com o Android Studio):

| Comando | O que faz |
|---|---|
| `.\gradlew :dominio:test :app:testDebugUnitTest` | testes das regras e do estado do app |
| `.\gradlew :app:lintDebug` | confere o código |
| `.\gradlew :app:assembleRelease` | APK final em `app/build/outputs/apk/release/app-release.apk` |

O GitHub roda testes, lint e APK a cada envio para a `main`.

## Instalar e atualizar no celular

1. Aumente `versionCode` e `versionName` em `app/build.gradle.kts` e gere o APK final.
2. Passe o arquivo para o celular e abra. Ele atualiza por cima, sem perder o histórico.
3. Para os outros: publique no GitHub, em Releases, com o APK do PC renomeado para `k-fit.apk` e a tag da versão (`v1.2`).

**Link para mandar às pessoas** (sempre baixa a versão mais nova):
https://github.com/Kelven-Colombo/K-Fit/releases/latest/download/k-fit.apk

**A chave de assinatura** é `C:\Users\<você>\.android\debug.keystore`, criada pelo Android Studio (a mesma do Arpeggi).
Só um APK assinado com ela atualiza o app instalado. Guarde uma cópia fora do PC, nunca neste repositório.
O APK gerado pelo GitHub usa outra chave: serve só para conferir.

**Backup:** Ajustes, Exportar backup. Leva tudo: histórico, treinos, regras, fotos e vídeos (com mídia própria, sai em ZIP).
Os arquivos antigos (`app: "treino"`) também entram. O backup automático do Android não leva fotos e vídeos, pelo tamanho.

## Treinos

Cada pessoa começa do zero: monta escolhendo da lista, com uma IA, ou importa o arquivo de alguém. Quem já usava a 1.0
fica com o A/B. Tudo se muda no app, em Ajustes, Meus treinos (até 7 treinos).

- **Imagem do exercício:** vídeo do aparelho da academia (até 15 s, sem som), duas fotos que se alternam (início e fim), ou as fotos do app.
- **Ver vídeo:** abre o link guardado; sem link, procura no YouTube ou no TikTok.
- **Compartilhar:** gera um arquivo com exercícios, fotos, vídeos e links. Histórico, cargas, regras e respostas não vão.
- **IA:** o app monta o pedido, a pessoa cola na IA que usa e traz a resposta. O app não se conecta a nenhuma.
- **Regras:** editáveis. As perguntas são opcionais e geram recomendações gerais, que não substituem médico nem professor.

### Os dois arquivos de exercícios

`app/src/main/assets/exercicios.json` é a lista para escolher, com nomes daqui do Brasil. `plano.json` é o A/B que vem no
app; mudar nele só vale para quem começar por ele depois. Os testes dizem qual item está errado.

| Campo do plano | Para que serve |
|---|---|
| `id` | apelido único; liga o exercício ao histórico |
| `nome`, `dica`, `tambem` | textos da tela |
| `series`, `reps: [mín, máx]` | a faixa; números iguais = repetição fixa |
| `tipo: "tempo"`, `segundos: [mín, máx]` | exercícios por tempo |
| `cadaLado` | mostra "cada lado" |
| `passo` | quanto os botões − e + mudam a carga |
| `banco` | pasta das fotos em `assets/banco` |
| `link` | vídeo fixo |
| `alternativas` | outras opções no mesmo lugar do treino |

## Pastas

```
dominio/                 regras do treino em Kotlin puro, com testes
app/src/main/assets/     plano.json, exercicios.json, banco.json e fotos (Free Exercise DB, domínio público)
app/src/main/java/com/kelven/kfit/
  dados/                 estado do app, banco (Room), ajustes (DataStore), importar e exportar
  plataforma/            alarme do descanso, vibração, notificação, permissão, fotos e vídeos
  ui/                    tema, ícones e componentes
  telas/                 uma tela por arquivo
app/schemas/             formato do banco, por versão
docs/                    plano e decisões da migração, desenho do ícone
```

Os scripts que baixaram as fotos e geraram o ícone estão na branch `web`, em `scripts/`.
