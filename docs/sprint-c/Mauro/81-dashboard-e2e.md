# #81 — Última movimentação e E2E do Dashboard

**Cards:** #81, #86, #88 · **Responsável:** Mauro (esta parte)  
**Contrato:** [F12, A.6 e A.10](../../PLANO-V1-BLING.md#exercício-f12--dashboard)  
**Recebe de:** [João — integração](../Joao/81-dashboard-integracao.md) · [ClauDiana — indicadores](../ClauDiana/81-dashboard-indicadores.md) · [Tiago — reposição](../Tiago/81-dashboard-reposicao.md)

Para cada produto zerado ou negativo, o Dashboard mostra a última movimentação registrada **no Portal**, ou "Sem data registrada". Ele não calcula há quanto tempo o estoque está zerado: vendas feitas no Bling não aparecem no histórico do Portal. Mauro também escreve o teste de ponta a ponta da página.

## Posso começar quando

A última movimentação começa quando o mock responder `GET /analise-estoque` e `GET /movimentacoes`. O E2E começa quando o [Playwright](F0-playwright.md) estiver configurado e fecha depois das partes de João, ClauDiana e Tiago.

## Posso concluir quando

Cada zerado ou negativo mostra data local ou "Sem data registrada", nenhuma duração é calculada e `e2e/dashboard.spec.js` passa.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. O agente está em modo professor ([frontend/CLAUDE.md](../../../frontend/CLAUDE.md)): ele dá enunciado, dica e correção, não a solução.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md, frontend/CLAUDE.md e docs/sprint-c/Mauro/81-dashboard-e2e.md. Vou fazer a última movimentação e o E2E do Dashboard."* |
| Enunciado guiado | *"Enunciado da última movimentação do Dashboard (#81)."* |
| Enunciado de um passo | *"Enunciado guiado do passo 2 da última movimentação."* |
| Dica | *"Dica para achar a movimentação mais recente de cada produto, sem mostrar a resposta."* |
| Travei | *"Travei no passo 4 do E2E do Dashboard. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija a última movimentação e o E2E do Dashboard."* |

## Arquivos

Base: `frontend/`.

| Ação | Arquivo |
|---|---|
| Modificar | `src/pages/dashboard/lib/indicadoresEstoque.js` (`calcularTempoZerado` hoje calcula dias e filtra só `ZERADO`) |
| Modificar | `src/pages/dashboard/ui/ListaTempoZerado.jsx` |
| Criar | `e2e/dashboard.spec.js` |
| Usar sem mudar | Itens da análise entregues por João; `formatarHora` e funções de data de `src/shared/lib` |

## Regras

**R1. Quem entra.** Os itens `NEGATIVO` e `ZERADO` da análise que João entrega à página. Um filtro só por `ZERADO` deixaria a Broca 5 mm de fora.

**R2. O que mostra.** "Última movimentação registrada no Portal: <data e hora locais>" ou "Sem data registrada".

**R3. Sem duração.** Nada de "zerado há N dias".

**R4. Ordem.** Sem data por último; entre os com data, o mais antigo primeiro, ou a ordem combinada com João.

**R5. E2E com seed limpo.** Os totais do catálogo são fixos (9/5/2/1); `movimentacoesHoje` muda com os testes de escrita e não é conferido.

## Passo a passo

**1. Fonte (R1).** Use os itens da análise em vez de `calcularSituacao` sobre o catálogo.

**2. Última movimentação (R2).** A lista de movimentações vem da mais recente para a mais antiga.

```json
[ { "produto": "com movimentação no histórico", "texto": "Última movimentação registrada no Portal: <data e hora locais>" },
  { "produto": "sem movimentação no histórico", "texto": "Sem data registrada" } ]
```

As datas reais dependem do seed de movimentações de [F0](../Joao/F0-dados-api-mock.md); confira no seed qual produto tem movimentação antes de escrever o teste. Não invente data.

**3. Tirar a duração (R3, R4).** Pense: por que uma venda feita no Bling torna essa duração falsa?

**4. Teste `e2e/dashboard.spec.js` (R5).**

| Cenário | Confira |
|---|---|
| Totais | 9 ativos, 5 baixos, "2 zerados · 1 negativo" |
| Sem saldo | A Broca 5 mm aparece, com data local ou "Sem data registrada", sem duração |
| Sem data | Um produto zerado sem movimentação mostra "Sem data registrada" |
| Reposição | Broca 5 mm negativa com "Faltam 11 un. para atingir o mínimo"; a Fita Métrica não aparece |
| Coerência | Totais iguais aos da Análise de estoque |

O seed de F0 deve trazer o caso sem data. Se não trouxer, crie no teste um produto com quantidade inicial 0 **depois** de conferir os totais, e inative-o no fim ([regra de isolamento](F0-playwright.md#estado-isolado-por-cenário)).

**5. Conferência.**

```json
npm run lint
npm run build
npm run e2e
```

Em I2, rode a mesma suíte contra o Spring com `PW_BASE_URL`.

## Alternativa simples

Um `find` na lista de movimentações, que já vem da mais recente para a mais antiga. Não crie endpoint novo nem calcule duração.
