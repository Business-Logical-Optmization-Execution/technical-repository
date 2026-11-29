# B2 — Depósito padrão

**Card:** #96 · **Responsável:** Lesly  
**Contrato:** [B2](../../PLANO-V1-BLING.md#exercício-b2--depósito-padrão)  
**Entrega para:** B4, B5, B6 e I1

## Posso começar quando

B1 listar depósitos do mock.

## Posso concluir quando

O service escolhe entre depósitos ativos aquele com `padrao: true`, usa cache nas consultas normais, atualiza o cache no status e nunca usa “primeiro depósito” como substituto.

## Faça e confira

1. **Faça:** consulte `GET /depositos?situacao=1` e selecione pelo campo `padrao`.
   **Confira:** com o seed, obtém `{id: 1, descricao: "Depósito Geral"}`, não o depósito 2.
2. **Faça:** guarde o resultado em memória para os consumidores.
   **Confira:** chamadas seguintes usam uma leitura até o refresh.
3. **Faça:** em `/bling/status`, consulte novamente e atualize.
   **Confira:** parar o mock depois de preencher o cache ainda faz o status responder 503.
4. **Faça:** cubra seleção, cache e ausência de padrão com Mockito.
   **Confira:** sem padrão responde 502, sem escolher silenciosamente outro depósito.

## Alternativa simples

Um campo em memória no service basta para a POC. Não adicione cache distribuído.
