# F4 — Início pela análise de estoque

**Cards:** #86, #88 · **Responsável:** ClauDiana  
**Contrato:** [F4 e A.5](../../PLANO-V1-BLING.md#exercício-f4--início-pela-análise-de-estoque)  
**Função de API:** `listarAnaliseEstoque()`, criada em [F0](../Joao/F0-dados-api-mock.md)  
**Entrega para:** Mauro (I2 de `analise-estoque`) e Alexandre (UAT)

## Posso começar quando

[F2](F2-produto-bling.md) estiver na `development` e o mock responder `GET /analise-estoque`.

## Posso concluir quando

O painel do Início mostra os 6 primeiros itens da análise na ordem do back, a legenda descreve a regra real e `e2e/inicio.spec.js` passa.

## Caminhos

- [`widgets/painel-baixo-estoque/ui/PainelBaixoEstoque.jsx`](../../../frontend/src/widgets/painel-baixo-estoque/ui/PainelBaixoEstoque.jsx): hoje chama `listarProdutos` e ordena no front

## Faça e confira

1. **Faça:** troque `listarProdutos` por `listarAnaliseEstoque()` e mostre os 6 primeiros.
   **Confira:** na aba Network, o Início chama `GET /api/analise-estoque`.
2. **Faça:** use a ordem que vem do back e retire a filtragem e a ordenação locais deste painel.
   **Confira:** o painel não chama mais `calcularSituacao` para decidir quem entra.
   **Pense:** se o front reordenasse, o que aconteceria quando o back corrigisse a regra de A.5?
3. **Faça:** troque a legenda “Abaixo da qtd. mínima” por “Igual ou abaixo da qtd. mínima”.
   **Confira:** o Nível de Alumínio, com 2 un. e mínimo 3, aparece como baixo.
4. **Faça:** cada card mostra o selo com texto (“Negativo”, “Zerado” ou “Baixo”), vindo de F2.
   **Confira:** com o filtro de cores do DevTools em escala de cinza, os estados continuam distinguíveis.

## Exemplo verificável da ordem (seed limpo)

```text
1. Broca 5 mm            −1 un.  Negativo
2. Broca 4 mm             0 un.  Zerado   (os 3 un. no depósito 2 não contam)
3. Broca 6 mm             0 un.  Zerado
4. Broca 8 mm             1 un.  Baixo    (1/10)
5. Porca Sextavada 1/4   50 un.  Baixo    (50/200)
6. Broca 3 mm             5 un.  Baixo    (5/10)
```

Empates seguem o nome e depois o ID ([A.5](../../PLANO-V1-BLING.md#a5-análise-de-estoque), resumo nas [decisões de contrato](../README.md#decisões-de-contrato)): as duas zeradas ficam Broca 4 mm e Broca 6 mm, e a Broca 3 mm vem antes do Parafuso, que também está a 0,5.

## Teste

`e2e/inicio.spec.js`: os cards aparecem na ordem Broca 5 mm, Broca 4 mm, Broca 6 mm, Broca 8 mm. Depende do [Playwright de Mauro](../Mauro/F0-playwright.md).

O teste depende do seed limpo; siga a [regra de isolamento](../Mauro/F0-playwright.md#estado-isolado-por-cenário). Para restaurar o mock à mão, pare-o, rode `npm run mock:reset` e suba de novo.

## Alternativa simples

`lista.slice(0, 6)` sobre a resposta basta. Não mantenha duas regras de criticidade.
