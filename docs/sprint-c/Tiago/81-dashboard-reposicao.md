# #81 — Reposição no Dashboard

**Cards:** #81, #86 · **Responsável:** Tiago (lista de reposição)  
**Contrato:** [F12, A.5 e B7](../../PLANO-V1-BLING.md#exercício-f12--dashboard)  
**Recebe de:** [João, integração da página](../Joao/81-dashboard-integracao.md), que entrega os itens de `listarAnaliseEstoque()`  
**Entrega para:** Mauro, que confere o caso de 11 unidades no [E2E do Dashboard](../Mauro/81-dashboard-e2e.md)

A reposição deixa de ser agrupada por fornecedor e vira uma lista única, do que falta mais para o que falta menos. O cálculo atual tem um erro: ignora o sinal do saldo e pede 10 unidades para a Broca 5 mm, quando o certo são 11.

## Posso começar quando

O mock responder `GET /analise-estoque` (fatia de análise do PR 2 de [F0](../Joao/F0-dados-api-mock.md)). O cálculo pode ser feito e conferido antes da integração de João.

## Posso concluir quando

A lista é única, ordenada pelo que falta, usa o saldo com sinal, não sugere reposição para quem já está no mínimo, e a Broca 5 mm aparece como negativa pedindo 11 unidades.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. O agente está em modo professor ([frontend/CLAUDE.md](../../../frontend/CLAUDE.md)): ele dá enunciado, dica e correção, não a solução.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md, frontend/CLAUDE.md e docs/sprint-c/Tiago/81-dashboard-reposicao.md. Vou fazer a reposição do Dashboard."* |
| Enunciado guiado | *"Enunciado da reposição do Dashboard (#81)."* |
| Enunciado de um passo | *"Enunciado guiado do passo 2 da reposição do Dashboard."* |
| Dica | *"Dica para corrigir o cálculo da falta no passo 1 da reposição, sem mostrar a resposta."* |
| Travei | *"Travei no passo 2 da reposição. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija a reposição do Dashboard."* |

## Arquivos

Base: `frontend/src/pages/dashboard/`.

| Ação | Arquivo |
|---|---|
| Modificar | `lib/indicadoresEstoque.js` (`calcularReposicao`) |
| Modificar | `ui/ListaReposicao.jsx` (lista única no lugar dos grupos) |
| Modificar | `ui/DashboardPage.jsx`, só no título e no uso da lista (combine com João) |

## Regras

**R1. Falta.** `falta = max(0, estoqueMinimoEfetivo − quantidade)`, com a quantidade **com sinal**. Hoje o código usa `Math.max(produto.quantidade, 0)`, e por isso dá 10 para a Broca 5 mm.

**R2. Só quem precisa.** No mínimo ou acima dele, o produto não entra.

**R3. Lista única.** Ordenada da maior para a menor falta. É a diferença em relação ao saldo registrado, não uma contagem da prateleira.

**R4. Negativo legível.** A Broca 5 mm mostra o selo "Negativo" (F2) e "Faltam 11 un. para atingir o mínimo", sem depender de cor.

**R5. Sem nova classificação.** A lista recebe os itens já classificados pelo back; não chame `calcularSituacao` de novo.

**R6. Opcional.** Agrupar por fornecedor só se sobrar tempo e se B7 entregar o fornecedor. É o primeiro corte combinado.

## Passo a passo

**1. Cálculo (R1, R2).**

```json
[ { "quantidade": -1, "estoqueMinimoEfetivo": 10, "falta": 11 },
  { "quantidade": 0, "estoqueMinimoEfetivo": 10, "falta": 10 },
  { "quantidade": 3, "estoqueMinimoEfetivo": 3, "falta": 0, "entra": false },
  { "quantidade": 15, "estoqueMinimoEfetivo": 5, "falta": 0, "entra": false } ]
```

**2. Lista única (R3).** Com o seed limpo:

```json
[ { "produto": "Porca Sextavada 1/4", "texto": "Faltam 150 un." },
  { "produto": "Parafuso Sextavado 1/4 x 2", "texto": "Faltam 100 un." },
  { "produto": "Broca Aço Rápido 5 mm", "selo": "Negativo", "texto": "Faltam 11 un. para atingir o mínimo" },
  { "produto": "Broca Aço Rápido 4 mm", "texto": "Faltam 10 un." },
  { "produto": "Broca Aço Rápido 6 mm", "texto": "Faltam 10 un." },
  { "produto": "Broca Aço Rápido 8 mm", "texto": "Faltam 9 un." },
  { "produto": "Broca Aço Rápido 3 mm", "texto": "Faltam 5 un." },
  { "produto": "Nível de Alumínio 60 cm", "texto": "Falta 1 un." } ]
```

A Fita Métrica (15 un., mínimo 5) não aparece.

**3. Negativo e título (R4).** Troque o título "Reposição por fornecedor" por um que descreva a lista única e mantenha a mensagem de vazio. Pense: a lista recebe itens já classificados pelo back; ela precisa chamar `calcularSituacao` de novo?

**4. Conferência.**

```json
npm run lint
npm run build
```

O E2E é de [Mauro](../Mauro/81-dashboard-e2e.md) e usa o caso de 11 unidades.

## Alternativa simples

Uma função pura de cálculo e um `filter` com `sort`. Não crie uma regra de classificação paralela à de A.5.
