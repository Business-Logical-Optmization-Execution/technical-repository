# B4 — Produtos: leitura

**Cards:** #96, #92, #88 · **Responsável:** Lesly  
**Contrato:** [B4, A.4 e Apêndice B](../../PLANO-V1-BLING.md#exercício-b4--produtos-leitura)  
**Entrega para:** B5, B7, B8, F2/F3 e #81

## Posso começar quando

B2, B3 e os saldos de M2 estiverem disponíveis.

## Posso concluir quando

Detalhe e busca juntam produto, saldo físico do depósito padrão e mínimo global; percorrem os filtros 0/1/2, deduplicam, normalizam, ordenam e só então paginam.

## Faça e confira

1. **Faça:** adapte detalhe + saldos positivos/negativos para o DTO de A.4.
   **Confira:** ausência nas duas consultas bem-sucedidas significa zero; consulta que falhou não significa zero.
2. **Faça:** aplique mínimo próprio somente se maior que zero.
   **Confira:** zero/ausente vira `estoqueMinimo: null` e herda o global em `estoqueMinimoEfetivo`.
3. **Faça:** percorra todas as páginas de ativos/inativos/todos com os três filtros de saldo; deduplique por ID.
   **Confira:** mais de 100 itens não gera omissão nem repetição.
4. **Faça:** carregue detalhes para pesquisar nome, SKU e localização sem acento/caixa; ordene antes de paginar.
   **Confira:**

```text
"nivel"  → SKU 000402, quantidade 2, localização D2
"000402" → o mesmo produto
"D2"     → o mesmo produto
```

5. **Faça:** teste a Broca 4 mm no depósito padrão.
   **Confira:** quantidade 0, mesmo havendo 3 no depósito 2.

## Alternativa simples

Conversões explícitas no `ProdutoMapper` e laços claros são preferíveis a um framework de mapeamento ou abstração genérica. Antes de biblioteca nova, peça aprovação.
