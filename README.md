# K-Fit

Treino A/B no celular: carga e repetições por série, descanso com vibração, progressão, histórico
com gráfico e animação de cada exercício. Instala no Android pelo Chrome e funciona sem internet.

**Abrir:** https://kelven-colombo.github.io/K-Fit/

## Instalar no Android

1. Abra o endereço acima no **Chrome**.
2. Menu ⋮ > **Adicionar à tela inicial** > **Instalar**.
3. Abra pelo ícone uma vez com internet. Depois disso funciona offline.

Os registros ficam só no celular. Antes de trocar de aparelho ou limpar os dados do Chrome,
use **Ajustes > Exportar backup**.

## Rodar no computador

Precisa do Node 22.12 ou mais novo.

```
npm install
npm run dev        # http://localhost:5173
```

| Comando | O que faz |
|---|---|
| `npm test` | testes das regras (sequência, progressão, plano, backup, busca) |
| `npm run lint` | confere o código |
| `npm run build` e `npm run preview` | versão final, com o modo offline |
| `npm run icones` | gera os PNGs a partir de `public/icone.svg` |
| `npm run banco` | baixa de novo o banco de exercícios |

## Publicar

Todo envio para a `main` roda lint, testes e build. Se passar, publica sozinho no GitHub Pages
(`.github/workflows/publicar.yml`). O app avisa quando há versão nova e só atualiza quando você toca.

## Mudar o plano

Edite o `plano.json` (dá para fazer pelo site do GitHub, até no celular). Se algo estiver errado,
a publicação para, diz qual exercício corrigir, e a versão no ar continua a anterior.

| Campo | Para que serve |
|---|---|
| `id` | apelido único; liga o exercício ao histórico |
| `nome`, `dica`, `tambem` | textos da tela |
| `series`, `reps: [mín, máx]` | a faixa; números iguais = repetição fixa |
| `tipo: "tempo"`, `segundos: [mín, máx]` | exercícios por tempo |
| `cadaLado` | mostra "cada lado" |
| `passo` | quanto os botões − e + mudam a carga |
| `banco` | pasta das fotos em `public/banco`; sem ela, só "Ver vídeo" |
| `alternativas` | outras opções no mesmo lugar do treino |

Trocou um exercício por outro? **Mude também o `id`**, senão os históricos se misturam.
Para corrigir nome, séries ou dica, mantenha o `id`.

## Pastas

```
plano.json          treinos, exercícios e regras
public/banco/       fotos (Free Exercise DB, domínio público)
src/dominio/        regras do treino: funções puras, testadas
src/dados/          estado do app, IndexedDB, imagens offline
src/plataforma/     o que depende do aparelho: vibração, tela ligada, notificação, tema
src/ui/             componentes e navegação
src/telas/          uma tela por arquivo
src/estilo/         tema.css (cores) e o resto do visual
testes/             testes de src/dominio
```
