# F4 — Início pela análise de estoque

**Cards:** #86, #88 · **Responsável:** ClauDiana  
**Contrato:** [F4 e A.5](../../PLANO-V1-BLING.md#exercício-f4--início-pela-análise-de-estoque)  
**Entrega para:** Mauro (I2 de `analise-estoque`) e Alexandre (UAT)

O painel de baixo estoque do Início deixa de calcular a criticidade no navegador: passa a mostrar os seis primeiros itens da análise, na ordem que o back devolve.

## Posso começar quando

[F2](F2-produto-bling.md) estiver na `development` e o mock responder `GET /analise-estoque` (fatia de análise do PR 2 de [F0](../Joao/F0-dados-api-mock.md)).

## Posso concluir quando

O painel mostra os seis primeiros da análise na ordem do back, a legenda descreve a regra real e `e2e/inicio.spec.js` passa.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. O agente está em modo professor ([frontend/CLAUDE.md](../../../frontend/CLAUDE.md)): ele dá enunciado, dica e correção, não a solução.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md, frontend/CLAUDE.md e docs/sprint-c/ClauDiana/F4-inicio.md. Vou fazer o exercício F4."* |
| Enunciado guiado | *"Enunciado do exercício F4."* |
| Enunciado de um passo | *"Enunciado guiado do passo 2 do F4."* |
| Dica | *"Dica para o passo 1 do F4, sem mostrar a resposta."* |
| Travei | *"Travei no passo 2 do F4. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício F4."* |

## Arquivos

Base: `frontend/`.

| Ação | Arquivo |
|---|---|
| Modificar | `src/widgets/painel-baixo-estoque/ui/PainelBaixoEstoque.jsx` |
| Criar | `e2e/inicio.spec.js` |
| Usar sem mudar | `listarAnaliseEstoque` (F0), `CardProdutoBaixo` e `SeloSituacao` da entidade produto |

## Regras

**R1. Fonte.** `listarAnaliseEstoque()` no lugar de `listarProdutos`.

**R2. Ordem do back.** Mostre os 6 primeiros como vieram; o painel não filtra nem ordena (sem `calcularSituacao` e `ordenarPorCriticidade` aqui).

**R3. Legenda.** "Igual ou abaixo da qtd. mínima" (hoje está "Abaixo da qtd. mínima").

**R4. Selo com texto.** Cada card mostra "Negativo", "Zerado" ou "Baixo" (F2).

## Passo a passo

**1. Fonte (R1).** Confira na aba Network: o Início chama `GET /api/analise-estoque`.

**2. Ordem (R2).** Pense: se o front reordenasse, o que aconteceria quando o back corrigisse a regra de A.5?

```json
[ { "posicao": 1, "produto": "Broca Aço Rápido 5 mm", "quantidade": -1, "selo": "Negativo" },
  { "posicao": 2, "produto": "Broca Aço Rápido 4 mm", "quantidade": 0, "selo": "Zerado" },
  { "posicao": 3, "produto": "Broca Aço Rápido 6 mm", "quantidade": 0, "selo": "Zerado" },
  { "posicao": 4, "produto": "Broca Aço Rápido 8 mm", "quantidade": 1, "selo": "Baixo" },
  { "posicao": 5, "produto": "Porca Sextavada 1/4", "quantidade": 50, "selo": "Baixo" },
  { "posicao": 6, "produto": "Broca Aço Rápido 3 mm", "quantidade": 5, "selo": "Baixo" } ]
```

Empates seguem o nome e depois o ID ([decisões de contrato](../README.md#decisões-de-contrato)): Broca 4 mm antes da 6 mm, e Broca 3 mm antes do Parafuso. A Broca 4 mm é zerada no depósito padrão; as 3 unidades do depósito 2 não contam.

**3. Legenda e selos (R3, R4).** Confira: o Nível (2 un., mínimo 3) é tratado como baixo; com escala de cinza no DevTools, os estados continuam distinguíveis.

**4. Teste `e2e/inicio.spec.js`.**

| Cenário | Confira |
|---|---|
| Seed limpo | Ordem Broca 5 mm, Broca 4 mm, Broca 6 mm, Broca 8 mm |

O teste depende do seed limpo; siga a [regra de isolamento](../Mauro/F0-playwright.md#estado-isolado-por-cenário). Para restaurar o mock à mão:

```json
npm run mock:reset
npm run dev:mock
```

Pare o mock antes do `mock:reset`; com ele rodando, o reset não tem efeito.

```json
npm run lint
npm run build
npm run e2e
```

## Alternativa simples

Um `slice(0, 6)` sobre a resposta basta. Não mantenha duas regras de criticidade.
