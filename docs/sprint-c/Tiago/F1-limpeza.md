# F1 — Limpeza do Bloco D e da origem

**Cards:** #86, #88 · **Responsável:** Tiago  
**Contrato:** [F1 e A.13](../../PLANO-V1-BLING.md#exercício-f1--limpeza-do-bloco-d-e-da-origem)  
**Entrega para:** todo o front (menos arquivos mortos) e João (F9 ocupa o lugar de Divergências no menu)

Remover código também é refatoração. Com o Bling como fonte única, as telas de divergência, importação e integração morrem, e a movimentação perde o conceito de origem e de estorno.

## Posso começar quando

Alexandre anunciar a [base comum](../Alexandre/00-base-comum.md): a branch parte desse hash. A remoção não depende do mock novo nem do Spring; só o teste automatizado depende do [Playwright de Mauro](../Mauro/F0-playwright.md).

## Posso concluir quando

As quatro páginas e as duas entidades saíram, origem e estorno saíram das movimentações, `npm run lint` e `npm run build` passam e `e2e/menu.spec.js` passa.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. O agente está em modo professor ([frontend/CLAUDE.md](../../../frontend/CLAUDE.md)): ele dá enunciado, dica e correção, não a solução.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md, frontend/CLAUDE.md e docs/sprint-c/Tiago/F1-limpeza.md. Vou fazer o exercício F1."* |
| Enunciado guiado | *"Enunciado do exercício F1."* |
| Enunciado de um passo | *"Enunciado guiado do passo 2 do F1."* |
| Dica | *"Dica para achar sobras do passo 3 do F1, sem mostrar a resposta."* |
| Travei | *"Travei no passo 1 do F1. O build deu este erro: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício F1."* |

## Arquivos

Base: `frontend/src/`.

| Ação | Arquivo |
|---|---|
| Deletar | `pages/divergencias/`, `pages/resolver-divergencia/`, `pages/importar-produtos/`, `pages/integracao-bling/` |
| Deletar | `entities/divergencia/`, `entities/integracao/` |
| Deletar | `entities/movimentacao/ui/SeloOrigem.jsx` |
| Modificar | `app/router/router.jsx` (rotas e imports das páginas apagadas) |
| Modificar | `shared/config/rotas.js` (`divergencias`, `divergencia`, `importar`, `integracao`) |
| Modificar | `widgets/cabecalho/config/itensMenu.js` (três itens) |
| Modificar | `entities/movimentacao/config/motivos.js` (`ROTULOS_ORIGEM` e `ESTORNO`), `entities/movimentacao/lib/frases.js` (caso de estorno), `entities/movimentacao/index.js` |
| Modificar | `widgets/ultimas-movimentacoes/ui/UltimasMovimentacoes.jsx` (coluna "Origem") |
| Criar | `frontend/e2e/menu.spec.js` |

## Regras

**R1. Apagar, não esconder.** Nada de código comentado ou páginas escondidas por flag. O Git guarda a versão antiga.

**R2. API pública limpa.** Ao apagar um arquivo, tire também o export do `index.js` do slice.

**R3. Rota antiga cai em "Página não encontrada".** `/divergencias` passa a mostrar a página de rota inexistente.

**R4. Teste manual não fecha o aceite.** Lint, build e o navegador permitem revisar e fazer merge da limpeza; o aceite de F1 só fecha com `e2e/menu.spec.js`.

## Passo a passo

**1. Páginas, entidades, rotas e menu (R1, R2).** Apague e ajuste os arquivos. Confira: o build passa; um import esquecido aparece como erro de módulo não encontrado.

```json
npm run build
```

**2. Origem e estorno (R2).** Tire a coluna "Origem", o `SeloOrigem`, `ROTULOS_ORIGEM`, o rótulo `ESTORNO` e o caso de estorno nas frases. Pense: por que apagar o export do `index.js` importa tanto quanto apagar o arquivo?

```json
npm run lint
```

**3. Procurar sobras.** Confira: nenhuma ocorrência em código vivo.

```json
git grep -n -i -E "divergencia|integracao|importar|SeloOrigem|ESTORNO|ROTULOS_ORIGEM" -- frontend/src
```

**4. Conferir como Márcia (R3).**

```json
{ "menu": "sem Divergências, Integração com o Bling e Importar produtos", "url": "/divergencias", "tela": "Página não encontrada" }
```

**5. Teste `e2e/menu.spec.js` (R4).** Quando o Playwright de F0 estiver configurado:

| Cenário | Confira |
|---|---|
| Márcia abre o menu | Sem Divergências, Integração e Importar |
| Abrir `/divergencias` | "Página não encontrada" |

```json
npm run e2e
```

## Alternativa simples

Apague. Não deixe páginas escondidas nem código comentado.
