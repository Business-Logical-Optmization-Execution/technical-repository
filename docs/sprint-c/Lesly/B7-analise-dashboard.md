# B7 — Análise de estoque e Dashboard

**Cards:** #96, #81, #88 · **Responsável:** Lesly  
**Contrato:** [B7, A.5 e A.10](../../PLANO-V1-BLING.md#exercício-b7--análise-de-estoque-e-dashboard)  
**Entrega para:** João, ClauDiana, Tiago e Mauro (#81)

## Posso começar quando

B4 estiver disponível. Pode avançar enquanto B5 aguarda B6/B9.

## Posso concluir quando

Análise, resumo do Dashboard e contagem de mínimo próprio percorrem o catálogo ativo e compartilham a mesma classificação, sem dupla contagem.

## Regra única

- `NEGATIVO`: quantidade < 0
- `ZERADO`: quantidade == 0
- `BAIXO`: 0 < quantidade <= mínimo efetivo
- `OK`: acima do mínimo

Compartilhe essa regra entre análise e Dashboard. Situação cadastral ativo/inativo é outra regra e não precisa da mesma abstração.

**Desempate (A.5, decidido em 28/11):** na mesma classe e na mesma proporção, ordene pelo nome normalizado e depois pelo ID, como na busca de A.4. No seed: Broca 4 mm antes da Broca 6 mm (zeradas) e Broca 3 mm antes do Parafuso (ambos a 0,5). Teste esse caso; F4, F9 e o #81 dependem dele.

## Faça e confira

1. **Faça:** percorra páginas e filtros 0/1/2 do catálogo ativo, obtenha detalhes e saldos em lotes.
   **Confira:** zerados e negativos não somem por causa do default positivo do Bling.
2. **Faça:** classifique e ordene conforme A.5.
   **Confira:** negativos; zerados; baixos pela proporção quantidade/mínimo.
3. **Faça:** use a mesma classificação no resumo.
   **Confira com seed limpo:** **9 ativos, 5 baixos, 2 zerados, 1 negativo**.
4. **Faça:** entregue aos consumidores o contrato de `listarAnaliseEstoque` e `/dashboard/resumo`.
   **Confira:** #81 não precisa recalcular os quatro totais no React.
5. **Faça (opcional):** inclua fornecedor pelo contato para agrupamento.
   **Confira:** o agrupamento opcional não bloqueia a lista simples.

## Exemplos do seed

Broca 5 mm é negativa; Brocas 4 mm e 6 mm são zeradas; Brocas 3/8 mm, Parafuso, Porca e Nível são baixas.

## Alternativa simples

Uma função de domínio de classificação compartilhada é suficiente. Não crie motor de regras.
