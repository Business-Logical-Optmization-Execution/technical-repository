# #81 — Última movimentação e E2E do Dashboard

**Cards:** #81, #86, #88 · **Responsável:** Mauro (esta parte)  
**Contrato:** [F12, A.6 e A.10](../../PLANO-V1-BLING.md#exercício-f12--dashboard)  
**Recebe de:** [João — integração](../Joao/81-dashboard-integracao.md) · [ClauDiana — indicadores](../ClauDiana/81-dashboard-indicadores.md) · [Tiago — reposição](../Tiago/81-dashboard-reposicao.md)

## Posso começar quando

A parte da última movimentação começa quando o mock responder `GET /analise-estoque` e `GET /movimentacoes`. O E2E começa quando o [Playwright](F0-playwright.md) estiver configurado, e fecha depois das partes de João, ClauDiana e Tiago.

## Posso concluir quando

Cada produto zerado ou negativo mostra a data da última movimentação registrada no Portal ou “Sem data registrada”, nenhuma duração de ruptura é calculada e `e2e/dashboard.spec.js` passa.

## Caminhos

- [`pages/dashboard/lib/indicadoresEstoque.js`](../../../frontend/src/pages/dashboard/lib/indicadoresEstoque.js): `calcularTempoZerado` hoje calcula **dias** e filtra só `ZERADO`
- `pages/dashboard/ui/ListaTempoZerado.jsx`

## Faça e confira

1. **Faça:** use os itens `NEGATIVO` e `ZERADO` da análise que João entrega à página, em vez de `calcularSituacao` sobre o catálogo.
   **Confira:** a Broca 5 mm (negativa) está na lista. Com o `NEGATIVO` de [F2](../ClauDiana/F2-produto-bling.md), um filtro só por `ZERADO` a deixaria de fora.
2. **Faça:** para cada um, encontre a movimentação mais recente do produto no histórico do Portal e mostre “Última movimentação registrada no Portal: <data local>”; sem nenhuma, “Sem data registrada”.
   **Confira:** a data aparece no formato local já usado pelo projeto.
3. **Faça:** remova o cálculo de dias e qualquer texto como “zerado há N dias”.
   **Pense:** por que uma venda feita fora do Portal torna essa duração falsa?
4. **Faça:** produtos sem data ficam por último; entre os com data, o mais antigo primeiro, ou a ordem combinada com João.

```text
Produto com movimentação no histórico → "Última movimentação registrada no Portal: <data e hora locais>"
Produto sem movimentação no histórico → "Sem data registrada"
```

As datas reais dependem do seed de movimentações de [F0](../Joao/F0-dados-api-mock.md). Confira no seed qual produto tem e qual não tem movimentação antes de escrever o teste; não invente a data.

## E2E do Dashboard

`e2e/dashboard.spec.js`, com seed limpo:

1. **Totais:** 9 ativos, 5 baixos, “2 zerados · 1 negativo”. Esses números vêm do catálogo; `movimentacoesHoje` muda com os testes de escrita e não deve ser fixado.
2. **Sem saldo:** a Broca 5 mm aparece entre os produtos sem saldo, com data local ou “Sem data registrada”, e nenhum texto de duração.
3. **Cenário sem data:** um produto zerado sem movimentação mostra “Sem data registrada”. O seed de F0 deve trazer esse caso; se não trouxer, crie no teste um produto com quantidade inicial 0, **depois** de conferir os totais do item 1, e inative-o no fim ([regra de isolamento](F0-playwright.md#estado-isolado-por-cenário)).
4. **Reposição:** a Broca 5 mm aparece como negativa com “Faltam 11 un. para atingir o mínimo”, o caso do [guia de Tiago](../Tiago/81-dashboard-reposicao.md); a Fita Métrica não aparece.
5. **Coerência:** os totais batem com a Análise de estoque.

## Teste

O próprio `e2e/dashboard.spec.js`. Rode contra o mock e, em I2, contra o Spring com `PW_BASE_URL`.

## Alternativa simples

Um `find` na lista de movimentações, que já vem da mais recente para a mais antiga. Não crie endpoint novo nem calcule duração.
