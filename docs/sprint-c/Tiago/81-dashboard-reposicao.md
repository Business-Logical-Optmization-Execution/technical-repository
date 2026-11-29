# #81 — Reposição no Dashboard

**Cards:** #81, #86 · **Responsável:** Tiago (lista de reposição)  
**Contrato:** [F12, A.5 e B7](../../PLANO-V1-BLING.md#exercício-f12--dashboard)  
**Recebe de:** [João, integração da página](../Joao/81-dashboard-integracao.md), que entrega os itens de `listarAnaliseEstoque()`  
**Entrega para:** Mauro, que confere o caso de 11 unidades no [E2E do Dashboard](../Mauro/81-dashboard-e2e.md)

## Posso começar quando

O mock responder `GET /analise-estoque` (PR de demais rotas de [F0](../Joao/F0-dados-api-mock.md)). O cálculo pode ser escrito e conferido antes da integração de João.

## Posso concluir quando

A lista é única, ordenada pelo que falta, usa o saldo com sinal, não sugere reposição para quem já está no mínimo, e a Broca 5 mm aparece como negativa pedindo 11 unidades. O agrupamento por fornecedor é opcional.

## Caminhos

- [`pages/dashboard/lib/indicadoresEstoque.js`](../../../frontend/src/pages/dashboard/lib/indicadoresEstoque.js): `calcularReposicao`
- [`pages/dashboard/ui/ListaReposicao.jsx`](../../../frontend/src/pages/dashboard/ui/ListaReposicao.jsx): hoje agrupa por fornecedor em `<details>`

## Regra

```text
falta = max(0, estoqueMinimoEfetivo − quantidade)
```

A quantidade entra **com o sinal**. O `calcularReposicao` atual usa `Math.max(produto.quantidade, 0)`: para a Broca 5 mm ele dá 10, e o certo é 11.

É a diferença em relação ao saldo registrado no Bling, não uma contagem da prateleira.

## Faça e confira

1. **Faça:** corrija o cálculo para usar o saldo com sinal.
   **Confira:**

```js
calcularFalta({ quantidade: -1, estoqueMinimoEfetivo: 10 }) // 11
calcularFalta({ quantidade: 0,  estoqueMinimoEfetivo: 10 }) // 10
calcularFalta({ quantidade: 3,  estoqueMinimoEfetivo: 3 })  // 0 → não entra na lista
calcularFalta({ quantidade: 15, estoqueMinimoEfetivo: 5 })  // 0 → não entra na lista
```

2. **Faça:** troque os grupos por uma lista única, ordenada da maior para a menor falta.
   **Confira com o seed limpo:**

```text
Porca Sextavada 1/4    Faltam 150 un.
Parafuso Sextavado     Faltam 100 un.
Broca 5 mm (Negativo)  Faltam 11 un.
Broca 4 mm             Faltam 10 un.
Broca 6 mm             Faltam 10 un.
Broca 8 mm             Faltam 9 un.
Broca 3 mm             Faltam 5 un.
Nível de Alumínio      Falta 1 un.
Fita Métrica (15/5)    não aparece
```

3. **Faça:** mostre o estado da Broca 5 mm com o selo “Negativo” de [F2](../ClauDiana/F2-produto-bling.md) e o texto “Faltam 11 un. para atingir o mínimo”.
   **Confira:** o estado negativo é lido sem depender de cor.
   **Pense:** a lista recebe itens já classificados pelo back. Ela precisa chamar `calcularSituacao` de novo?
4. **Faça:** troque o título “Reposição por fornecedor” por um que descreva a lista única; mantenha a mensagem de vazio.

## Opcional: agrupar por fornecedor

Só se sobrar tempo e se B7 entregar o fornecedor na análise (M5 já está no seed). É o primeiro corte combinado do grupo; a lista simples precisa funcionar sem ele.

## Teste

Confira o cálculo pelos exemplos acima. O E2E é de [Mauro](../Mauro/81-dashboard-e2e.md) e usa o caso de 11 unidades deste guia. Rode `npm run lint` e `npm run build`.

## Alternativa simples

Uma função pura de cálculo e um `filter` + `sort`. Não crie uma regra de classificação paralela à de A.5.
